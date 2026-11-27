package com.nodeflow.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nodeflow.app.canvas.FlowCanvas
import com.nodeflow.app.state.EditorState
import com.nodeflow.app.ui.components.EdgeLabelDialog
import com.nodeflow.app.ui.components.NodeEditDialog

/**
 * 编辑器页：流程画布 + 节点/连线编辑弹窗。
 */
@Composable
fun EditorScreen(state: EditorState) {
    Box(modifier = Modifier.fillMaxSize()) {
        FlowCanvas(state = state, modifier = Modifier.fillMaxSize())
    }
    NodeEditDialog(state)
    EdgeLabelDialog(state)
}
