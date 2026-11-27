package com.nodeflow.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nodeflow.app.state.EditorState

/**
 * 连线标签弹窗：起点与终点已选定，输入可选标签（如 Yes / No）。
 * 取消或留空确认均不创建重复边；留空确认创建无标签连线。
 */
@Composable
fun EdgeLabelDialog(state: EditorState) {
    val request = state.edgeLabelRequest ?: return
    var label by remember(request) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { state.cancelEdgeLabel() },
        title = { Text("连线标签") },
        text = {
            Column {
                Text(
                    text = "已选定起点与终点，可输入标签（如 Yes / No），留空则不添加标签。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    singleLine = true,
                    label = { Text("标签（可留空）") },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { state.confirmEdgeLabel(label) }) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = { state.cancelEdgeLabel() }) { Text("取消") }
        },
    )
}
