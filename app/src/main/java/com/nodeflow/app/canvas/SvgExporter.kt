package com.nodeflow.app.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.nodeflow.app.model.Diagram
import com.nodeflow.app.model.FlowEdge
import com.nodeflow.app.model.FlowNode
import com.nodeflow.app.model.NodeShape
import com.nodeflow.app.model.ViewportState
import com.nodeflow.app.ui.theme.NodeFlowColors
import com.nodeflow.app.ui.theme.NodePalette
import com.nodeflow.app.util.CoordinateTransformer
import kotlin.math.min
import kotlin.math.sqrt

/**
 * SVG 矢量导出（V2）：图档 → SVG 字符串。
 * 几何与画布一致（EdgeRouting 锚点 + 标签法线偏移），颜色为当前主题解析值（架构 §7）。
 * 规格：留白 marginWorldDp，viewBox 长边 ≤ maxLongestPx。
 * 文本使用 <text> 元素（字号固定，实际渲染依赖查看器字体）。
 */
object SvgExporter {

    private const val TEXT_FONT_SIZE = 14
    private const val LABEL_FONT_SIZE = 12

    fun export(
        diagram: Diagram,
        colors: NodeFlowColors,
        background: Color,
        maxLongestPx: Int,
        marginWorldDp: Float,
    ): String? {
        if (diagram.nodes.isEmpty()) return null

        val left = diagram.nodes.minOf { it.x }
        val top = diagram.nodes.minOf { it.y }
        val right = diagram.nodes.maxOf { it.x + it.width }
        val bottom = diagram.nodes.maxOf { it.y + it.height }
        val boundsW = (right - left).coerceAtLeast(1f)
        val boundsH = (bottom - top).coerceAtLeast(1f)
        val scale = min(
            maxLongestPx / (boundsW + marginWorldDp * 2),
            maxLongestPx / (boundsH + marginWorldDp * 2),
        )
        val w = ((boundsW + marginWorldDp * 2) * scale).toInt().coerceIn(1, maxLongestPx)
        val h = ((boundsH + marginWorldDp * 2) * scale).toInt().coerceIn(1, maxLongestPx)
        val viewport = ViewportState(
            offsetX = -(left - marginWorldDp) * scale,
            offsetY = -(top - marginWorldDp) * scale,
            scale = scale,
        )

        fun sx(world: Float) = CoordinateTransformer.worldToScreen(world, scale, viewport.offsetX, 1f)
        fun sy(world: Float) = CoordinateTransformer.worldToScreen(world, scale, viewport.offsetY, 1f)
        fun color(c: Color) = String.format("#%06X", 0xFFFFFF and c.toArgb())

        val sb = StringBuilder()
        sb.append(
            "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"$w\" height=\"$h\" " +
                "viewBox=\"0 0 $w $h\">\n",
        )
        sb.append("<rect width=\"$w\" height=\"$h\" fill=\"${color(background)}\"/>\n")

        val nodeById = diagram.nodes.associateBy { it.id }
        // 连线（与画布一致：节点之上绘制）
        for (edge in diagram.edges) {
            val source = nodeById[edge.sourceId] ?: continue
            val target = nodeById[edge.targetId] ?: continue
            val sourceCenter = Offset(source.centerX, source.centerY)
            val targetCenter = Offset(target.centerX, target.centerY)
            val sa = EdgeRouting.anchorPoint(source, targetCenter)
            val ta = EdgeRouting.anchorPoint(target, sourceCenter)
            val x1 = sx(sa.x); val y1 = sy(sa.y)
            val x2 = sx(ta.x); val y2 = sy(ta.y)
            val dx = x2 - x1; val dy = y2 - y1
            val len = sqrt(dx * dx + dy * dy)
            if (len < 1f) continue
            val ux = dx / len; val uy = dy / len
            sb.append(
                "<line x1=\"$x1\" y1=\"$y1\" x2=\"$x2\" y2=\"$y2\" " +
                    "stroke=\"${color(colors.edge)}\" stroke-width=\"2\" stroke-linecap=\"round\"/>\n",
            )
            val arrow = 8f * scale.coerceAtLeast(1f) / scale * scale // 箭头尺寸随缩放保持可辨识
            val bx = x2 - ux * arrow; val by = y2 - uy * arrow
            val px = -uy * arrow * 0.6f; val py = ux * arrow * 0.6f
            sb.append(
                "<polygon points=\"$x2,$y2 ${bx + px},${by + py} ${bx - px},${by - py}\" " +
                    "fill=\"${color(colors.edge)}\"/>\n",
            )
            // 标签：法线偏移 + 衬底（与画布 EdgeRenderer 一致）
            val label = edge.label?.takeIf { it.isNotBlank() } ?: continue
            val mx = (x1 + x2) / 2 + (-uy) * 12 * scale
            val my = (y1 + y2) / 2 + ux * 12 * scale
            val tw = label.length * LABEL_FONT_SIZE * 0.62 + 16
            val th = LABEL_FONT_SIZE + 8
            sb.append(
                "<rect x=\"${mx - tw / 2}\" y=\"${my - th / 2}\" width=\"$tw\" height=\"$th\" rx=\"4\" " +
                    "fill=\"${color(colors.edgeLabelBackground)}\"/>\n",
            )
            sb.append(
                "<text x=\"$mx\" y=\"${my + LABEL_FONT_SIZE * 0.36}\" font-size=\"$LABEL_FONT_SIZE\" " +
                    "text-anchor=\"middle\" fill=\"${color(colors.nodeText)}\">${escape(label)}</text>\n",
            )
        }

        // 节点
        for (node in diagram.nodes) {
            val style = NodePalette.resolve(node, colors)
            val x = sx(node.x); val y = sy(node.y)
            val nw = node.width * scale; val nh = node.height * scale
            val strokeAttr = "fill=\"${color(style.fill)}\" stroke=\"${color(style.border)}\" stroke-width=\"1.5\""
            when (node.shape) {
                NodeShape.DIAMOND -> {
                    val cx = x + nw / 2; val cy = y + nh / 2
                    sb.append(
                        "<path d=\"M $cx $y L ${x + nw} $cy L $cx ${y + nh} L $x $cy Z\" $strokeAttr/>\n",
                    )
                }
                NodeShape.RECTANGLE -> sb.append("<rect x=\"$x\" y=\"$y\" width=\"$nw\" height=\"$nh\" $strokeAttr/>\n")
                NodeShape.PILL -> sb.append(
                    "<rect x=\"$x\" y=\"$y\" width=\"$nw\" height=\"$nh\" rx=\"${nh / 2}\" ry=\"${nh / 2}\" $strokeAttr/>\n",
                )
                NodeShape.ROUNDED_RECTANGLE -> {
                    val r = (10 * scale).coerceAtLeast(4f)
                    sb.append(
                        "<rect x=\"$x\" y=\"$y\" width=\"$nw\" height=\"$nh\" rx=\"$r\" ry=\"$r\" $strokeAttr/>\n",
                    )
                }
            }
            if (node.text.isNotBlank()) {
                sb.append(
                    "<text x=\"${x + nw / 2}\" y=\"${y + nh / 2 + TEXT_FONT_SIZE * 0.36}\" " +
                        "font-size=\"$TEXT_FONT_SIZE\" text-anchor=\"middle\" " +
                        "fill=\"${color(style.text)}\">${escape(node.text)}</text>\n",
                )
            }
        }

        sb.append("</svg>")
        return sb.toString()
    }

    private fun escape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}
