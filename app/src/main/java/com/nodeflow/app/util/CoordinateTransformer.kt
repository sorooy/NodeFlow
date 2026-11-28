package com.nodeflow.app.util

/**
 * 世界坐标（dp）与屏幕像素的统一换算工具。
 * 约定：screenPx = worldDp * scale * density + offset（offset 为该轴视口偏移）
 *
 * RULES §2.4：节点拖拽、点击选中、连线命中与渲染缩放平移必须统一走本工具换算，
 * 禁止在各处零散手写换算公式。
 */
object CoordinateTransformer {

    /** 世界坐标（dp，单轴）→ 屏幕像素。X 轴传 offsetX，Y 轴传 offsetY */
    fun worldToScreen(worldDp: Float, scale: Float, offset: Float, density: Float): Float =
        worldDp * scale * density + offset

    /** 屏幕像素 → 世界坐标（dp，单轴）。X 轴传 offsetX，Y 轴传 offsetY */
    fun screenToWorld(screenPx: Float, scale: Float, offset: Float, density: Float): Float =
        (screenPx - offset) / (scale * density)

    /** 世界长度（dp）→ 屏幕长度（px），与偏移无关 */
    fun worldSizeToScreen(worldDp: Float, scale: Float, density: Float): Float =
        worldDp * scale * density

    /** 屏幕长度（px）→ 世界长度（dp），与偏移无关（worldSizeToScreen 的逆） */
    fun screenSizeToWorld(screenPx: Float, scale: Float, density: Float): Float =
        screenPx / (scale * density)
}
