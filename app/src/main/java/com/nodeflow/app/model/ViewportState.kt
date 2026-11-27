package com.nodeflow.app.model

/**
 * 视口状态：世界坐标 → 屏幕像素 的换算参数（架构 §5.2）。
 * offset 为世界原点相对画布左上角的屏幕像素偏移；scale ∈ [0.25, 4]（钳制在 state/ 层执行）。
 */
data class ViewportState(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1f,
)
