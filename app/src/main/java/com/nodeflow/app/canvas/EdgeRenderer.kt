package com.nodeflow.app.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
private val EdgeStrokeWidthDp = 2.dp
private val EdgeSelectedStrokeWidthDp = 2.5.dp
private val LabelPaddingHorizontalDp = 10.dp
private val LabelPaddingVerticalDp = 5.dp
private val LabelBorderWidthDp = 1.dp
private val LabelSelectedBorderWidthDp = 1.5.dp

/**
 * 绘制单条连线（阶段四质感升级）：轴向自适应侧锚 + 三次贝塞尔平滑曲线（无折角），
 * 箭头沿曲线末端切线方向、尖端对齐节点边缘不穿模；标签为全胶囊衬底（淡紫描边），
 * 悬浮于曲线上。选中态：主紫加粗 + 标签描边切主紫。
 * 标签字号与箭头尺寸不随缩放变化，保证任意倍率可读。
 */
fun DrawScope.drawEdge(
    edge: FlowEdge,
    source: FlowNode,
    target: FlowNode,
    viewport: ViewportState,
    density: Float,
    colors: NodeFlowColors,
    isSelected: Boolean = false,
    selectionColor: Color = Color.Unspecified,
) {
    val curve = EdgeGeometry.compute(source, target)
    val start = worldToScreen(curve.start, viewport, density)
    val c1 = worldToScreen(curve.c1, viewport, density)
    val c2 = worldToScreen(curve.c2, viewport, density)
    val end = worldToScreen(curve.end, viewport, density)
    // 重叠节点的锚点可能重合：仅过滤完全重合，短线仍绘制（保证重叠节点间连线可见）
    if ((end - start).getDistance() < 1f) return

    val strokePx = (if (isSelected) EdgeSelectedStrokeWidthDp else EdgeStrokeWidthDp).toPx()
    val strokeColor = if (isSelected && selectionColor != Color.Unspecified) selectionColor else colors.edge
    val path = Path().apply {
        moveTo(start.x, start.y)
        cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
    }
    drawPath(path, color = strokeColor, style = Stroke(width = strokePx, cap = StrokeCap.Round))

    // 箭头：切线方向 = P3 − C2（曲线平滑过渡，尖端贴合节点边缘）
    val tangent = EdgeGeometry.endTangent(curve)
    val dx = tangent.x * density
    val dy = tangent.y * density
    val len = sqrt(dx * dx + dy * dy)
    if (len > 1f) {
        val ux = dx / len
        val uy = dy / len
        val arrow = ArrowSizeDp.toPx()
        val px = -uy
        val py = ux
        val base = Offset(end.x - ux * arrow, end.y - uy * arrow)
        val arrowPath = Path().apply {
            moveTo(end.x, end.y)
            lineTo(base.x + px * arrow * 0.6f, base.y + py * arrow * 0.6f)
            lineTo(base.x - px * arrow * 0.6f, base.y - py * arrow * 0.6f)
            close()
        }
        drawPath(arrowPath, color = strokeColor)
    }

    // 标签胶囊：曲线中点 t=0.5，全圆角衬底 + 淡紫描边，悬浮于曲线之上
    val label = edge.label?.takeIf { it.isNotBlank() } ?: return
    val paint = CanvasText.textPaint(colors.nodeText, EdgeLabelFontSize.toPx())
    val textWidth = paint.measureText(label)
    val layout = CanvasText.layout(label, paint, textWidth.toInt().coerceAtLeast(1))
    val padH = LabelPaddingHorizontalDp.toPx()
    val padV = LabelPaddingVerticalDp.toPx()
    val labelCenter = worldToScreen(curve.labelCenter, viewport, density)
    val bgTopLeft = Offset(labelCenter.x - layout.width / 2f - padH, labelCenter.y - layout.height / 2f - padV)
    val bgSize = androidx.compose.ui.geometry.Size(layout.width + padH * 2f, layout.height + padV * 2f)
    val capsuleRadius = (bgSize.height / 2f).coerceAtLeast(1f)
    drawRoundRect(color = colors.edgeLabelBackground, topLeft = bgTopLeft, size = bgSize, cornerRadius = CornerRadius(capsuleRadius, capsuleRadius))
    val borderColor = if (isSelected && selectionColor != Color.Unspecified) selectionColor else colors.edgeLabelBorder
    drawRoundRect(
        color = borderColor,
        topLeft = bgTopLeft,
        size = bgSize,
        cornerRadius = CornerRadius(capsuleRadius, capsuleRadius),
        style = Stroke(width = (if (isSelected) LabelSelectedBorderWidthDp else LabelBorderWidthDp).toPx()),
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
