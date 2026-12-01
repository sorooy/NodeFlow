package com.nodeflow.app.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.nodeflow.app.canvas.EdgeGeometry
import com.nodeflow.app.canvas.EdgeLabelMetrics
import com.nodeflow.app.canvas.GuideOverlay
import com.nodeflow.app.canvas.LayoutManager
import com.nodeflow.app.canvas.SmartGuides
import com.nodeflow.app.model.Diagram
import com.nodeflow.app.model.FlowEdge
import com.nodeflow.app.model.FlowNode
import com.nodeflow.app.model.TextAlignment
import com.nodeflow.app.model.ViewportState
import com.nodeflow.app.util.CoordinateTransformer
import kotlin.math.abs
import java.util.UUID

/** 历史记录/已保存基线共用的内容快照（视口为视图状态，不参与历史，架构 §6） */
data class HistoryEntry(val nodes: List<FlowNode>, val edges: List<FlowEdge>)

/** 连线标签弹窗请求：已选定起点与终点，等待用户输入标签（可空） */
data class EdgeLabelRequest(val sourceId: String, val targetId: String)

/**
 * 编辑器单一状态源（架构 §6）：视口、图内容、历史栈、待保存状态与交互模式。
 *
 * 撤销/重做采用快照式历史栈：任何可逆修改（节点增删、拖拽结束位移、文本修改、
 * 连线增删、样式/形状变更）在变更前记录快照并入 undo 栈、清空 redo 栈（V2）。
 * 节点连续拖拽过程中不入栈，仅在手指抬起且位置变化时记录一次（RULES 拖拽合并）。
 *
 * isDirty 为派生值：当前内容与 savedContent 基线不一致即为未保存——
 * 撤销回退到已保存状态时待保存点自动熄灭，重做后自动亮起。
 */
class EditorState {

    // ---- 视口 ----

    var viewport by mutableStateOf(ViewportState())
        private set

    /** 画布像素尺寸，由 FlowCanvas 上报 */
    var canvasSize: IntSize by mutableStateOf(IntSize.Zero)
        private set

    /** 屏幕密度，由 FlowCanvas 上报，供状态层做坐标换算 */
    var density: Float by mutableStateOf(1f)
        private set

    fun reportCanvasSize(size: IntSize) {
        canvasSize = size
    }

    fun reportDensity(value: Float) {
        density = value
    }

    /**
     * 双指手势：先平移，再以手势中心（anchor）为锚点缩放。
     * 缩放前后锚点指向同一世界坐标，保证捏合不漂移。
     */
    fun applyGesture(anchor: Offset, pan: Offset, zoomFactor: Float) {
        val old = viewport
        val newScale = (old.scale * zoomFactor).coerceIn(MIN_SCALE, MAX_SCALE)
        val movedOffsetX = old.offsetX + pan.x
        val movedOffsetY = old.offsetY + pan.y
        val anchorWorldX = CoordinateTransformer.screenToWorld(anchor.x, old.scale, movedOffsetX, density)
        val anchorWorldY = CoordinateTransformer.screenToWorld(anchor.y, old.scale, movedOffsetY, density)
        viewport = ViewportState(
            offsetX = anchor.x - anchorWorldX * newScale * density,
            offsetY = anchor.y - anchorWorldY * newScale * density,
            scale = newScale,
        )
    }

    /** 快捷缩放（± 按钮）：以画布中心为锚点步进缩放 */
    fun zoomBy(factor: Float) {
        applyGesture(Offset(canvasSize.width / 2f, canvasSize.height / 2f), Offset.Zero, factor)
    }

