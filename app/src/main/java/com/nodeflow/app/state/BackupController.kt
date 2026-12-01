package com.nodeflow.app.state

import android.content.Context
import android.net.Uri
import android.util.Log
import com.nodeflow.app.canvas.DiagramExportRenderer
import com.nodeflow.app.storage.BackupDiagram
import com.nodeflow.app.storage.BackupPayload
import com.nodeflow.app.storage.BackupRepository
import com.nodeflow.app.storage.DiagramRepository
import com.nodeflow.app.storage.TextExportWriter
import com.nodeflow.app.storage.TodoRepository
import com.nodeflow.app.ui.theme.NodeFlowColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/** 备份导入结果：Invalid = 格式/版本/图档校验失败（未写入任何数据） */
sealed interface BackupImportResult {
    data class Success(
        val diagrams: Int,
        val renamed: Int,
        val todos: Int,
        val rebuiltThumbnails: Int,
    ) : BackupImportResult

    data object Invalid : BackupImportResult
    data class Failure(val reason: String) : BackupImportResult
}

/**
 * 跨设备备份编排（架构 §6：storage 只碰磁盘，controller 负责合并策略与状态同步）。
 * - 导出：读取全部已保存图表（含缩略图字节）+ 待办，打包为单个 JSON；
 * - 导入：先整体解析校验，再安全合并——ID/名称冲突的图表分配新 ID 并重命名，
 *   待办 ID 冲突的条目分配新 ID，绝不覆盖既有数据；缩略图缺失时按节点重建。
 */
class BackupController(
    private val diagrams: DiagramRepository,
    private val todoRepository: TodoRepository,
    private val todoController: TodoController,
    private val themeColors: NodeFlowColors,
) {

    /** 导出备份，成功返回图表数量（0 表示暂无可备份图表） */
    suspend fun export(context: Context, uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val entries = diagrams.list().mapNotNull { item ->
                val data = diagrams.load(item.id) ?: return@mapNotNull null
                BackupDiagram(item, data, diagrams.readThumbnailBytes(item.id))
            }
            val payload = BackupPayload(
                diagrams = entries,
                todos = todoRepository.load(),
                exportedAt = System.currentTimeMillis(),
            )
            TextExportWriter.write(context, uri, BackupRepository.encode(payload)).getOrThrow()
            entries.size
        }
    }

    /** 导入备份：整体校验通过后才落盘；返回合并统计 */
    suspend fun import(
        context: Context,
        uri: Uri,
        importedSuffix: String,
        fallbackName: String,
    ): BackupImportResult = withContext(Dispatchers.IO) {
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            }
        }.getOrNull() ?: return@withContext BackupImportResult.Failure("read failed")
        val payload = BackupRepository.parse(text) ?: return@withContext BackupImportResult.Invalid
        runCatching { merge(payload, importedSuffix, fallbackName) }.fold(
            onSuccess = { it },
            onFailure = { BackupImportResult.Failure(it.message ?: "write failed") },
        )
    }

    private fun merge(
        payload: BackupPayload,
        importedSuffix: String,
        fallbackName: String,
    ): BackupImportResult.Success {
        val existing = diagrams.list()
        val existingIds = existing.map { it.id }.toMutableSet()
        val existingNames = existing.map { it.name.trim() }.toMutableSet()
        var renamed = 0
        var rebuilt = 0
        val now = System.currentTimeMillis()

        for (entry in payload.diagrams) {
            val data = entry.data
            val originalName = data.name.trim().takeIf { it.isNotEmpty() }
                ?: entry.item.name.trim().takeIf { it.isNotEmpty() }
                ?: fallbackName
            val idConflict = data.id in existingIds
            val nameConflict = originalName in existingNames
            val finalName = if (idConflict || nameConflict) {
                renamed++
                uniqueName(originalName, importedSuffix, existingNames)
            } else {
                originalName
            }
            val finalId = if (idConflict) UUID.randomUUID().toString() else data.id
            val diagram = data.copy(
                id = finalId,
                name = finalName,
                createdAt = data.createdAt.takeIf { it > 0L } ?: now,
                updatedAt = now,
            )
            diagrams.save(diagram).getOrThrow()
            existingIds += finalId
            existingNames += finalName.trim()

            val thumb = entry.thumbnail
            val thumbOk = if (thumb != null && thumb.isNotEmpty()) {
                diagrams.saveThumbnailBytes(finalId, thumb).isSuccess
            } else {
                false
            }
            if (!thumbOk) {
                if (rebuildThumbnail(diagram)) rebuilt++
            }
        }

        // 待办：ID 冲突 → 新 ID 保留双方（不按标题去重）
        val existingTodos = todoRepository.load()
        val todoIds = existingTodos.map { it.id }.toMutableSet()
        val incoming = payload.todos.map { item ->
            if (item.id.isBlank() || item.id in todoIds) {
                item.copy(
                    id = UUID.randomUUID().toString(),
                    createdAt = item.createdAt.takeIf { it > 0L } ?: now,
                )
            } else {
                item
            }
        }
        incoming.forEach { todoIds += it.id }
        if (incoming.isNotEmpty()) {
            val merged = existingTodos + incoming
            todoRepository.save(merged)
            todoController.replaceAll(merged)
        }

        return BackupImportResult.Success(
            diagrams = payload.diagrams.size,
            renamed = renamed,
            todos = incoming.size,
            rebuiltThumbnails = rebuilt,
        )
    }

    /** 重名策略：`原名（导入）`，仍冲突则追加序号 */
    private fun uniqueName(
        base: String,
        suffix: String,
        taken: Set<String>,
    ): String {
        var candidate = "$base$suffix"
        var index = 2
        while (candidate.trim() in taken) {
            candidate = "$base$suffix $index"
            index++
        }
        return candidate
    }

    private fun rebuildThumbnail(diagram: com.nodeflow.app.model.Diagram): Boolean {
        val bitmap = DiagramExportRenderer.render(
            diagram = diagram,
            colors = themeColors,
            background = themeColors.canvasBackground,
            maxLongestPx = EditorController.THUMBNAIL_MAX_PX,
            marginWorldDp = EditorController.THUMBNAIL_MARGIN_DP,
        ) ?: return false
        return diagrams.saveThumbnail(diagram.id, bitmap)
            .onFailure { Log.w(TAG, "rebuild thumbnail failed: ${it.message}") }
            .isSuccess
    }

    private companion object {
        const val TAG = "NodeFlowBackup"
    }
}
