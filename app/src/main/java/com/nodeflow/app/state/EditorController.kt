package com.nodeflow.app.state

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import com.nodeflow.app.canvas.DiagramExportRenderer
import com.nodeflow.app.canvas.SvgExporter
import com.nodeflow.app.model.Diagram
import com.nodeflow.app.model.SavedFileItem
import com.nodeflow.app.storage.DiagramJson
import com.nodeflow.app.storage.DiagramRepository
import com.nodeflow.app.storage.PngExportWriter
import com.nodeflow.app.storage.TextExportWriter
import com.nodeflow.app.ui.theme.NodeFlowColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/** 重命名结果：重名由存储层预检返回 DUPLICATE（PRD §4 空名/重名需提示） */
enum class RenameResult { SUCCESS, DUPLICATE, FAILURE }

/** 导出结果：EMPTY 表示画布无内容可导出（与写入失败区分提示，RULES §3.2） */
sealed interface ExportResult {
    data object Success : ExportResult
    data object Empty : ExportResult
    data class Failure(val reason: String) : ExportResult
}

/**
 * 编辑流程控制器：串联 EditorState 与 DiagramRepository（架构 §6 数据流向）。
 * 保存策略（PRD §3）：新草稿首次保存引导命名创建新记录；已打开文件直接回写原文件。
 * IO 在 Dispatchers.IO 执行，成功后统一经 markSaved 重置待保存点并生成缩略图。
 */
