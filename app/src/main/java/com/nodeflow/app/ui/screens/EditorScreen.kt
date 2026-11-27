package com.nodeflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults

/**
 * 编辑器页骨架：占位容器。
 * 点阵画布、视口控制与节点交互在「点阵画布与视口控制」任务中由 canvas/ 模块实现。
 */
@Composable
fun EditorScreen() {
    val colors = NodeFlowThemeDefaults.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "画布区域（骨架占位）",
            color = colors.nodeText.copy(alpha = 0.5f),
        )
    }
}
