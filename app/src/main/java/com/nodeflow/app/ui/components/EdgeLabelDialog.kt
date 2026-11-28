package com.nodeflow.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.nodeflow.app.ui.S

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
        title = { Text(S.edgeLabelTitle) },
        text = {
            Column {
                Text(
                    text = S.edgeLabelMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    singleLine = true,
                    label = { Text(S.edgeLabelHint) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { state.confirmEdgeLabel(label) }) { Text(S.ok) }
        },
        dismissButton = {
            TextButton(onClick = { state.cancelEdgeLabel() }) { Text(S.cancel) }
        },
    )
}

/**
 * 连线编辑弹窗（阶段四）：点按已有连线/标签打开，标签可再次编辑（留空移除），
 * 并提供「删除连线」入口（可撤销恢复）。选中高亮由 selectedEdgeId 驱动。
 */
@Composable
fun EdgeEditDialog(state: EditorState) {
    val edge = state.edgeEditRequest?.let { id -> state.edges.firstOrNull { it.id == id } } ?: return
    var label by remember(edge.id) { mutableStateOf(edge.label ?: "") }

    AlertDialog(
        onDismissRequest = { state.cancelEdgeEdit() },
        title = { Text(S.edgeEditTitle) },
        text = {
            Column {
                Text(
                    text = S.edgeLabelHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    singleLine = true,
                    label = { Text(S.edgeLabelTitle) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                state.updateEdgeLabel(edge.id, label)
                state.closeEdgeEdit()
            }) { Text(S.ok) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { state.deleteEdge(edge.id) }) {
                    Text(S.deleteEdge, color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = { state.cancelEdgeEdit() }) { Text(S.cancel) }
            }
        },
    )
}
