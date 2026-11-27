package com.nodeflow.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nodeflow.app.canvas.DotGridCanvas
import com.nodeflow.app.state.EditorState

/**
 * 编辑器页：点阵画布与视口控制。
 * 节点渲染与交互在「可拖拽节点与连线」任务中接入。
 */
@Composable
fun EditorScreen(state: EditorState) {
    Box(modifier = Modifier.fillMaxSize()) {
        DotGridCanvas(state = state, modifier = Modifier.fillMaxSize())
    }
}
