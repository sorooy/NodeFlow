package com.nodeflow.app.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.nodeflow.app.state.EditorState
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults
import com.nodeflow.app.ui.theme.NodePalette
import com.nodeflow.app.util.CoordinateTransformer
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** 点阵间距（世界 dp） */
private const val GRID_SPACING_DP = 24f

/**
 * 流程画布：点阵网格 + 连线层 + 节点层 + 统一手势路由（点按/拖拽/双指）+ 缩放覆盖层。
 * 手势边界（RULES §2.6）：点按与单指拖拽先做节点命中，命中则拖节点，否则操作视口；
 * 双指一律缩放/平移视口。全部换算走 CoordinateTransformer。
 */
@Composable
fun FlowCanvas(
    state: EditorState,
    modifier: Modifier = Modifier,
    showGrid: Boolean = true,
) {
    val density = LocalDensity.current.density
    val colors = NodeFlowThemeDefaults.colors
    val primary = MaterialTheme.colorScheme.primary

    SideEffect { state.reportDensity(density) }

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged(state::reportCanvasSize)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downPos = down.position
                        val hitNodeId = state.nodeAtScreen(downPos.x, downPos.y)?.id
                        // 连线模式下拖动一律操作视口，避免与选起点冲突
                        var dragNodeId: String? = if (state.connectionMode) null else hitNodeId
                        if (dragNodeId != null) state.beginNodeDrag()
                        var totalMove = 0f
                        var dragStarted = false
                        var multiTouch = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) {
                                when {
                                    // 拖拽结束：一次性入栈（拖拽合并，未位移则丢弃）
                                    dragStarted && dragNodeId != null -> state.commitNodeDrag()
                                    else -> state.discardNodeDrag()
                                }
                                if (!dragStarted && !multiTouch) {
                                    state.handleTap(downPos.x, downPos.y)
                                }
                                break
                            }
                            if (pressed.size >= 2) {
                                multiTouch = true
                                dragNodeId = null
                                state.discardNodeDrag() // 拖拽转视口操作：丢弃暂存快照
                                val a = pressed[0]
                                val b = pressed[1]
                                val prevDist = (a.previousPosition - b.previousPosition).getDistance()
                                val curDist = (a.position - b.position).getDistance()
                                val zoom = if (prevDist > 1f) curDist / prevDist else 1f
                                val prevCentroid = (a.previousPosition + b.previousPosition) / 2f
                                val curCentroid = (a.position + b.position) / 2f
                                state.applyGesture(curCentroid, curCentroid - prevCentroid, zoom)
                                event.changes.forEach { it.consume() }
                            } else {
                                val change = pressed[0]
                                val delta = change.position - change.previousPosition
                                totalMove += delta.getDistance()
                                if (totalMove > viewConfiguration.touchSlop) dragStarted = true
                                if (dragStarted) {
                                    val target = dragNodeId
                                    if (target != null) {
                                        state.moveNodeBy(target, delta)
                                    } else {
                                        state.applyGesture(Offset.Zero, delta, 1f)
                                    }
                                }
                                change.consume()
                            }
                        }
                    }
                },
        ) {
            val vp = state.viewport

            // ---- 点阵网格（纯白背景模式下整段跳过：零计算开销）----
            if (showGrid) {
                val worldLeft = CoordinateTransformer.screenToWorld(0f, vp.scale, vp.offsetX, density)
                val worldTop = CoordinateTransformer.screenToWorld(0f, vp.scale, vp.offsetY, density)
                val worldRight = CoordinateTransformer.screenToWorld(size.width, vp.scale, vp.offsetX, density)
                val worldBottom = CoordinateTransformer.screenToWorld(size.height, vp.scale, vp.offsetY, density)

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
                    // 点径随画布缩放（世界 2dp），1px 保底避免极小倍率下消失
                    strokeWidth = (2.dp.toPx() * vp.scale).coerceAtLeast(1f),
                )
            }

            // ---- 节点层 ----
            for (node in state.nodes) {
                drawNode(
                    node = node,
                    viewport = vp,
                    density = density,
                    style = NodePalette.resolve(node, colors),
                    isSelected = node.id == state.selectedNodeId,
                    isConnectionSource = node.id == state.pendingEdgeSourceId,
                    selectionColor = primary,
                    connectionSourceColor = primary,
                    showAnchors = state.connectionMode,
                    anchorColor = primary,
                )
            }

            // ---- 连线层（绘制在节点之上：重叠节点的连线锚点落在节点矩形内部，
            // 若先画会被节点填充遮蔽；非重叠场景线段在节点边界外，顺序无影响）----
            val nodeById = state.nodes.associateBy { it.id }
            for (edge in state.edges) {
                val source = nodeById[edge.sourceId] ?: continue
                val target = nodeById[edge.targetId] ?: continue
                drawEdge(
                    edge = edge,
                    source = source,
                    target = target,
                    viewport = vp,
                    density = density,
                    colors = colors,
                    isSelected = edge.id == state.selectedEdgeId,
                    selectionColor = primary,
                )
            }

            // ---- 智能辅助对齐线（拖拽吸附时显示）：绘制在节点/连线之上——对齐列常与
            // 节点边缘/中心重合，垫在下层会被两侧节点填充完全遮挡；1.5dp 细虚线瞬态覆盖
            // 为设计工具标准做法。仅存在于画布 UI 层，导出与缩略图不含此层 ----
            state.dragGuides?.let { guides ->
                val guideColor = colors.smartGuide
                val guideStroke = 1.5.dp.toPx()
                val dash = PathEffect.dashPathEffect(
                    floatArrayOf(8.dp.toPx(), 6.dp.toPx()),
                    0f,
                )
                for (line in guides.vertical) {
                    drawLine(
                        color = guideColor,
                        start = Offset(
                            CoordinateTransformer.worldToScreen(line.axis, vp.scale, vp.offsetX, density),
                            CoordinateTransformer.worldToScreen(line.start, vp.scale, vp.offsetY, density),
                        ),
                        end = Offset(
                            CoordinateTransformer.worldToScreen(line.axis, vp.scale, vp.offsetX, density),
                            CoordinateTransformer.worldToScreen(line.end, vp.scale, vp.offsetY, density),
                        ),
                        strokeWidth = guideStroke,
                        cap = StrokeCap.Round,
                        pathEffect = dash,
                    )
                }
                for (line in guides.horizontal) {
                    drawLine(
                        color = guideColor,
                        start = Offset(
                            CoordinateTransformer.worldToScreen(line.start, vp.scale, vp.offsetX, density),
                            CoordinateTransformer.worldToScreen(line.axis, vp.scale, vp.offsetY, density),
                        ),
                        end = Offset(
                            CoordinateTransformer.worldToScreen(line.end, vp.scale, vp.offsetX, density),
                            CoordinateTransformer.worldToScreen(line.axis, vp.scale, vp.offsetY, density),
                        ),
                        strokeWidth = guideStroke,
                        cap = StrokeCap.Round,
                        pathEffect = dash,
                    )
                }
            }
        }

        // ---- 右下角：缩放百分比 + 快捷缩放按钮 ----
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // 缩放胶囊：底色走 zoomPill 语义键（浅紫 #E8DEF8 / 深紫 #4A4458），10dp 圆角对齐设计稿比例
            Surface(
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 2.dp,
                color = NodeFlowThemeDefaults.colors.zoomPill,
            ) {
                Text(
                    text = "${(state.viewport.scale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            Surface(
                shape = CircleShape,
                shadowElevation = 2.dp,
                color = NodeFlowThemeDefaults.colors.zoomPill,
            ) {
                IconButton(onClick = { state.zoomBy(EditorState.ZOOM_STEP) }) {
                    Text("+")
                }
            }
            Surface(
                shape = CircleShape,
                shadowElevation = 2.dp,
                color = NodeFlowThemeDefaults.colors.zoomPill,
            ) {
                IconButton(onClick = { state.zoomBy(1f / EditorState.ZOOM_STEP) }) {
                    Text("−")
                }
            }
        }
    }
}
