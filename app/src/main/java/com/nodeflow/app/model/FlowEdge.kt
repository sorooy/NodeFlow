package com.nodeflow.app.model

/**
 * 流程图连线：仅存节点引用与标签，锚点不落盘（架构 §3，绘制时自动计算）。
 */
data class FlowEdge(
    val id: String,
    val sourceId: String,
    val targetId: String,
    val label: String? = null,
)
