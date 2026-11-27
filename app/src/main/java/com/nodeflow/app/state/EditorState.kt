package com.nodeflow.app.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.nodeflow.app.model.ViewportState

/**
 * 编辑器单一状态源（架构 §6）。
 * 本任务仅含视口状态；isDirty / activeFileId / 撤销历史栈在后续任务接入。
 */
class EditorState {

    var viewport by mutableStateOf(ViewportState())
        private set

    /** 画布像素尺寸，由 DotGridCanvas 上报；用于以画布中心缩放与「适应」复位 */
    var canvasSize: IntSize by mutableStateOf(IntSize.Zero)
        private set

    fun reportCanvasSize(size: IntSize) {
        canvasSize = size
    }

    /**
     * 双指手势：先平移，再以手势中心（anchor）为锚点缩放。
     * 缩放前后锚点指向同一世界坐标，保证捏合不漂移。
     */
    fun applyGesture(anchor: Offset, pan: Offset, zoomFactor: Float, density: Float) {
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
    fun zoomBy(factor: Float, density: Float) {
        val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
        applyGesture(center, Offset.Zero, factor, density)
    }

    /**
     * 「适应」：空内容时复位到 scale=1、世界原点居中。
     * 节点内容的包围盒适配在「可拖拽节点与连线」任务接入。
     */
    fun fitToContent() {
        if (canvasSize == IntSize.Zero) return
        viewport = ViewportState(
            offsetX = canvasSize.width / 2f,
            offsetY = canvasSize.height / 2f,
            scale = 1f,
        )
    }

    companion object {
        const val MIN_SCALE = 0.25f
        const val MAX_SCALE = 4f
        const val ZOOM_STEP = 1.25f
    }
}
