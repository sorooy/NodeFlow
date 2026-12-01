package com.nodeflow.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
 * 设置弹窗（原「偏好设置」）：语言 / 四档主题 / 画布背景 / 数据备份与迁移 / 使用说明。
 * 内容区限高滚动，新增分区不挤压确认按钮（小屏横屏可完整浏览）。
 */
@Composable
fun SettingsDialog(
    currentLang: Lang,
    onSelectLanguage: (Lang) -> Unit,
    currentTheme: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit,
    currentBackground: CanvasBackgroundMode,
    onSelectBackground: (CanvasBackgroundMode) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(S.settingsTitle) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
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
                // 数据备份与迁移：全量图表 + 待办打包为单个 JSON（安全合并导入）
                Text(
                    text = S.backupSection,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = S.backupHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                // 纵向排列：中英文标签在窄弹窗内均完整显示（不截断）
                OutlinedButton(
                    onClick = onExportBackup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                ) {
                    Text(S.exportBackup, maxLines = 1)
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onImportBackup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                ) {
                    Text(S.importBackup, maxLines = 1)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = S.backupMergeHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = S.aboutTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                // 使用说明：按条目分行渲染（固定项目符号列 + 文本列），换行自动悬挂对齐
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    S.aboutText.lines()
                        .map { it.trim().removePrefix("·").trim() }
                        .filter { it.isNotEmpty() }
                        .forEach { tip ->
                            Row {
                                Text(
                                    text = "·",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(12.dp),
                                )
                                Text(
                                    text = tip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCancel) { Text(S.ok) }
        },
    )
}
