package com.nodeflow.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.nodeflow.app.model.FlowNode

/**
 * 节点样式解析后的实际颜色（供画布渲染/离屏导出使用）。
 */
data class NodeStyleColors(
    val fill: Color,
    val border: Color,
    val text: Color,
)

/**
 * 节点颜色 Token 调色板（面板色块与解析的唯一来源）。
 * Token 以字符串名存储于 FlowNode，解析时按深浅主题映射到实际颜色（架构 §3）。
 * 「default」表示主题默认节点配色。
 */
object NodePalette {

    /** 边框可选 Token（面板展示顺序） */
    val borderTokens = listOf("default", "blue", "green", "red", "orange", "purple")

    /** 文字可选 Token */
    val textTokens = listOf("default", "dark", "white", "blue", "red")

    /** 填充可选 Token */
    val fillTokens = listOf("default", "blue", "green", "yellow", "purple", "gray")

    /** Token → 实际边框颜色（深浅主题各自映射） */
    fun borderColor(token: String?, colors: NodeFlowColors): Color =
        colors.nodeBorderTokens[token] ?: colors.nodeBorder

    /** Token → 实际文字颜色 */
    fun textColor(token: String?, colors: NodeFlowColors): Color =
        colors.nodeTextTokens[token] ?: colors.nodeText

    /** Token → 实际填充颜色 */
    fun fillColor(token: String?, colors: NodeFlowColors): Color =
        colors.nodeFillTokens[token] ?: colors.nodeFill

    /** 解析单个节点的完整样式颜色 */
    fun resolve(node: FlowNode, colors: NodeFlowColors, primary: Color): NodeStyleColors =
        NodeStyleColors(
            fill = fillColor(node.fillColorToken, colors),
            border = borderColor(node.borderColorToken, colors),
            text = textColor(node.textColorToken, colors),
        )
}
