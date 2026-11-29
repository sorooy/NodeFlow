package com.nodeflow.app.canvas

import android.text.Layout
import android.text.TextPaint
import com.nodeflow.app.model.FlowNode
import com.nodeflow.app.model.NodeShape
import kotlin.math.ceil

/**
 * 节点高度自适应（世界单位 dp）：提交文本时按内容测量所需高度。
 *
 * 与 NodeRenderer 同源规则——字号 [FONT_SIZE_DP]、行距 1.1、按形状安全内边距
 * 计算可用宽度（胶囊/菱形的内边距随高度变化，故迭代收敛），结果向上取整到
 * [STEP_DP] 并限制在 [MIN_HEIGHT_DP]..[MAX_HEIGHT_DP]。
 */
object NodeAutoSize {

    private const val FONT_SIZE_DP = 14f
    private const val PADDING_DP = 8f
    private const val MIN_HEIGHT_DP = 64f
    private const val MAX_HEIGHT_DP = 800f
    private const val STEP_DP = 8f

    /** 文本所需节点高度（dp）；空文本回落默认最小高度 */
    fun requiredHeightDp(
        node: FlowNode,
        text: String,
        density: Float,
        fontScale: Float = 1f,
    ): Float {
        if (text.isBlank()) return MIN_HEIGHT_DP
        var height = node.height.coerceAtLeast(MIN_HEIGHT_DP)
        repeat(3) {
            val insetX = insetX(node.shape, node.width, height)
            val insetY = insetY(node.shape, height)
            val widthPx = ((node.width - insetX * 2f) * density).toInt().coerceAtLeast(1)
            val paint = TextPaint().apply {
                textSize = FONT_SIZE_DP * fontScale * density
                isAntiAlias = true
            }
            val layout = CanvasText.layout(text, paint, widthPx, Layout.Alignment.ALIGN_NORMAL)
            height = layout.height / density + insetY * 2f
        }
        return (ceil(height / STEP_DP) * STEP_DP).coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP)
    }

    private fun insetX(shape: NodeShape, width: Float, height: Float): Float = when (shape) {
        NodeShape.DIAMOND -> width * 0.12f
        NodeShape.PILL -> height * 0.28f
        else -> PADDING_DP
    }

    private fun insetY(shape: NodeShape, height: Float): Float = when (shape) {
        NodeShape.DIAMOND -> height * 0.10f
        else -> PADDING_DP
    }
}
