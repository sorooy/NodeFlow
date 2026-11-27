package com.nodeflow.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.nodeflow.app.state.EditorState
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults

/**
 * 节点编辑弹窗：修改文本 / 删除节点 / 取消。
 * 删除会级联删除该节点关联的连线（EditorState.deleteNode）。
 */
@Composable
fun NodeEditDialog(state: EditorState) {
    val targetId = state.nodeEditTargetId ?: return
    val node = state.nodes.firstOrNull { it.id == targetId } ?: return
    var text by remember(targetId, node.text) { mutableStateOf(node.text) }
    val colors = NodeFlowThemeDefaults.colors

    AlertDialog(
        onDismissRequest = { state.cancelNodeEdit() },
        title = { Text("编辑节点") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text("节点文本") },
            )
        },
        confirmButton = {
            TextButton(onClick = { state.confirmNodeEdit(text) }) { Text("确定") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { state.deleteNodeFromEdit() }) {
                    Text("删除", color = colors.danger)
                }
                TextButton(onClick = { state.cancelNodeEdit() }) { Text("取消") }
            }
        },
    )
}
