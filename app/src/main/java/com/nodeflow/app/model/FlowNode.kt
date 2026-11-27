package com.nodeflow.app.model

/** 节点形状枚举（架构 §5.2） */
enum class NodeShape {
    RECTANGLE,
    ROUNDED_RECTANGLE,
    DIAMOND,
}

/**
 * 流程图节点：坐标与尺寸为世界坐标（dp），(x, y) 为左上角。
 */
data class FlowNode(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float = DEFAULT_WIDTH,
    val height: Float = DEFAULT_HEIGHT,
    val text: String = "",
    val shape: NodeShape = NodeShape.ROUNDED_RECTANGLE,
    val colorToken: String? = null, // 可选语义色 Token 名，null 用主题默认
) {
    val centerX: Float get() = x + width / 2f
    val centerY: Float get() = y + height / 2f

    /** 世界坐标点是否落在节点内 */
    fun contains(worldX: Float, worldY: Float): Boolean =
        worldX >= x && worldX <= x + width && worldY >= y && worldY <= y + height

    companion object {
        const val DEFAULT_WIDTH = 160f
        const val DEFAULT_HEIGHT = 64f
    }
}