class EditorController(
    private val state: EditorState,
    private val repository: DiagramRepository,
    private val themeColors: NodeFlowColors,
) {
    val isDirty: Boolean get() = state.isDirty

    /** 是否首次保存（尚未绑定文件） */
    val isFirstSave: Boolean get() = state.activeFileId == null

    /** 首次保存：以指定名称创建新文件并绑定 */
    suspend fun saveAs(name: String): Boolean = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val diagram = Diagram(
            id = UUID.randomUUID().toString(),
            name = name,
            nodes = state.nodes,
            edges = state.edges,
            viewport = state.viewport,
            createdAt = now,
            updatedAt = now,
        )
        repository.save(diagram).isSuccess.also { ok ->
            if (ok) {
                // Compose 状态只在主线程写入（IO 线程仅做磁盘读写，避免跨线程快照竞争）
                withContext(Dispatchers.Main) { state.markSaved(diagram.id, name) }
                generateThumbnail(diagram)
            }
        }
    }

    /** 已打开文件：回写覆盖原文件 */
    suspend fun saveExisting(): Boolean = withContext(Dispatchers.IO) {
        val id = state.activeFileId ?: return@withContext false
        val name = state.activeFileName ?: "未命名"
        val createdAt = repository.list().firstOrNull { it.id == id }?.createdAt
            ?: System.currentTimeMillis()
        val diagram = Diagram(
            id = id,
            name = name,
            nodes = state.nodes,
            edges = state.edges,
            viewport = state.viewport,
            createdAt = createdAt,
            updatedAt = System.currentTimeMillis(),
        )
        repository.save(diagram).isSuccess.also { ok ->
            if (ok) {
                withContext(Dispatchers.Main) { state.markSaved(id, name) }
                generateThumbnail(diagram)
            }
        }
    }

    /** 清空画布成为新草稿 */
    fun clearCanvas() = state.clearForNewDraft()

    // ---- 文件列表管理（PRD §4）----

    /** 已保存文件列表（按更新时间倒序） */
    suspend fun list(): List<SavedFileItem> = withContext(Dispatchers.IO) { repository.list() }

    /** 读取单个缩略图；缺失返回 null（列表占位显示） */
    suspend fun loadThumbnail(id: String): ImageBitmap? =
        withContext(Dispatchers.IO) { repository.loadThumbnail(id) }

    /** 打开图档：恢复画布并绑定文件 */
    suspend fun load(item: SavedFileItem): Boolean = withContext(Dispatchers.IO) {
        val diagram = repository.load(item.id) ?: return@withContext false
        withContext(Dispatchers.Main) { state.restoreFromDiagram(diagram, item.id, item.name) }
        true
    }

    /** 重命名：重名预检 + 更新图档与索引 */
    suspend fun rename(item: SavedFileItem, newName: String): RenameResult =
        withContext(Dispatchers.IO) {
            if (repository.list().any { it.id != item.id && it.name == newName.trim() }) {
                return@withContext RenameResult.DUPLICATE
            }
            when (repository.rename(item.id, newName.trim()).isSuccess) {
                true -> {
                    state.renameActiveFile(newName.trim())
                    RenameResult.SUCCESS
                }
                else -> RenameResult.FAILURE
            }
        }

    /** 删除图档（含缩略图）；删除的是当前绑定文件时解除绑定 */
    suspend fun delete(item: SavedFileItem): Boolean = withContext(Dispatchers.IO) {
        val ok = repository.delete(item.id).isSuccess
        if (ok && state.activeFileId == item.id) state.unbindFile()
        ok
    }

    /** 保存成功后生成并落盘缩略图（512px、24dp 留白，架构 §7）；失败降级为列表占位，不影响主数据 */
    private suspend fun generateThumbnail(diagram: Diagram) {
        val bitmap = DiagramExportRenderer.render(
            diagram = diagram,
            colors = themeColors,
            background = themeColors.canvasBackground,
            maxLongestPx = THUMBNAIL_MAX_PX,
            marginWorldDp = THUMBNAIL_MARGIN_DP,
        ) ?: return
        repository.saveThumbnail(diagram.id, bitmap)
            .onFailure { Log.w(TAG, "saveThumbnail failed: ${it.message}") }
    }

    // ---- 导出 / 导入编排（V2：UI 只发起 SAF 并展示结果，渲染与写入在此封装）----

    /** 当前画布内容的快照 Diagram（导出用；id/name 为占位元数据） */
    private fun currentDiagramSnapshot(): Diagram = Diagram(
        id = state.activeFileId ?: "current",
        name = state.activeFileName ?: "",
        nodes = state.nodes,
        edges = state.edges,
        viewport = state.viewport,
    )

    /** 导出当前画布 PNG（SAF Uri 由 UI 发起） */
    suspend fun exportPng(context: Context, uri: Uri): ExportResult = withContext(Dispatchers.IO) {
        val bitmap = DiagramExportRenderer.render(
            diagram = currentDiagramSnapshot(),
            colors = themeColors,
            background = themeColors.canvasBackground,
            maxLongestPx = EXPORT_MAX_PX,
            marginWorldDp = EXPORT_MARGIN_DP,
        ) ?: return@withContext ExportResult.Empty
        PngExportWriter.write(context, uri, bitmap).fold(
            onSuccess = { ExportResult.Success },
            onFailure = { ExportResult.Failure(it.message ?: "write failed") },
        )
    }

    /** 导出指定图档 PNG（文件列表入口，PRD §4）：读取图档后渲染写入 */
    suspend fun exportPng(context: Context, uri: Uri, diagramId: String): ExportResult =
        withContext(Dispatchers.IO) {
            val diagram = repository.load(diagramId)
                ?: return@withContext ExportResult.Failure("diagram missing")
            val bitmap = DiagramExportRenderer.render(
                diagram = diagram,
                colors = themeColors,
                background = themeColors.canvasBackground,
                maxLongestPx = EXPORT_MAX_PX,
                marginWorldDp = EXPORT_MARGIN_DP,
            ) ?: return@withContext ExportResult.Empty
            PngExportWriter.write(context, uri, bitmap).fold(
                onSuccess = { ExportResult.Success },
                onFailure = { ExportResult.Failure(it.message ?: "write failed") },
            )
        }

    /** 导出当前画布 SVG */
    suspend fun exportSvg(context: Context, uri: Uri): ExportResult = withContext(Dispatchers.IO) {
        val svg = SvgExporter.export(
            diagram = currentDiagramSnapshot(),
            colors = themeColors,
            background = themeColors.canvasBackground,
            maxLongestPx = EXPORT_MAX_PX,
            marginWorldDp = EXPORT_MARGIN_DP,
        ) ?: return@withContext ExportResult.Empty
        TextExportWriter.write(context, uri, svg).fold(
            onSuccess = { ExportResult.Success },
            onFailure = { ExportResult.Failure(it.message ?: "write failed") },
        )
    }

    /** 导出当前画布 JSON 源文件 */
    suspend fun exportJson(context: Context, uri: Uri): ExportResult = withContext(Dispatchers.IO) {
        val json = DiagramJson.diagramToJson(currentDiagramSnapshot()).toString()
        TextExportWriter.write(context, uri, json).fold(
            onSuccess = { ExportResult.Success },
            onFailure = { ExportResult.Failure(it.message ?: "write failed") },
        )
    }

    /** 导入 JSON 图档：解析并作为未绑定草稿载入画布；解析失败返回 false（RULES §3.2 明确提示） */
    suspend fun importJson(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)?.use {
            it.readBytes().toString(Charsets.UTF_8)
        }
        val diagram = text?.let { DiagramJson.parseDiagram(it) } ?: return@withContext false
        withContext(Dispatchers.Main) { state.restoreUnbound(diagram) }
        true
    }

    companion object {
        const val THUMBNAIL_MAX_PX = 512
        const val THUMBNAIL_MARGIN_DP = 24f
        const val EXPORT_MAX_PX = 2048
        const val EXPORT_MARGIN_DP = 48f
        private const val TAG = "NodeFlowThumbnail"
    }
}
