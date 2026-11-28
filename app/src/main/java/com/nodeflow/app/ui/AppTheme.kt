package com.nodeflow.app.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 应用主题（深浅色）：跟随顶栏日/月按钮即时切换，
 * 选择通过 SharedPreferences 记忆（进程被杀或下次启动保持，与 AppLang 同一偏好文件）。
 * 旋转等配置变更由 Manifest configChanges 拦截（Activity 不重建），画布状态与主题天然保留。
 */
object AppTheme {

    var isDark by mutableStateOf(false)
        private set

    private const val PREFS = "nodeflow_settings"
    private const val KEY = "is_dark_theme"

    fun init(context: Context) {
        isDark = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY, false)
    }

    fun set(context: Context, dark: Boolean) {
        isDark = dark
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY, dark).apply()
    }

    fun toggle(context: Context) = set(context, !isDark)
}
