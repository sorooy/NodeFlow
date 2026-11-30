package com.nodeflow.app.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.nodeflow.app.model.Diagram
import com.nodeflow.app.model.NodeShape
import com.nodeflow.app.model.TextAlignment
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
        // 连线（与画布一致：轴向自适应侧锚 + 三次贝塞尔平滑曲线 + 胶囊标签，节点之上绘制）
        for (edge in diagram.edges) {
            val source = nodeById[edge.sourceId] ?: continue
            val target = nodeById[edge.targetId] ?: continue
            val curve = EdgeGeometry.compute(source, target)
            val x1 = sx(curve.start.x); val y1 = sy(curve.start.y)
            val c1x = sx(curve.c1.x); val c1y = sy(curve.c1.y)
            val c2x = sx(curve.c2.x); val c2y = sy(curve.c2.y)
            val x2 = sx(curve.end.x); val y2 = sy(curve.end.y)
            val dx = x2 - c2x; val dy = y2 - c2y
            val len = sqrt(dx * dx + dy * dy)
            if ((Offset(x2, y2) - Offset(x1, y1)).getDistance() < 1f) continue
            sb.append(
                "<path d=\"M $x1 $y1 C $c1x $c1y $c2x $c2y $x2 $y2\" " +
                    "fill=\"none\" stroke=\"${color(colors.edge)}\" stroke-width=\"${2f * scale}\" stroke-linecap=\"round\"/>\n",
            )
            // 箭头：切线方向 = P3 − C2（与画布一致，尖端贴合节点边缘；世界 8dp × 导出 scale）
            if (len > 1f) {
                val ux = dx / len; val uy = dy / len
                val arrow = 8f * scale
                val bx = x2 - ux * arrow; val by = y2 - uy * arrow
                val px = -uy * arrow * 0.6f; val py = ux * arrow * 0.6f
                sb.append(
                    "<polygon points=\"$x2,$y2 ${bx + px},${by + py} ${bx - px},${by - py}\" " +
                        "fill=\"${color(colors.edge)}\"/>\n",
                )
            }
            // 标签胶囊：曲线中点 t=0.5 + 全圆角衬底 + 淡紫描边（与画布 EdgeRenderer 一致）
            val label = edge.label?.takeIf { it.isNotBlank() } ?: continue
            val labelScreen = Offset(
                CoordinateTransformer.worldToScreen(curve.labelCenter.x, scale, viewport.offsetX, 1f),
                CoordinateTransformer.worldToScreen(curve.labelCenter.y, scale, viewport.offsetY, 1f),
            )
            val mx = labelScreen.x; val my = labelScreen.y
            // 标签胶囊尺寸（世界 dp × 导出 scale），字号/内边距/描边与画布 EdgeRenderer 同源
            val labelFontPx = LABEL_FONT_SIZE * scale
            val capsule = EdgeLabelMetrics.capsuleSizeWorld(label)
            val tw = capsule.width * scale
            val th = capsule.height * scale
            sb.append(
                "<rect x=\"${mx - tw / 2}\" y=\"${my - th / 2}\" width=\"$tw\" height=\"$th\" rx=\"${th / 2}\" " +
                    "fill=\"${color(colors.edgeLabelBackground)}\" stroke=\"${color(colors.edgeLabelBorder)}\" " +
                    "stroke-width=\"${EdgeLabelMetrics.BORDER_DP * scale}\"/>\n",
            )
            sb.append(
                "<text x=\"$mx\" y=\"${my + labelFontPx * 0.36f}\" font-size=\"$labelFontPx\" " +
                    "text-anchor=\"middle\" fill=\"${color(colors.nodeText)}\">${escape(label)}</text>\n",
            )
        }

        // 节点
        for (node in diagram.nodes) {
            val style = NodePalette.resolve(node, colors)
            val x = sx(node.x); val y = sy(node.y)
            val nw = node.width * scale; val nh = node.height * scale
            val strokeAttr = "fill=\"${color(style.fill)}\" stroke=\"${color(style.border)}\" stroke-width=\"${1.5f * scale}\""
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
                // 文本对齐（阶段四）：CENTER 逐行居中、TOP_LEFT 从形状安全内边距左上起笔；
                // 显式换行符 + 按可用宽度估算换行（字符宽 0.62×字号，与既有标签估算同源）
                val insetXw = when (node.shape) {
                    NodeShape.DIAMOND -> node.width * 0.12f
                    NodeShape.PILL -> node.height * 0.28f
                    else -> 8f
                }
                val insetYw = when (node.shape) {
                    NodeShape.DIAMOND -> node.height * 0.10f
                    else -> 8f
                }
                val usableWorld = (node.width - insetXw * 2f).coerceAtLeast(TEXT_FONT_SIZE * 0.62f)
                val charsPerLine = (usableWorld / (TEXT_FONT_SIZE * 0.62f)).toInt().coerceAtLeast(1)
                val lines = node.text.split('\n')
                    .flatMap { line ->
                        if (line.isEmpty()) listOf("") else line.chunked(charsPerLine)
                    }
                // 字号/行距按导出 scale 换算为输出单位（与画布世界字号一致）
                val fontPx = TEXT_FONT_SIZE * scale
                val lineHeight = TEXT_FONT_SIZE * 1.3f * scale
                val textX = x + insetXw * scale
                val textY = y + insetYw * scale
                when (node.textAlignment) {
                    TextAlignment.TOP_LEFT -> {
                        lines.forEachIndexed { i, line ->
                            if (line.isNotEmpty()) {
                                sb.append(
                                    "<text x=\"$textX\" y=\"${textY + fontPx + i * lineHeight}\" " +
                                        "font-size=\"$fontPx\" text-anchor=\"start\" " +
                                        "fill=\"${color(style.text)}\">${escape(line)}</text>\n",
                                )
                            }
                        }
                    }
                    TextAlignment.CENTER -> {
                        val blockTop = y + nh / 2f - (lines.size - 1) * lineHeight / 2f
                        lines.forEachIndexed { i, line ->
                            if (line.isNotEmpty()) {
                                sb.append(
                                    "<text x=\"${x + nw / 2}\" y=\"${blockTop + fontPx * 0.36f + i * lineHeight}\" " +
                                        "font-size=\"$fontPx\" text-anchor=\"middle\" " +
                                        "fill=\"${color(style.text)}\">${escape(line)}</text>\n",
                                )
                            }
                        }
                    }
                }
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
