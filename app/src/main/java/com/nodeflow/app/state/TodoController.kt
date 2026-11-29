package com.nodeflow.app.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nodeflow.app.model.TodoItem
import com.nodeflow.app.storage.TodoRepository
import java.util.UUID

/**
 * 任务待办状态（阶段四）：列表加载 / 新增 / 勾选完成 / 删除，每次变更即时落盘。
 * 与图档编辑状态完全独立（不参与 isDirty / 历史栈 / JSON 图档格式）。
 */
class TodoController(private val repository: TodoRepository) {

    var items by mutableStateOf<List<TodoItem>>(emptyList())
        private set

    fun load() {
        items = repository.load().sortedBy { it.createdAt }
    }

    /** 新增待办：空白文本忽略；成功返回 true */
    fun add(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        items = items + TodoItem(
            id = UUID.randomUUID().toString(),
            text = trimmed,
            done = false,
            createdAt = System.currentTimeMillis(),
        )
        persist()
        return true
    }

    fun toggle(id: String) {
        items = items.map { if (it.id == id) it.copy(done = !it.done) else it }
        persist()
    }

    fun delete(id: String) {
        items = items.filterNot { it.id == id }
        persist()
    }

    private fun persist() {
        runCatching { repository.save(items) }
            .onFailure { android.util.Log.w(TAG, "save todos failed: ${it.message}") }
    }

    private companion object {
        const val TAG = "NodeFlowTodo"
    }
}
