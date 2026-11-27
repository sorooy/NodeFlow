package com.nodeflow.app.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.nodeflow.app.model.Diagram
import com.nodeflow.app.model.ViewportState
import com.nodeflow.app.ui.theme.NodeFlowColors
import com.nodeflow.app.ui.theme.NodePalette
import kotlin.math.min

/**
 * 图档离屏渲染：缩略图与 PNG 导出共用（RULES §2.5 画布逻辑独立模块）。
 * 复用 drawNode / drawEdge，density 固定 1f（world dp → px 全由导出 scale 承担）。
 * 规格（架构 §7）：留白 marginWorldDp，最长边 ≤ maxLongestPx，背景随当前主题。
 */
object DiagramExportRenderer {

    fun render(
        diagram: Diagram,
        colors: NodeFlowColors,
        background: Color,
        maxLongestPx: Int,
        marginWorldDp: Float,
    ): ImageBitmap? {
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
        val widthPx = ((boundsW + marginWorldDp * 2) * scale).toInt().coerceIn(1, maxLongestPx)
        val heightPx = ((boundsH + marginWorldDp * 2) * scale).toInt().coerceIn(1, maxLongestPx)

        // 内容包围盒 + 留白 映射到画布 [0, size]
        val viewport = ViewportState(
            offsetX = -(left - marginWorldDp) * scale,
            offsetY = -(top - marginWorldDp) * scale,
            scale = scale,
        )

        val bitmap = ImageBitmap(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        CanvasDrawScope().draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = canvas,
            size = Size(widthPx.toFloat(), heightPx.toFloat()),
        ) {
            drawRect(color = background, topLeft = Offset.Zero, size = size)
            val nodeById = diagram.nodes.associateBy { it.id }
            diagram.nodes.forEach { node ->
                drawNode(
                    node = node,
                    viewport = viewport,
                    density = 1f,
                    style = NodePalette.resolve(node, colors, colors.nodeBorder),
                    isSelected = false,
                    isConnectionSource = false,
                    selectionColor = colors.nodeBorder,
                    connectionSourceColor = colors.nodeBorder,
                )
            }
            // 连线最后绘制：与画布层保持一致（重叠节点间连线不被节点填充遮蔽）
            diagram.edges.forEach { edge ->
                val source = nodeById[edge.sourceId] ?: return@forEach
                val target = nodeById[edge.targetId] ?: return@forEach
                drawEdge(edge, source, target, viewport, 1f, colors)
            }
        }
        return bitmap
    }
}
