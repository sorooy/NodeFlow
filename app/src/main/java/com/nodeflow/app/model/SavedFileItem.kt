package com.nodeflow.app.model

/**
 * 已保存文件列表条目：对应 index.json 中的元数据（架构 §5.3）。
 */
data class SavedFileItem(
    val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
)
