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
import com.nodeflow.app.model.TextAlignment
import com.nodeflow.app.model.ViewportState
import com.nodeflow.app.ui.theme.NodeStyleColors
import com.nodeflow.app.util.CoordinateTransformer

/** 文本内边距（屏幕 dp），不随缩放变化，保证任意倍率下可读 */
private val TextPaddingDp = 8.dp

/** 节点文本字号（屏幕 sp），不随缩放变化 */
private val NodeTextFontSize = 14.sp

/** 连线模式锚点圆圈半径（屏幕 px 基准 dp），四边中点各一枚 */
private val AnchorRadiusDp = 3.5.dp

/** 起点光环：外扩距离与描边宽度（屏幕 dp） */
private val SourceHaloOffsetDp = 6.dp
private val SourceHaloWidthDp = 5.dp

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
    showAnchors: Boolean = false,
    anchorColor: Color = Color.Unspecified,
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
    // 边框粗细随画布缩放（世界 dp），1px 保底避免极小倍率下消失
    val borderWidthPx = ((if (isSelected || isConnectionSource) 2.5f.dp else 1.5f.dp).toPx() * viewport.scale)
        .coerceAtLeast(1f)

    when (node.shape) {
        NodeShape.DIAMOND -> {
            val shapePath = diamondPath(rect)
            drawPath(shapePath, color = style.fill)
            drawPath(shapePath, color = borderColor, style = Stroke(width = borderWidthPx))
            if (isConnectionSource) {
                val haloOffset = (SourceHaloOffsetDp.toPx() * viewport.scale).coerceAtLeast(1f)
                drawPath(
                    diamondPath(inflate(rect, haloOffset)),
                    color = connectionSourceColor.copy(alpha = 0.30f),
                    style = Stroke(
                        width = (SourceHaloWidthDp.toPx() * viewport.scale).coerceAtLeast(1f),
                    ),
                )
            }
        }
        NodeShape.RECTANGLE -> {
            drawRect(color = style.fill, topLeft = rect.topLeft, size = rect.size)
            drawRect(
                color = borderColor,
                topLeft = rect.topLeft,
                size = rect.size,
                style = Stroke(width = borderWidthPx),
            )
            if (isConnectionSource) drawHalo(rect, connectionSourceColor, viewport.scale)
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
                style = Stroke(width = borderWidthPx),
            )
            if (isConnectionSource) drawHalo(rect, connectionSourceColor, viewport.scale)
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
                style = Stroke(width = borderWidthPx),
            )
            if (isConnectionSource) drawHalo(rect, connectionSourceColor, viewport.scale)
        }
    }

    // 连线模式锚点：四边中点小巧紫色圆圈（仅连线模式绘制，导出不含）
    if (showAnchors && anchorColor != Color.Unspecified) {
        val r = (AnchorRadiusDp.toPx() * viewport.scale).coerceAtLeast(1f)
        val cx = rect.center.x
        val cy = rect.center.y
        listOf(
            Offset(cx, rect.top),
            Offset(rect.right, cy),
            Offset(cx, rect.bottom),
            Offset(rect.left, cy),
        ).forEach { anchor ->
            drawCircle(color = anchorColor, radius = r, center = anchor)
        }
    }

    // 居中/左上文本：多行布局（保留 \n、按宽度换行）；字号与内边距随画布缩放（世界 dp），
    // 与 SVG（14 世界单位）及导出渲染统一，保证任意缩放下排版一致
    if (node.text.isNotBlank()) {
        val paddingPx = TextPaddingDp.toPx() * viewport.scale
        val insetX = when (node.shape) {
            NodeShape.DIAMOND -> w * 0.12f
            NodeShape.PILL -> h * 0.28f
            else -> paddingPx
        }
        val insetY = when (node.shape) {
            NodeShape.DIAMOND -> h * 0.10f
            else -> paddingPx
        }
        val maxWidthPx = (w - insetX * 2f).toInt().coerceAtLeast(1)
        val paint = CanvasText.textPaint(style.text, NodeTextFontSize.toPx() * viewport.scale)
        val (layout, textX, textY) = when (node.textAlignment) {
            TextAlignment.TOP_LEFT -> {
                val layout = CanvasText.layout(node.text, paint, maxWidthPx, android.text.Layout.Alignment.ALIGN_NORMAL)
                Triple(layout, left + insetX, top + insetY)
            }
            TextAlignment.CENTER -> {
                val layout = CanvasText.layout(node.text, paint, maxWidthPx, android.text.Layout.Alignment.ALIGN_CENTER)
                Triple(layout, left + insetX, top + (h - layout.height) / 2f)
            }
        }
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

/** 起点光环：节点外扩 haloPx 的半透明描边环 */
private fun DrawScope.drawHalo(rect: Rect, color: Color, scale: Float) {
    val offset = (SourceHaloOffsetDp.toPx() * scale).coerceAtLeast(1f)
    val haloRect = inflate(rect, offset)
    drawRect(
        color = color.copy(alpha = 0.30f),
        topLeft = haloRect.topLeft,
        size = haloRect.size,
        style = Stroke(width = (SourceHaloWidthDp.toPx() * scale).coerceAtLeast(1f)),
    )
}

private fun inflate(rect: Rect, px: Float): Rect = Rect(
    rect.left - px,
    rect.top - px,
    rect.right + px,
    rect.bottom + px,
)

private fun diamondPath(rect: Rect): Path = Path().apply {
    moveTo(rect.center.x, rect.top)
    lineTo(rect.right, rect.center.y)
    lineTo(rect.center.x, rect.bottom)
    lineTo(rect.left, rect.center.y)
    close()
}
