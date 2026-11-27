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
 * 新草稿首次保存命名弹窗（PRD §3）：确定前可取消；空名称禁用确定。
 * 注意：输入法弹出会顶起对话框，确认按钮位置随布局变化。
 */
@Composable
fun SaveNameDialog(
    defaultName: String,
    onConfirm: (String) -> Unit,
    onCancel: () -> Unit,
) {
    var name by remember { mutableStateOf(defaultName) }

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(S.saveTitle) },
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
