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
import com.nodeflow.app.ui.S

/**
 * 偏好设置与使用说明弹窗（承接原「更多」页职责，V2）：
 * - 语言选择：中文 / English（与顶栏 EN 按钮共用 AppLang，双向同步并持久化）；
 * - 使用说明：离线存储、待保存点、连线模式、属性面板、撤销/重做要点。
 */
@Composable
fun SettingsDialog(
    currentLang: Lang,
    onSelectLanguage: (Lang) -> Unit,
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