    /**
     * 「适应」：按内容真实包围盒（节点 ∪ 连线曲线采样 ∪ 标签胶囊）居中缩放。
     * 四边留白：左右/上 56dp、底部 104dp（避让右下角缩放控件与底栏）；
     * 放大上限 125%，避免少节点小图被撑得过大贴边。
     * 空画布时复位到 scale=1、世界原点居中。
     */
    fun fitToContent() {
        if (canvasSize == IntSize.Zero) return
        if (nodes.isEmpty()) {
            viewport = ViewportState(
                offsetX = canvasSize.width / 2f,
                offsetY = canvasSize.height / 2f,
                scale = 1f,
            )
            return
        }
        var left = Float.MAX_VALUE
        var top = Float.MAX_VALUE
        var right = -Float.MAX_VALUE
        var bottom = -Float.MAX_VALUE
        fun include(x: Float, y: Float) {
            if (x < left) left = x
            if (y < top) top = y
            if (x > right) right = x
            if (y > bottom) bottom = y
        }

        // 节点矩形
        nodes.forEach { node ->
            include(node.x, node.y)
            include(node.x + node.width, node.y + node.height)
        }
        // 连线曲线 + 标签胶囊（世界 dp）：避免边缘标签被裁或贴边
        val nodeById = nodes.associateBy { it.id }
        edges.forEach { edge ->
            val source = nodeById[edge.sourceId] ?: return@forEach
            val target = nodeById[edge.targetId] ?: return@forEach
            val curve = EdgeGeometry.compute(source, target)
            for (i in 0..10) {
                val point = EdgeGeometry.bezierAt(
                    curve.start,
                    curve.c1,
                    curve.c2,
                    curve.end,
                    i / 10f,
                )
                include(point.x, point.y)
            }
            val label = edge.label?.takeIf { it.isNotBlank() } ?: return@forEach
            val capsule = EdgeLabelMetrics.capsuleSizeWorld(label)
            include(
                curve.labelCenter.x - capsule.width / 2f,
                curve.labelCenter.y - capsule.height / 2f,
            )
            include(
                curve.labelCenter.x + capsule.width / 2f,
                curve.labelCenter.y + capsule.height / 2f,
            )
        }

        val boundsW = (right - left).coerceAtLeast(1f)
        val boundsH = (bottom - top).coerceAtLeast(1f)
        val padSidePx = FIT_PADDING_SIDE_DP * density
        val padTopPx = FIT_PADDING_TOP_DP * density
        val padBottomPx = FIT_PADDING_BOTTOM_DP * density
        val availW = (canvasSize.width - padSidePx * 2f).coerceAtLeast(1f)
        val availH = (canvasSize.height - padTopPx - padBottomPx).coerceAtLeast(1f)
        val targetScale = minOf(
            availW / (boundsW * density),
            availH / (boundsH * density),
        ).coerceIn(MIN_SCALE, FIT_MAX_SCALE)
        // 以「可用区中心」定位：水平居中，垂直略偏上（底部控件不遮内容）
        val centerX = canvasSize.width / 2f
        val centerY = padTopPx + availH / 2f
        viewport = ViewportState(
            offsetX = centerX - (left + boundsW / 2f) * targetScale * density,
            offsetY = centerY - (top + boundsH / 2f) * targetScale * density,
            scale = targetScale,
        )
    }

    /** 视口中心对应的世界坐标（dp） */
    private fun viewportCenterWorld(): Offset = Offset(
        x = CoordinateTransformer.screenToWorld(canvasSize.width / 2f, viewport.scale, viewport.offsetX, density),
        y = CoordinateTransformer.screenToWorld(canvasSize.height / 2f, viewport.scale, viewport.offsetY, density),
    )

    /** 「整理」：分层自动排版（单条历史记录），完成后自动适配视口 */
    fun applyAutoLayout() {
        if (canvasSize == IntSize.Zero || nodes.size < 2) return
        val arranged = LayoutManager.arrange(nodes, edges)
        if (arranged == nodes) return
        recordHistory()
        nodes = arranged
        fitToContent()
    }

    /** 载入预设模板（作为未保存新草稿：基线为空，待保存点亮起；可撤销） */
    fun loadTemplate(nodes: List<FlowNode>, edges: List<FlowEdge>) {
        if (canvasSize == IntSize.Zero) return
        recordHistory()
        this.nodes = nodes
        this.edges = edges
        viewport = ViewportState(
            offsetX = canvasSize.width / 2f,
            offsetY = canvasSize.height / 2f,
            scale = 1f,
        )
        selectedNodeId = null
        pendingEdgeSourceId = null
        nodeEditTargetId = null
        edgeLabelRequest = null
    }

