package com.nodeflow.app.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nodeflow.app.model.FlowNode
import com.nodeflow.app.model.NodeShape
import com.nodeflow.app.model.ViewportState
import com.nodeflow.app.ui.theme.NodeStyleColors
import com.nodeflow.app.util.CoordinateTransformer/** 文本内边距（屏幕 dp），不随缩放变化，保证任意倍率下可读 */
private val TextPaddingDp = 8.dp

/** 节点文本字号（屏幕 sp），不随缩放变化 */
private val NodeTextFontSize = 14.sp

/**
 * 节点渲染样式：颜色由调用方按节点 Token 从主题解析后传入
 * （NodePalette.resolve），保证画布/缩略图/导出三处所见即所得。
 */
/**
 * 绘制单个节点：形状填充 + 边框（选中/连线起点高亮）+ 居中文本。
 * 样式颜色使用 ui/theme/NodeStyleColors（NodePalette.resolve 解析）。
 * 支持 RECTANGLE / ROUNDED_RECTANGLE / DIAMOND / PILL。
 */
fun DrawScope.drawNode(
    node: FlowNode,
    viewport: ViewportState,
    density: Float,
    style: NodeStyleColors,
    isSelected: Boolean,
    isConnectionSource: Boolean,
    selectionColor: Color,
    connectionSourceColor: Color,
) {
    val left = CoordinateTransformer.worldToScreen(node.x, viewport.scale, viewport.offsetX, density)
    val top = CoordinateTransformer.worldToScreen(node.y, viewport.scale, viewport.offsetY, density)
    val w = CoordinateTransformer.worldSizeToScreen(node.width, viewport.scale, density)
    val h = CoordinateTransformer.worldSizeToScreen(node.height, viewport.scale, density)
    if (w <= 0f || h <= 0f) return
    val rect = Rect(left, top, left + w, top + h)

    val borderColor = when {
        isSelected -> selectionColor
        isConnectionSource -> connectionSourceColor
        else -> style.border
    }
    val borderWidth = if (isSelected || isConnectionSource) 2.5f.dp else 1.5f.dp

    when (node.shape) {
        NodeShape.DIAMOND -> {
            val shapePath = diamondPath(rect)
            drawPath(shapePath, color = style.fill)
            drawPath(shapePath, color = borderColor, style = Stroke(width = borderWidth.toPx()))
        }
        NodeShape.RECTANGLE -> {
            drawRect(color = style.fill, topLeft = rect.topLeft, size = rect.size)
            drawRect(
                color = borderColor,
                topLeft = rect.topLeft,
                size = rect.size,
                style = Stroke(width = borderWidth.toPx()),
            )
        }
        NodeShape.PILL -> {
            // 胶囊：圆角半径 = 高度一半
            val corner = (h / 2f).coerceAtMost(w / 2f)
            drawRoundRect(
                color = style.fill,
                topLeft = rect.topLeft,
                size = rect.size,
                cornerRadius = CornerRadius(corner, corner),
            )
            drawRoundRect(
                color = borderColor,
                topLeft = rect.topLeft,
                size = rect.size,
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = borderWidth.toPx()),
            )
        }
        NodeShape.ROUNDED_RECTANGLE -> {
            // 圆角半径随节点缩放（世界 10dp），但不小于 4px 保证可辨识
            val corner = CoordinateTransformer.worldSizeToScreen(10f, viewport.scale, density)
                .coerceAtLeast(4f)
            drawRoundRect(
                color = style.fill,
                topLeft = rect.topLeft,
                size = rect.size,
                cornerRadius = CornerRadius(corner, corner),
            )
            drawRoundRect(
                color = borderColor,
                topLeft = rect.topLeft,
                size = rect.size,
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = borderWidth.toPx()),
            )
        }
    }

    // 居中文本：限宽单行省略，形状内裁剪
    if (node.text.isNotBlank()) {
        val paddingPx = TextPaddingDp.toPx()
        val maxWidthPx = (w - paddingPx * 2).toInt()
        val paint = CanvasText.textPaint(style.text, NodeTextFontSize.toPx())
        val layout = CanvasText.layout(node.text, paint, maxWidthPx)
        val textX = left + paddingPx
        val textY = top + (h - layout.height) / 2f
        when (node.shape) {
            NodeShape.DIAMOND -> clipPath(diamondPath(rect)) { drawLayout(layout, textX, textY) }
            else -> clipRect(rect.left, rect.top, rect.right, rect.bottom) {
                drawLayout(layout, textX, textY)
            }
        }
    }
}

private fun DrawScope.drawLayout(layout: android.text.StaticLayout, x: Float, y: Float) {
    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        native.save()
        native.translate(x, y)
        layout.draw(native)
        native.restore()
    }
}

private fun diamondPath(rect: Rect): Path = Path().apply {
    moveTo(rect.center.x, rect.top)
    lineTo(rect.right, rect.center.y)
    lineTo(rect.center.x, rect.bottom)
    lineTo(rect.left, rect.center.y)
    close()
}
