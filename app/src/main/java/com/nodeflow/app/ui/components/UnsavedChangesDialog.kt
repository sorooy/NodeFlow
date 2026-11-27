package com.nodeflow.app.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.nodeflow.app.ui.S
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults

/**
 * 未保存离开确认弹窗（PRD §3）：保存 / 放弃更改 / 取消 三选一，取消无副作用。
 * 触发场景：清除画布、载入模板、导入 JSON、退出应用等可能丢失更改的操作。
 */
@Composable
fun UnsavedChangesDialog(
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(S.unsavedTitle) },
        text = { Text(S.unsavedMsg) },
        confirmButton = {
            TextButton(onClick = onSave) { Text(S.save) }
        },
        dismissButton = {
            TextButton(onClick = onDiscard) {
                Text(S.discard, color = NodeFlowThemeDefaults.colors.danger)
            }
            TextButton(onClick = onCancel) { Text(S.cancel) }
        },
    )
}
