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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.nodeflow.app.canvas.NodeAutoSize
import com.nodeflow.app.state.EditorState
import com.nodeflow.app.ui.S
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults

/**
 * 节点编辑弹窗：修改文本 / 删除节点 / 取消。
 * 删除会级联删除该节点关联的连线（EditorState.deleteNode，可撤销恢复）。
 */
@Composable
fun NodeEditDialog(state: EditorState) {
    val targetId = state.nodeEditTargetId ?: return
    val node = state.nodes.firstOrNull { it.id == targetId } ?: return
    var text by remember(targetId, node.text) { mutableStateOf(node.text) }
    val colors = NodeFlowThemeDefaults.colors
    val density = LocalDensity.current

    AlertDialog(
        onDismissRequest = { state.cancelNodeEdit() },
        title = { Text(S.editNodeTitle) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                // 多行输入（节点「左上对齐」时按 \n 与宽度自动换行排版）
                singleLine = false,
                minLines = 2,
                maxLines = 5,
                label = { Text(S.nodeTextLabel) },
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    // 文本自适应：按内容测量所需高度（宽度保持用户设定），与渲染同源
                    val fitted = NodeAutoSize.requiredHeightDp(
                        node = node,
                        text = text,
                        density = density.density,
                        fontScale = density.fontScale,
                    )
                    state.confirmNodeEdit(text, fitted)
                },
            ) { Text(S.ok) }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { state.deleteNodeFromEdit() }) {
                    Text(S.delete, color = colors.danger)
                }
                TextButton(onClick = { state.cancelNodeEdit() }) { Text(S.cancel) }
            }
        },
    )
}
