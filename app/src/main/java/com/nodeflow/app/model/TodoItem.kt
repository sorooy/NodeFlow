package com.nodeflow.app.model

/**
 * 结构化任务待办（阶段五精简）：目标 / 期限（年-月-日粒度）/ 方法 / 完成状态。
 * 复杂步骤拆解交由画布编辑器承担，待办本身保持轻量。
 * 本地离线持久化于 nodeflow_todos.json（version 2；旧版 planSteps 字段读取时安全忽略）。
 */
data class TodoItem(
    val id: String,
    val title: String,
    val deadlineEpochDay: Long?,
    val method: String?,
    val done: Boolean,
    val createdAt: Long,
)

/** 新建 / 编辑草稿（弹窗提交用；title 必填非空白） */
data class TodoDraft(
    val title: String,
    val deadlineEpochDay: Long?,
    val method: String?,
)
