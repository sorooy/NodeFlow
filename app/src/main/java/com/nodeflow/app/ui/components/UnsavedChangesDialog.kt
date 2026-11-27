package com.nodeflow.app.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults

/**
 * 未保存离开确认弹窗（PRD §3）：保存 / 放弃更改 / 取消 三选一，取消无副作用。
 * 触发场景：清除画布、退出应用等可能丢失更改的操作。
 */
@Composable
fun UnsavedChangesDialog(
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("未保存的更改") },
        text = { Text("当前图档存在未保存的修改，继续前要保存吗？") },
        confirmButton = {
            TextButton(onClick = onSave) { Text("保存") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDiscard) {
                    Text("放弃更改", color = NodeFlowThemeDefaults.colors.danger)
                }
                TextButton(onClick = onCancel) { Text("取消") }
            }
        },
    )
}
