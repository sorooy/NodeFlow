package com.nodeflow.app.model

/**
 * 图档聚合模型：对应 <uuid>/diagram.json 的完整内容（架构 §5.2/§5.3）。
 * name / createdAt / updatedAt 由存储层在保存任务中填充。
 */
data class Diagram(
    val id: String,
    val name: String,
    val nodes: List<FlowNode>,
    val edges: List<FlowEdge>,
    val viewport: ViewportState,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)
