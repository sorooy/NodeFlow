package com.nodeflow.app.model

/** 计划步骤（有序子步骤）：勾选完成状态随条目落盘 */
data class PlanStep(
    val id: String,
    val text: String,
    val isDone: Boolean,
)

/**
 * 结构化任务待办（阶段四升级）：目标 / 期限（年-月-日粒度）/ 计划步骤 / 方法。
 * 本地离线持久化于 nodeflow_todos.json（version 2，兼容 v1 旧数据读取）。
 */
data class TodoItem(
    val id: String,
    val title: String,
    val deadlineEpochDay: Long?,
    val planSteps: List<PlanStep>,
    val method: String?,
    val done: Boolean,
    val createdAt: Long,
)

/** 新建 / 编辑草稿（弹窗提交用；title 必填非空白） */
data class TodoDraft(
    val title: String,
    val deadlineEpochDay: Long?,
    val planSteps: List<PlanStep>,
    val method: String?,
)
