package com.nodeflow.app.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults

/**
 * 删除确认弹窗（PRD §4）：删除文件与对应缩略图，二次确认后执行；取消保留原文件。
 */
@Composable
fun DeleteConfirmDialog(
    fileName: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("删除流程图") },
        text = { Text("将删除「$fileName」及其缩略图，此操作不可恢复。确定删除吗？") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("删除", color = NodeFlowThemeDefaults.colors.danger)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text("取消") }
        },
    )
}