    /** 导入 JSON 图档：作为未绑定草稿载入（不覆盖任何已有文件，保存时走新建） */
    fun restoreUnbound(diagram: Diagram) {
        nodes = diagram.nodes
        edges = diagram.edges
        viewport = diagram.viewport
        activeFileId = null
        activeFileName = null
        selectedNodeId = null
        pendingEdgeSourceId = null
        selectedEdgeId = null
        edgeEditRequest = null
        nodeEditTargetId = null
        edgeLabelRequest = null
        undoStack = emptyList()
        redoStack = emptyList()
        pendingDragEntry = null
        dragGuides = null
        dragAnchorId = null
        savedContent = HistoryEntry(diagram.nodes, diagram.edges)
    }

    // ---- 图内容 ----

    var nodes by mutableStateOf(emptyList<FlowNode>())
        private set

    var edges by mutableStateOf(emptyList<FlowEdge>())
        private set

    // ---- 历史栈（撤销/重做）----

    var undoStack by mutableStateOf(emptyList<HistoryEntry>())
        private set

    var redoStack by mutableStateOf(emptyList<HistoryEntry>())
        private set

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    /** 已保存基线（markSaved / 加载 / 新草稿时更新） */
    private var savedContent by mutableStateOf(HistoryEntry(emptyList(), emptyList()))

    /** 派生待保存状态：内容与基线不一致即显示“待保存点”（PRD §3） */
    val isDirty: Boolean
        get() = nodes != savedContent.nodes || edges != savedContent.edges

    /** 变更前调用：当前内容入 undo 栈并清空 redo 栈 */
    private fun recordHistory() {
        undoStack = (undoStack + HistoryEntry(nodes, edges)).takeLast(MAX_HISTORY)
        redoStack = emptyList()
    }

    fun undo() {
        val entry = undoStack.lastOrNull() ?: return
        undoStack = undoStack.dropLast(1)
        redoStack = redoStack + HistoryEntry(nodes, edges)
        nodes = entry.nodes
        edges = entry.edges
        pendingDragEntry = null
        validateSelectionAfterHistory()
    }

    fun redo() {
        val entry = redoStack.lastOrNull() ?: return
        redoStack = redoStack.dropLast(1)
        undoStack = undoStack + HistoryEntry(nodes, edges)
        nodes = entry.nodes
        edges = entry.edges
        pendingDragEntry = null
        validateSelectionAfterHistory()
    }

    /** 历史跳转后校验选中态与弹窗目标，避免指向不存在的节点/连线端点 */
    private fun validateSelectionAfterHistory() {
        if (selectedNodeId != null && nodes.none { it.id == selectedNodeId }) selectedNodeId = null
        if (pendingEdgeSourceId != null && nodes.none { it.id == pendingEdgeSourceId }) pendingEdgeSourceId = null
        if (nodeEditTargetId != null && nodes.none { it.id == nodeEditTargetId }) nodeEditTargetId = null
        if (selectedEdgeId != null && edges.none { it.id == selectedEdgeId }) selectedEdgeId = null
        if (edgeEditRequest != null && edges.none { it.id == edgeEditRequest }) edgeEditRequest = null
        val request = edgeLabelRequest
        if (request != null && nodes.none { it.id == request.sourceId || it.id == request.targetId }) {
            edgeLabelRequest = null
        }
    }

    // ---- 拖拽合并：拖拽开始暂存快照，抬起且位移时一次性入栈 ----

    private var pendingDragEntry: HistoryEntry? = null

    /** 拖拽智能辅助线（瞬态 UI 状态：仅拖拽中存在，不入 Diagram/历史/导出，架构 §6） */
    var dragGuides: GuideOverlay? by mutableStateOf(null)
        private set

    /** 拖拽锚点：被拖节点拖拽起始的世界坐标（吸附候选基于「起点 + 累计原始位移」，保证越阈平滑脱离） */
    private var dragAnchorId: String? = null
    private var dragAnchor = Offset.Zero
    private var dragRawDelta = Offset.Zero

    /** 手指按下命中节点时调用，暂存拖拽前快照 */
    fun beginNodeDrag() {
        pendingDragEntry = HistoryEntry(nodes, edges)
        dragAnchorId = null // 锚点在首次 moveNodeBy 时按命中节点初始化
        dragRawDelta = Offset.Zero
        dragGuides = null
    }

