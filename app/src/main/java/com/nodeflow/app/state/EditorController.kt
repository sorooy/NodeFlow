package com.nodeflow.app.state

import com.nodeflow.app.model.Diagram
import com.nodeflow.app.storage.DiagramRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * 编辑流程控制器：串联 EditorState 与 DiagramRepository（架构 §6 数据流向）。
 * 保存策略（PRD §3）：新草稿首次保存引导命名创建新记录；已打开文件直接回写原文件。
 * IO 在 Dispatchers.IO 执行，成功后统一经 markSaved 重置待保存点。
 */
class EditorController(
    private val state: EditorState,
    private val repository: DiagramRepository,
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
            if (ok) state.markSaved(diagram.id, name)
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
            if (ok) state.markSaved(id, name)
        }
    }

    /** 清空画布成为新草稿 */
    fun clearCanvas() = state.clearForNewDraft()
}
