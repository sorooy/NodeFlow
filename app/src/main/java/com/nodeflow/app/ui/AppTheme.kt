package com.nodeflow.app.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nodeflow.app.ui.theme.ThemeMode

/**
 * 应用主题（四档：跟随系统 / 亮色 / 暗色 / 紫色）。
 * 选择通过 SharedPreferences 记忆（与 AppLang 同一偏好文件）；旧版本布尔键
 * `is_dark_theme` 在首次启动时自动迁移为 DARK/LIGHT 并清理。
 * 实际深浅由 [ThemeMode.resolveDark] 结合系统 uiMode 解析（SYSTEM 模式自动跟随）。
 * 旋转/分屏与系统深浅变化由 Manifest configChanges 拦截（含 uiMode），Activity 不重建，
 * 画布状态与主题偏好天然保留。
 */
object AppTheme {

    var mode by mutableStateOf(ThemeMode.LIGHT)
        private set

    private const val PREFS = "nodeflow_settings"
    private const val KEY_MODE = "theme_mode"
    private const val KEY_LEGACY_DARK = "is_dark_theme"

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY_MODE, null)
            ?.let { name -> runCatching { ThemeMode.valueOf(name) }.getOrNull() }
        mode = stored ?: run {
            // 旧版本布尔偏好迁移：true → DARK，false/缺省 → LIGHT
            val migrated = if (prefs.getBoolean(KEY_LEGACY_DARK, false)) ThemeMode.DARK else ThemeMode.LIGHT
            prefs.edit().putString(KEY_MODE, migrated.name).remove(KEY_LEGACY_DARK).apply()
            migrated
        }
    }

    fun set(context: Context, themeMode: ThemeMode) {
        mode = themeMode
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_MODE, themeMode.name).apply()
    }
}