    /** 手指抬起且发生过拖拽：暂存快照入栈（位置未变则丢弃） */
    fun commitNodeDrag() {
        val entry = pendingDragEntry
        pendingDragEntry = null
        if (entry != null && (nodes != entry.nodes || edges != entry.edges)) {
            undoStack = (undoStack + entry).takeLast(MAX_HISTORY)
            redoStack = emptyList()
        }
        dragGuides = null
        dragAnchorId = null
    }

    /** 拖拽被中断（如切双指变视口操作）：丢弃暂存快照，立即清除辅助线 */
    fun discardNodeDrag() {
        pendingDragEntry = null
        dragGuides = null
        dragAnchorId = null
    }

    // ---- 文件绑定 ----

    /** 当前绑定的已保存文件；null 表示未保存过的新草稿（PRD §3） */
    var activeFileId: String? by mutableStateOf(null)
        private set

    var activeFileName: String? by mutableStateOf(null)
        private set

    /** 保存成功后由保存流程调用：绑定文件并更新基线（待保存点熄灭） */
    fun markSaved(fileId: String, fileName: String) {
        activeFileId = fileId
        activeFileName = fileName
        savedContent = HistoryEntry(nodes, edges)
    }

    /** 清空画布成为新草稿（清除入口），文件绑定解除，历史栈重置 */
    fun clearForNewDraft() {
        nodes = emptyList()
        edges = emptyList()
        viewport = ViewportState()
        activeFileId = null
        activeFileName = null
        selectedNodeId = null
        pendingEdgeSourceId = null
        nodeEditTargetId = null
        edgeLabelRequest = null
        selectedEdgeId = null
        edgeEditRequest = null
        undoStack = emptyList()
        redoStack = emptyList()
        pendingDragEntry = null
        dragGuides = null
        dragAnchorId = null
        savedContent = HistoryEntry(emptyList(), emptyList())
    }

    /** 从已保存图档恢复编辑状态并绑定文件（文件列表「打开」，PRD §4） */
    fun restoreFromDiagram(diagram: Diagram, fileId: String, fileName: String) {
        nodes = diagram.nodes
        edges = diagram.edges
        viewport = diagram.viewport
        activeFileId = fileId
        activeFileName = fileName
        selectedNodeId = null
        pendingEdgeSourceId = null
        nodeEditTargetId = null
        edgeLabelRequest = null
        selectedEdgeId = null
        edgeEditRequest = null
        undoStack = emptyList()
        redoStack = emptyList()
        pendingDragEntry = null
        dragGuides = null
        dragAnchorId = null
        savedContent = HistoryEntry(diagram.nodes, diagram.edges)
    }

    /** 解除文件绑定（画布内容保留；文件被删除后再次保存将走新文件流程） */
    fun unbindFile() {
        activeFileId = null
        activeFileName = null
    }

    /** 重命名后同步当前绑定的文件名显示 */
    fun renameActiveFile(newName: String) {
        if (activeFileId != null) activeFileName = newName
    }

    // ---- 图内容操作（均先记录历史再变更）----

    /** 「添加」按钮：在视口中心附近放置新节点，按已有数量错开避免重叠 */
    fun addNodeAtViewportCenter() {
        if (canvasSize == IntSize.Zero) return
        recordHistory()
        val center = viewportCenterWorld()
        val offset = (nodes.size % 8) * 24f
        nodes = nodes + FlowNode(
            id = UUID.randomUUID().toString(),
            x = center.x - FlowNode.DEFAULT_WIDTH / 2f + offset,
            y = center.y - FlowNode.DEFAULT_HEIGHT / 2f + offset,
            text = "节点 ${nodes.size + 1}",
        )
    }

