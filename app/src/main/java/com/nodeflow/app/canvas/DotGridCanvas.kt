package com.nodeflow.app.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.nodeflow.app.state.EditorState
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults
import com.nodeflow.app.util.CoordinateTransformer
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** 点阵间距（世界 dp） */
private const val GRID_SPACING_DP = 24f

/**
 * 点阵画布：网格绘制 + 双指缩放/平移手势 + 缩放倍率覆盖层。
 * 绘制与命中换算统一走 CoordinateTransformer（RULES §2.4）。
 */
@Composable
fun DotGridCanvas(
    state: EditorState,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val colors = NodeFlowThemeDefaults.colors

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged(state::reportCanvasSize)
                .pointerInput(state) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        state.applyGesture(centroid, pan, zoom, density)
                    }
                },
        ) {
            val vp = state.viewport
            // 当前可见的世界矩形（dp）
            val worldLeft = CoordinateTransformer.screenToWorld(0f, vp.scale, vp.offsetX, density)
            val worldTop = CoordinateTransformer.screenToWorld(0f, vp.scale, vp.offsetY, density)
            val worldRight = CoordinateTransformer.screenToWorld(size.width, vp.scale, vp.offsetX, density)
            val worldBottom = CoordinateTransformer.screenToWorld(size.height, vp.scale, vp.offsetY, density)

            // 屏幕间距过小时按整数倍放大世界间距，控制可见点数
            var spacingDp = GRID_SPACING_DP
            val baseSpacingPx = CoordinateTransformer.worldSizeToScreen(GRID_SPACING_DP, vp.scale, density)
            val minSpacingPx = 10.dp.toPx()
            if (baseSpacingPx < minSpacingPx) {
                spacingDp = GRID_SPACING_DP * ceil(minSpacingPx / baseSpacingPx)
            }

            val startX = floor(worldLeft / spacingDp)
            val startY = floor(worldTop / spacingDp)
            val points = ArrayList<Offset>()
            var worldY = startY * spacingDp
            while (worldY <= worldBottom) {
                var worldX = startX * spacingDp
                while (worldX <= worldRight) {
                    points += Offset(
                        CoordinateTransformer.worldToScreen(worldX, vp.scale, vp.offsetX, density),
                        CoordinateTransformer.worldToScreen(worldY, vp.scale, vp.offsetY, density),
                    )
                    worldX += spacingDp
                }
                worldY += spacingDp
            }
            drawPoints(
                points = points,
                pointMode = PointMode.Points,
                color = colors.canvasDot,
                strokeWidth = 2.dp.toPx(),
            )
        }

        // 右下角：缩放百分比 + 快捷缩放按钮
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                shadowElevation = 2.dp,
                color = MaterialTheme.colorScheme.surface,
            ) {
                Text(
                    text = "${(state.viewport.scale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            Surface(shape = CircleShape, shadowElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
                IconButton(onClick = { state.zoomBy(EditorState.ZOOM_STEP, density) }) {
                    Text("+")
                }
            }
            Surface(shape = CircleShape, shadowElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
                IconButton(onClick = { state.zoomBy(1f / EditorState.ZOOM_STEP, density) }) {
                    Text("−")
                }
            }
        }
    }
}
