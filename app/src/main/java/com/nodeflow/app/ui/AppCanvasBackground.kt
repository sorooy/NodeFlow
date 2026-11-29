package com.nodeflow.app.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** 画布背景模式（纯视图偏好，持久化；不参与模型/JSON/历史栈/导出） */
enum class CanvasBackgroundMode { DOTS, PLAIN }

/**
 * 画布背景偏好：点阵 / 纯白。切换即时重组画布（节点/连线/交互不受影响），
 * 重启保持；导出与缩略图从不绘制网格，两种模式导出一致。
 */
object AppCanvasBackground {

    var mode by mutableStateOf(CanvasBackgroundMode.DOTS)
        private set

    private const val PREFS = "nodeflow_settings"
    private const val KEY = "canvas_background_mode"

    fun init(context: Context) {
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null)
        mode = stored
            ?.let { name -> runCatching { CanvasBackgroundMode.valueOf(name) }.getOrNull() }
            ?: CanvasBackgroundMode.DOTS
    }

    fun set(context: Context, backgroundMode: CanvasBackgroundMode) {
        mode = backgroundMode
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, backgroundMode.name).apply()
    }
}
