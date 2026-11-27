package com.nodeflow.app.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.nodeflow.app.ui.S

/**
 * 重命名弹窗（PRD §4）：预填原名，支持取消且不改动原名称；空名称禁用确定。
 * 重名检查与失败提示由调用方处理。
 */
@Composable
fun RenameDialog(
    initialName: String,
    onConfirm: (String) -> Unit,
    onCancel: () -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(S.renameTitle) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(S.filename) },
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim()) },
                enabled = name.isNotBlank(),
            ) { Text(S.ok) }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(S.cancel) }
        },
    )
}