    /** 拖拽移动：像素增量换算世界 dp，经智能吸附校正后落位（不入历史，入栈见 commitNodeDrag） */
    fun moveNodeBy(id: String, deltaPx: Offset) {
        val node = nodes.firstOrNull { it.id == id } ?: return
        val dx = CoordinateTransformer.screenSizeToWorld(deltaPx.x, viewport.scale, density)
        val dy = CoordinateTransformer.screenSizeToWorld(deltaPx.y, viewport.scale, density)
        // 候选位置 = 拖拽起点 + 累计原始位移（不经吸附修正），吸附只校正最终落点：
        // 手指缓慢拖离吸附线时候选越出 6dp 阈值即刻脱离，不会黏线
        if (dragAnchorId != id) {
            dragAnchorId = id
            dragAnchor = Offset(node.x, node.y)
            dragRawDelta = Offset.Zero
        }
        dragRawDelta = Offset(dragRawDelta.x + dx, dragRawDelta.y + dy)
        val candidateX = dragAnchor.x + dragRawDelta.x
        val candidateY = dragAnchor.y + dragRawDelta.y
        val snap = SmartGuides.compute(
            candidateX = candidateX,
            candidateY = candidateY,
            width = node.width,
            height = node.height,
            others = nodes.filter { it.id != id },
        )
        nodes = nodes.map { n ->
            if (n.id == id) n.copy(x = candidateX + snap.snapDx, y = candidateY + snap.snapDy) else n
        }
        dragGuides = snap.overlay.takeIf { !it.isEmpty }
    }

    /**
     * 修改节点文本；[autoHeight] 非空时同步写入自适应高度（同一快照，一次撤销回退）。
     * 文本与高度均无变化时不入历史栈。
     */
    fun updateNodeText(id: String, text: String, autoHeight: Float? = null) {
        val node = nodes.firstOrNull { it.id == id } ?: return
        val newHeight = autoHeight ?: node.height
        if (node.text == text && node.height == newHeight) return
        recordHistory()
        nodes = nodes.map {
            if (it.id == id) it.copy(text = text, height = newHeight) else it
        }
    }

    /** 删除节点并级联删除关联连线（可撤销恢复） */
    fun deleteNode(id: String) {
        if (nodes.none { it.id == id }) return
        recordHistory()
        nodes = nodes.filterNot { it.id == id }
        edges = edges.filterNot { it.sourceId == id || it.targetId == id }
        if (selectedNodeId == id) selectedNodeId = null
        if (pendingEdgeSourceId == id) pendingEdgeSourceId = null
        if (selectedEdgeId != null && edges.none { it.id == selectedEdgeId }) selectedEdgeId = null
        if (edgeEditRequest != null && edges.none { it.id == edgeEditRequest }) edgeEditRequest = null
    }

    /** 建立连线：禁止自连与重复边 */
    fun addEdge(sourceId: String, targetId: String, label: String?) {
        if (sourceId == targetId) return
        if (edges.any { it.sourceId == sourceId && it.targetId == targetId }) return
        recordHistory()
        edges = edges + FlowEdge(
            id = UUID.randomUUID().toString(),
            sourceId = sourceId,
            targetId = targetId,
            label = label?.trim()?.takeIf { it.isNotEmpty() },
        )
    }

    /** 世界坐标命中测试：后加入（上层优先） */
    fun hitTestNode(worldX: Float, worldY: Float): FlowNode? =
        nodes.lastOrNull { it.contains(worldX, worldY) }

    /** 屏幕像素坐标命中测试（手势入口用） */
    fun nodeAtScreen(screenX: Float, screenY: Float): FlowNode? {
        val worldX = CoordinateTransformer.screenToWorld(screenX, viewport.scale, viewport.offsetX, density)
        val worldY = CoordinateTransformer.screenToWorld(screenY, viewport.scale, viewport.offsetY, density)
        return hitTestNode(worldX, worldY)
    }

    // ---- 交互模式与弹窗请求 ----

    var connectionMode by mutableStateOf(false)
        private set

    var selectedNodeId: String? by mutableStateOf(null)
        private set

    /** 连线模式：已选定的起点节点 */
    var pendingEdgeSourceId: String? by mutableStateOf(null)
        private set

    /** 节点编辑弹窗目标；非空表示请求打开编辑框 */
    var nodeEditTargetId: String? by mutableStateOf(null)
        private set

    /** 连线标签弹窗请求；非空表示请求打开标签输入框 */
    var edgeLabelRequest: EdgeLabelRequest? by mutableStateOf(null)
        private set

    /** 选中连线（点按连线/标签；驱动高亮渲染） */
    var selectedEdgeId: String? by mutableStateOf(null)
        private set

    /** 连线编辑弹窗请求（已有连线：标签再编辑 + 删除入口） */
    var edgeEditRequest: String? by mutableStateOf(null)
        private set

    fun toggleConnectionMode() {
        connectionMode = !connectionMode
        pendingEdgeSourceId = null
        selectedNodeId = null
        selectedEdgeId = null
        edgeEditRequest = null
    }

