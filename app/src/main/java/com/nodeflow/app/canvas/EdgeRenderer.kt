package com.nodeflow.app.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nodeflow.app.model.FlowEdge
import com.nodeflow.app.model.FlowNode
import com.nodeflow.app.model.ViewportState
import com.nodeflow.app.ui.theme.NodeFlowColors
import com.nodeflow.app.util.CoordinateTransformer
import kotlin.math.sqrt

private val EdgeLabelFontSize = 12.sp
private val ArrowSizeDp = 8.dp
private val LabelPaddingHorizontalDp = 8.dp
private val LabelPaddingVerticalDp = 4.dp
private val LabelOffsetDp = 12.dp

/**
 * 绘制单条连线：边界锚点直线 + 箭头 + 可选标签（中点、背景衬底）。
 * 标签字号与箭头尺寸不随缩放变化，保证任意倍率可读。
 */
fun DrawScope.drawEdge(
    edge: FlowEdge,
    source: FlowNode,
    target: FlowNode,
    viewport: ViewportState,
    density: Float,
    colors: NodeFlowColors,
) {
    val sourceCenter = Offset(source.centerX, source.centerY)
    val targetCenter = Offset(target.centerX, target.centerY)
    val sourceAnchor = EdgeRouting.anchorPoint(source, targetCenter)
    val targetAnchor = EdgeRouting.anchorPoint(target, sourceCenter)

    val start = worldToScreen(sourceAnchor, viewport, density)
    val end = worldToScreen(targetAnchor, viewport, density)
    // 重叠节点的锚点可能重合：仅过滤完全重合，短线仍绘制（保证重叠节点间连线可见）
    if ((end - start).getDistance() < 1f) return

    val strokePx = 2.dp.toPx()
    drawLine(
        color = colors.edge,
        start = start,
        end = end,
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
    )

    // 箭头（指向 target）
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = sqrt(dx * dx + dy * dy)
    if (len > 1f) {
        val ux = dx / len
        val uy = dy / len
        val arrow = ArrowSizeDp.toPx()
        val px = -uy
        val py = ux
        val base = Offset(end.x - ux * arrow, end.y - uy * arrow)
        val path = Path().apply {
            moveTo(end.x, end.y)
            lineTo(base.x + px * arrow * 0.6f, base.y + py * arrow * 0.6f)
            lineTo(base.x - px * arrow * 0.6f, base.y - py * arrow * 0.6f)
            close()
        }
        drawPath(path, color = colors.edge)
    }

    // 标签：沿连线法线偏移（固定上侧），避免文字压在斜线上；衬底保证任意背景可读
    val label = edge.label?.takeIf { it.isNotBlank() } ?: return
    val paint = CanvasText.textPaint(colors.nodeText, EdgeLabelFontSize.toPx())
    val textWidth = paint.measureText(label)
    val layout = CanvasText.layout(label, paint, textWidth.toInt().coerceAtLeast(1))
    val padH = LabelPaddingHorizontalDp.toPx()
    val padV = LabelPaddingVerticalDp.toPx()
    val mid = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
    val normalX = -dy / len
    val normalY = dx / len
    val labelOffset = LabelOffsetDp.toPx()
    val labelCenter = Offset(mid.x + normalX * labelOffset, mid.y + normalY * labelOffset)
    drawRoundRect(
        color = colors.edgeLabelBackground,
        topLeft = Offset(labelCenter.x - layout.width / 2f - padH, labelCenter.y - layout.height / 2f - padV),
        size = androidx.compose.ui.geometry.Size(layout.width + padH * 2f, layout.height + padV * 2f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
    )
    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        native.save()
        native.translate(labelCenter.x - layout.width / 2f, labelCenter.y - layout.height / 2f)
        layout.draw(native)
        native.restore()
    }
}

private fun DrawScope.worldToScreen(world: Offset, viewport: ViewportState, density: Float): Offset =
    Offset(
        x = CoordinateTransformer.worldToScreen(world.x, viewport.scale, viewport.offsetX, density),
        y = CoordinateTransformer.worldToScreen(world.y, viewport.scale, viewport.offsetY, density),
    )
