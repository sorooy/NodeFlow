package com.nodeflow.app.model

/**
 * 节点形状枚举（架构 §5.2）：PILL（胶囊）为 V2 新增。
 */
enum class NodeShape {
    RECTANGLE,
    ROUNDED_RECTANGLE,
    DIAMOND,
    PILL,
}

/** 节点文本对齐：居中（默认，兼容旧图档）/ 左上（从左上方起笔、自动换行） */
enum class TextAlignment {
    CENTER,
    TOP_LEFT,
}

/**
 * 流程图节点：坐标与尺寸为世界坐标（dp），(x, y) 为左上角。
 *
 * 颜色以语义 Token 名存储（null = 主题默认），运行时由 ui/theme/NodePalette
 * 按深浅主题解析为实际颜色（架构 §3：Token 取色，组件不写死色值）。
 * 旧版单字段 colorToken 已由 borderColorToken 取代，旧 JSON 的兼容读取见 DiagramJson。
 */
data class FlowNode(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float = DEFAULT_WIDTH,
    val height: Float = DEFAULT_HEIGHT,
    val text: String = "",
    val shape: NodeShape = NodeShape.ROUNDED_RECTANGLE,
    val borderColorToken: String? = null,
    val textColorToken: String? = null,
    val fillColorToken: String? = null,
    val textAlignment: TextAlignment = TextAlignment.CENTER,
) {
    val centerX: Float get() = x + width / 2f
    val centerY: Float get() = y + height / 2f

    /** 世界坐标点是否落在节点内 */
    fun contains(worldX: Float, worldY: Float): Boolean =
        worldX >= x && worldX <= x + width && worldY >= y && worldY <= y + height

    companion object {
        const val DEFAULT_WIDTH = 160f
        const val DEFAULT_HEIGHT = 64f

        /** 「切换形状」循环顺序 */
        val SHAPE_CYCLE = listOf(
            NodeShape.ROUNDED_RECTANGLE,
            NodeShape.RECTANGLE,
            NodeShape.DIAMOND,
            NodeShape.PILL,
        )

        fun nextShape(shape: NodeShape): NodeShape {
            val index = SHAPE_CYCLE.indexOf(shape)
            return SHAPE_CYCLE[(index + 1) % SHAPE_CYCLE.size]
        }
    }
}