    /** 画布点按路由：连线模式推进 / 标签命中优先 / 选中 / 再次点按已选节点进入编辑 */
    fun handleTap(screenX: Float, screenY: Float) {
        val node = nodeAtScreen(screenX, screenY)

        if (connectionMode) {
            when {
                node == null -> pendingEdgeSourceId = null
                pendingEdgeSourceId == null -> pendingEdgeSourceId = node.id
                pendingEdgeSourceId == node.id -> pendingEdgeSourceId = null // 再点起点取消
                else -> edgeLabelRequest = EdgeLabelRequest(pendingEdgeSourceId!!, node.id)
            }
            return
        }

        when {
            // 标签为小目标且可能叠在节点矩形内 → 优先命中；节点次之；线条（12dp 容差）最后
            labelAtScreen(screenX, screenY) != null -> {
                selectedNodeId = null
                selectEdge(screenX, screenY)
            }
            node != null -> {
                selectedEdgeId = null
                edgeEditRequest = null
                when {
                    selectedNodeId == node.id -> nodeEditTargetId = node.id
                    else -> selectedNodeId = node.id
                }
            }
            edgeAtScreen(screenX, screenY) != null -> {
                selectedNodeId = null
                selectEdge(screenX, screenY)
            }
            else -> {
                selectedNodeId = null
                selectedEdgeId = null
            }
        }
    }

    /** 屏幕像素命中连线标签胶囊（仅标签矩形，世界 dp） */
    fun labelAtScreen(screenX: Float, screenY: Float): FlowEdge? {
        val worldX = CoordinateTransformer.screenToWorld(screenX, viewport.scale, viewport.offsetX, density)
        val worldY = CoordinateTransformer.screenToWorld(screenY, viewport.scale, viewport.offsetY, density)
        val nodeById = nodes.associateBy { it.id }
        for (edge in edges.asReversed()) {
            val label = edge.label?.takeIf { it.isNotBlank() } ?: continue
            val source = nodeById[edge.sourceId] ?: continue
            val target = nodeById[edge.targetId] ?: continue
            val c = EdgeGeometry.compute(source, target).labelCenter
            // 胶囊尺寸与渲染同源（世界 dp）：字号 12 + 内边距 10×5，随缩放天然一致
            val capsule = EdgeLabelMetrics.capsuleSizeWorld(label)
            if (abs(worldX - c.x) <= capsule.width / 2f && abs(worldY - c.y) <= capsule.height / 2f) {
                return edge
            }
        }
        return null
    }

    /** 屏幕像素命中连线曲线（贝塞尔采样，12dp 容差），未命中返回 null */
    fun edgeAtScreen(screenX: Float, screenY: Float): FlowEdge? {
        val worldX = CoordinateTransformer.screenToWorld(screenX, viewport.scale, viewport.offsetX, density)
        val worldY = CoordinateTransformer.screenToWorld(screenY, viewport.scale, viewport.offsetY, density)
        val nodeById = nodes.associateBy { it.id }
        // 上层（列表后段）优先，与连线绘制顺序一致
        for (edge in edges.asReversed()) {
            val source = nodeById[edge.sourceId] ?: continue
            val target = nodeById[edge.targetId] ?: continue
            val curve = EdgeGeometry.compute(source, target)
            val tolerance = (12f / viewport.scale).coerceAtLeast(6f)
            if (EdgeGeometry.hitTest(curve, worldX, worldY, tolerance)) return edge
        }
        return null
    }

    /** 点按命中标签/连线：置选中并请求打开编辑弹窗 */
    fun selectEdge(screenX: Float, screenY: Float): Boolean {
        val edge = labelAtScreen(screenX, screenY) ?: edgeAtScreen(screenX, screenY) ?: return false
        selectedEdgeId = edge.id
        edgeEditRequest = edge.id
        return true
    }

    /** 属性面板「编辑文本」：打开当前选中节点的编辑弹窗 */
    fun openNodeEditor() {
        selectedNodeId?.let { nodeEditTargetId = it }
    }

    fun confirmNodeEdit(text: String, autoHeight: Float? = null) {
        nodeEditTargetId?.let { updateNodeText(it, text, autoHeight) }
        nodeEditTargetId = null
    }

