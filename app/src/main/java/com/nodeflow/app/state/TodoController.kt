package com.nodeflow.app.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nodeflow.app.model.TodoDraft
import com.nodeflow.app.model.TodoItem
import com.nodeflow.app.storage.TodoRepository
import com.nodeflow.app.util.TodoDeadline
import java.util.UUID

/** 待办排序视图模式：默认（创建顺序）/ 按期限倒计时（短 → 长） */
enum class TodoSortMode { CREATED, DEADLINE }

/** 待办筛选模式：全部 / 进行中 / 已完成（内存态，与排序叠加） */
enum class TodoFilter { ALL, ACTIVE, DONE }

/**
 * 结构化任务待办状态（阶段四升级）：目标 / 期限 / 计划步骤 / 方法的加载与全部变更操作，
 * 每次变更即时落盘；与图档编辑状态完全独立（不参与 isDirty / 历史栈 / 图档 JSON）。
 */
class TodoController(private val repository: TodoRepository) {

    var items by mutableStateOf<List<TodoItem>>(emptyList())
        private set

    /** 排序视图模式（内存偏好：切 Tab 保持、重启回默认；不落盘、不影响存储顺序） */
    var sortMode by mutableStateOf(TodoSortMode.CREATED)
        private set

    /** 按当前排序模式派生的列表（不改动 items / 存储顺序） */
    val sortedItems: List<TodoItem>
        get() = when (sortMode) {
            TodoSortMode.CREATED -> items
            TodoSortMode.DEADLINE -> TodoDeadline.sortByDeadlineAscending(items)
        }

    fun updateSortMode(mode: TodoSortMode) {
        sortMode = mode
    }

    /** 筛选模式（全部 / 进行中 / 已完成）；内存态，不落盘 */
    var filterMode by mutableStateOf(TodoFilter.ALL)
        private set

    fun updateFilter(mode: TodoFilter) {
        filterMode = mode
    }

    /** 筛选 → 排序后的可见列表（派生视图，不改动 items / 存储顺序） */
    val visibleItems: List<TodoItem>
        get() = sortedItems.filter { item ->
            when (filterMode) {
                TodoFilter.ALL -> true
                TodoFilter.ACTIVE -> !item.done
                TodoFilter.DONE -> item.done
            }
        }

    fun load() {
        items = repository.load().sortedBy { it.createdAt }
    }

    /** 备份导入后整体替换内存列表并落盘（保持创建顺序） */
    fun replaceAll(newItems: List<TodoItem>) {
        items = newItems.sortedBy { it.createdAt }
        persist()
    }

    /** 新增（目标必填非空白）；成功返回 true */
    fun add(draft: TodoDraft): Boolean {
        val title = draft.title.trim()
        if (title.isEmpty()) return false
        items = items + TodoItem(
            id = UUID.randomUUID().toString(),
            title = title,
            deadlineEpochDay = draft.deadlineEpochDay,
            method = draft.method,
            done = false,
            createdAt = System.currentTimeMillis(),
        )
        persist()
        return true
    }

    /** 编辑（目标必填非空白；blank 时忽略） */
    fun update(id: String, draft: TodoDraft) {
        val title = draft.title.trim()
        if (title.isEmpty()) return
        items = items.map { item ->
            if (item.id == id) {
                item.copy(
                    title = title,
                    deadlineEpochDay = draft.deadlineEpochDay,
                    method = draft.method,
                )
            } else {
                item
            }
        }
        persist()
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
