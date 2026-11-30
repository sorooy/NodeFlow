package com.nodeflow.app.canvas

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 连线标签的统一尺寸定义（世界 dp）：字号、内边距、描边。
 *
 * 渲染时所有尺寸统一 × `viewport.scale`（见 EdgeRenderer），命中判定（EditorState）
 * 与 SVG 导出复用同一组常量/估算，保证任意倍率下标签与节点、连线比例一致。
 */
internal object EdgeLabelMetrics {

    const val FONT_SIZE_DP = 12f
    const val PADDING_H_DP = 10f
    const val PADDING_V_DP = 5f
    const val BORDER_DP = 1f
    const val SELECTED_BORDER_DP = 1.5f

    val FontSize get() = FONT_SIZE_DP.sp
    val PaddingHorizontal get() = PADDING_H_DP.dp
    val PaddingVertical get() = PADDING_V_DP.dp
    val BorderWidth get() = BORDER_DP.dp
    val SelectedBorderWidth get() = SELECTED_BORDER_DP.dp

    /** 渲染字号相对估算字符宽（与既有 SVG/命中估算同源） */
    private const val CHAR_WIDTH_RATIO = 0.62f

    /** 单行文本高度相对字号的估算比例（StaticLayout 默认行高近似） */
    private const val LINE_HEIGHT_RATIO = 1.2f

    /**
     * 标签胶囊在世界坐标下的尺寸（dp），用于命中判定与导出估算；
     * 与画布渲染（StaticLayout 实测宽高 + 内边距）量级一致。
     */
    fun capsuleSizeWorld(label: String): Size {
        val textWidth = label.length * FONT_SIZE_DP * CHAR_WIDTH_RATIO
        val textHeight = FONT_SIZE_DP * LINE_HEIGHT_RATIO
        return Size(
            width = textWidth + PADDING_H_DP * 2f,
            height = textHeight + PADDING_V_DP * 2f,
        )
    }
}
