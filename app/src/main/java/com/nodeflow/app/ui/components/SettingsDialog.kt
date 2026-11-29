package com.nodeflow.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nodeflow.app.ui.AppLang
import com.nodeflow.app.ui.AppLang.Lang
import com.nodeflow.app.ui.CanvasBackgroundMode
import com.nodeflow.app.ui.S
import com.nodeflow.app.ui.theme.ThemeMode

/**
 * 偏好设置与使用说明弹窗（承接原「更多」页职责，V2）：
 * - 语言选择：中文 / English（与顶栏 EN 按钮共用 AppLang，双向同步并持久化）；
 * - 使用说明：离线存储、待保存点、连线模式、属性面板、撤销/重做要点。
 */
@Composable
fun SettingsDialog(
    currentLang: Lang,
    onSelectLanguage: (Lang) -> Unit,
    currentTheme: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit,
    currentBackground: CanvasBackgroundMode,
    onSelectBackground: (CanvasBackgroundMode) -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(S.settingsTitle) },
        text = {
            Column {
                Text(
                    text = S.settingsLanguage,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val zhSelected = currentLang == Lang.ZH
                    Text(
                        text = S.langZh,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (zhSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectLanguage(Lang.ZH) },
                    )
                    val enSelected = currentLang == Lang.EN
                    Text(
                        text = S.langEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (enSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectLanguage(Lang.EN) },
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = S.settingsTheme,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                // 四档主题：跟随系统 / 亮色 / 暗色 / 紫色（与顶栏菜单双向同步）
                val themeOptions = listOf(
                    ThemeMode.SYSTEM to S.themeSystem,
                    ThemeMode.LIGHT to S.themeLightMode,
                    ThemeMode.DARK to S.themeDarkMode,
                    ThemeMode.PURPLE to S.themePurple,
                )
                themeOptions.chunked(2).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        row.forEach { (mode, label) ->
                            val selected = currentTheme == mode
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 6.dp)
                                    .clickable { onSelectTheme(mode) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = S.settingsCanvasBg,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                // 画布背景：点阵 / 纯白（视图偏好，即时生效并持久化）
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val dotsSelected = currentBackground == CanvasBackgroundMode.DOTS
                    Text(
                        text = S.canvasBgDots,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (dotsSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectBackground(CanvasBackgroundMode.DOTS) },
                    )
                    val plainSelected = currentBackground == CanvasBackgroundMode.PLAIN
                    Text(
                        text = S.canvasBgPlain,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (plainSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectBackground(CanvasBackgroundMode.PLAIN) },
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = S.aboutTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = S.aboutText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onCancel) { Text(S.ok) }
        },
    )
}
