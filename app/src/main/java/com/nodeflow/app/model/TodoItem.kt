package com.nodeflow.app.model

/** 任务待办条目（独立于图档模型，本地离线持久化于 nodeflow_todos.json） */
data class TodoItem(
    val id: String,
    val text: String,
    val done: Boolean,
    val createdAt: Long,
)
