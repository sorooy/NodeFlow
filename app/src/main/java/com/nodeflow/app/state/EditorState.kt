package com.nodeflow.app.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.nodeflow.app.model.Diagram
import com.nodeflow.app.model.FlowEdge
import com.nodeflow.app.model.FlowNode
import com.nodeflow.app.model.ViewportState
import com.nodeflow.app.util.CoordinateTransformer
import java.util.UUID

/** 连线标签弹窗请求：已选定起点与终点，等待用户输入标签（可空） */
data class EdgeLabelRequest(val sourceId: String, val targetId: String)

/**
 * 编辑器单一状态源（架构 §6）：视口、图内容、待保存状态与交互模式。
 * 节点/连线/文本变更置 isDirty；视口变化不算实质修改（PRD §3）。
 * 撤销/重做历史栈在 V2 任务接入。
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
        val anchorWorldX = (anchor.x - movedOffsetX) / (old.scale * density)
        val anchorWorldY = (anchor.y - movedOffsetY) / (old.scale * density)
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
     * 「适应」：有内容时按节点包围盒居中缩放适配（留白 24dp）；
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
        val left = nodes.minOf { it.x }
        val top = nodes.minOf { it.y }
        val right = nodes.maxOf { it.x + it.width }
        val bottom = nodes.maxOf { it.y + it.height }
        val boundsW = (right - left).coerceAtLeast(1f)
        val boundsH = (bottom - top).coerceAtLeast(1f)
        val marginPx = FIT_MARGIN_DP * density * 2
        val targetScale = minOf(
            (canvasSize.width - marginPx) / (boundsW * density),
            (canvasSize.height - marginPx) / (boundsH * density),
        ).coerceIn(MIN_SCALE, MAX_SCALE)
        viewport = ViewportState(
            offsetX = canvasSize.width / 2f - (left + boundsW / 2f) * targetScale * density,
            offsetY = canvasSize.height / 2f - (top + boundsH / 2f) * targetScale * density,
            scale = targetScale,
        )
    }

    /** 视口中心对应的世界坐标（dp） */
    private fun viewportCenterWorld(): Offset = Offset(
        x = CoordinateTransformer.screenToWorld(canvasSize.width / 2f, viewport.scale, viewport.offsetX, density),
        y = CoordinateTransformer.screenToWorld(canvasSize.height / 2f, viewport.scale, viewport.offsetY, density),
    )

    // ---- 图内容 ----

    var nodes by mutableStateOf(emptyList<FlowNode>())
        private set

    var edges by mutableStateOf(emptyList<FlowEdge>())
        private set

    var isDirty by mutableStateOf(false)
        private set

    /** 当前绑定的已保存文件；null 表示未保存过的新草稿（PRD §3） */
    var activeFileId: String? by mutableStateOf(null)
        private set

    var activeFileName: String? by mutableStateOf(null)
        private set

    /** 保存成功后由保存流程调用：绑定文件并清除待保存点 */
    fun markSaved(fileId: String, fileName: String) {
        activeFileId = fileId
        activeFileName = fileName
        isDirty = false
    }

    /** 清空画布成为新草稿（清除入口），文件绑定解除 */
    fun clearForNewDraft() {
        nodes = emptyList()
        edges = emptyList()
        viewport = ViewportState()
        activeFileId = null
        activeFileName = null
        selectedNodeId = null
        pendingEdgeSourceId = null
        nodeEditTargetId = null
        isDirty = false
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
        isDirty = false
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

    private fun markDirty() {
        isDirty = true
    }

    /** 保存成功后由存储流程调用，清除待保存点 */
    fun resetDirty() {
        isDirty = false
    }

    /** 「添加」按钮：在视口中心附近放置新节点，按已有数量错开避免重叠 */
    fun addNodeAtViewportCenter() {
        if (canvasSize == IntSize.Zero) return
        val center = viewportCenterWorld()
        val offset = (nodes.size % 8) * 24f
        nodes = nodes + FlowNode(
            id = UUID.randomUUID().toString(),
            x = center.x - FlowNode.DEFAULT_WIDTH / 2f + offset,
            y = center.y - FlowNode.DEFAULT_HEIGHT / 2f + offset,
            text = "节点 ${nodes.size + 1}",
        )
        markDirty()
    }

    /** 拖拽移动：屏幕像素增量换算为世界 dp 增量 */
    fun moveNodeBy(id: String, deltaPx: Offset) {
        val dx = deltaPx.x / (viewport.scale * density)
        val dy = deltaPx.y / (viewport.scale * density)
        nodes = nodes.map { node ->
            if (node.id == id) node.copy(x = node.x + dx, y = node.y + dy) else node
        }
        markDirty()
    }

    fun updateNodeText(id: String, text: String) {
        val node = nodes.firstOrNull { it.id == id } ?: return
        if (node.text == text) return
        nodes = nodes.map { if (it.id == id) it.copy(text = text) else it }
        markDirty()
    }

    /** 删除节点并级联删除关联连线 */
    fun deleteNode(id: String) {
        if (nodes.none { it.id == id }) return
        nodes = nodes.filterNot { it.id == id }
        edges = edges.filterNot { it.sourceId == id || it.targetId == id }
        if (selectedNodeId == id) selectedNodeId = null
        if (pendingEdgeSourceId == id) pendingEdgeSourceId = null
        markDirty()
    }

    /** 建立连线：禁止自连与重复边 */
    fun addEdge(sourceId: String, targetId: String, label: String?) {
        if (sourceId == targetId) return
        if (edges.any { it.sourceId == sourceId && it.targetId == targetId }) return
        edges = edges + FlowEdge(
            id = UUID.randomUUID().toString(),
            sourceId = sourceId,
            targetId = targetId,
            label = label?.trim()?.takeIf { it.isNotEmpty() },
        )
        markDirty()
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

    fun toggleConnectionMode() {
        connectionMode = !connectionMode
        pendingEdgeSourceId = null
        selectedNodeId = null
    }

    /** 画布点按路由：连线模式推进 / 选中 / 再次点按已选节点进入编辑 */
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
            node == null -> selectedNodeId = null
            selectedNodeId == node.id -> nodeEditTargetId = node.id
            else -> selectedNodeId = node.id
        }
    }

    fun confirmNodeEdit(text: String) {
        nodeEditTargetId?.let { updateNodeText(it, text) }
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

    companion object {
        const val MIN_SCALE = 0.25f
        const val MAX_SCALE = 4f
        const val ZOOM_STEP = 1.25f
        const val FIT_MARGIN_DP = 24f
    }
}