    fun cancelNodeEdit() {
        nodeEditTargetId = null
    }

    fun deleteNodeFromEdit() {
        nodeEditTargetId?.let { deleteNode(it) }
        nodeEditTargetId = null
    }

    fun confirmEdgeLabel(label: String) {
        edgeLabelRequest?.let { addEdge(it.sourceId, it.targetId, label) }
        edgeLabelRequest = null
        pendingEdgeSourceId = null
    }

    fun cancelEdgeLabel() {
        edgeLabelRequest = null
        pendingEdgeSourceId = null
    }

    /** 连线编辑：标签再编辑（留空移除标签）；有实际变化才入栈 */
    fun updateEdgeLabel(id: String, label: String) {
        val edge = edges.firstOrNull { it.id == id } ?: return
        val newLabel = label.trim().takeIf { it.isNotBlank() }
        if (edge.label == newLabel) return
        recordHistory()
        edges = edges.map { if (it.id == id) it.copy(label = newLabel) else it }
    }

    /** 删除连线（可撤销恢复）；级联清除选中与编辑请求 */
    fun deleteEdge(id: String) {
        if (edges.none { it.id == id }) return
        recordHistory()
        edges = edges.filter { it.id != id }
        if (selectedEdgeId == id) selectedEdgeId = null
        edgeEditRequest = null
    }

    /** 关闭连线编辑弹窗（保留选中高亮，点空白处取消选中） */
    fun closeEdgeEdit() {
        edgeEditRequest = null
    }

    fun cancelEdgeEdit() {
        edgeEditRequest = null
    }

    // ---- 节点样式（颜色 Token，PRD/V2 面板）----

    /** 设置节点边框颜色 Token（null = 主题默认） */
    fun setNodeBorderColor(id: String, token: String?) =
        applyNodeEdit(id) { it.copy(borderColorToken = token) }

    /** 设置节点文字颜色 Token */
    fun setNodeTextColor(id: String, token: String?) =
        applyNodeEdit(id) { it.copy(textColorToken = token) }

    /** 设置节点填充颜色 Token */
    fun setNodeFillColor(id: String, token: String?) =
        applyNodeEdit(id) { it.copy(fillColorToken = token) }

    /** 设置节点尺寸（面板步进调节；范围钳制，每次点击一条历史） */
    fun setNodeSize(id: String, width: Float, height: Float) =
        applyNodeEdit(id) {
            it.copy(
                width = width.coerceIn(SIZE_MIN_W, SIZE_MAX_W),
                height = height.coerceIn(SIZE_MIN_H, SIZE_MAX_H),
            )
        }

    /** 「切换形状」：按 SHAPE_CYCLE 循环（圆角矩形→矩形→菱形→胶囊） */
    fun cycleNodeShape(id: String) =
        applyNodeEdit(id) { it.copy(shape = FlowNode.nextShape(it.shape)) }

    /** 直接设置文本对齐（面板双选项按钮）；无实际变化不入栈 */
    fun setTextAlignment(id: String, alignment: TextAlignment) =
        applyNodeEdit(id) { it.copy(textAlignment = alignment) }

    /** 样式/形状变更：无实际变化不入栈；有变化先记录历史 */
    private fun applyNodeEdit(id: String, transform: (FlowNode) -> FlowNode) {
        val node = nodes.firstOrNull { it.id == id } ?: return
        val updated = transform(node)
        if (updated == node) return
        recordHistory()
        nodes = nodes.map { if (it.id == id) updated else it }
    }

    companion object {
        const val MIN_SCALE = 0.25f
        const val MAX_SCALE = 4f
        const val ZOOM_STEP = 1.25f

        /** 「适应」留白与放大上限（世界/屏幕 dp）：避免小图撑满贴边 */
        const val FIT_PADDING_SIDE_DP = 56f
        const val FIT_PADDING_TOP_DP = 56f
        const val FIT_PADDING_BOTTOM_DP = 104f
        const val FIT_MAX_SCALE = 1.25f
        const val SIZE_MIN_W = 80f
        const val SIZE_MAX_W = 320f
        const val SIZE_MIN_H = 40f
        const val SIZE_MAX_H = 160f
        const val SIZE_STEP_DP = 20f
        const val MAX_HISTORY = 100
    }
}
