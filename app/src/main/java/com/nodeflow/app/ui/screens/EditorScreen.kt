package com.nodeflow.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.nodeflow.app.R
import com.nodeflow.app.canvas.FlowCanvas
import com.nodeflow.app.state.EditorState
import com.nodeflow.app.ui.AppCanvasBackground
import com.nodeflow.app.ui.CanvasBackgroundMode
import com.nodeflow.app.ui.S
import com.nodeflow.app.ui.components.EdgeEditDialog
import com.nodeflow.app.ui.components.EdgeLabelDialog
import com.nodeflow.app.ui.components.NodeEditDialog
import com.nodeflow.app.ui.components.NodePropertyPanel

/**
 * 编辑器页：流程画布 + 连线模式引导胶囊 + 底部节点属性面板 + 节点/连线编辑弹窗。
 */
@Composable
fun EditorScreen(state: EditorState) {
    Box(modifier = Modifier.fillMaxSize()) {
        FlowCanvas(
            state = state,
            modifier = Modifier.fillMaxSize(),
            showGrid = AppCanvasBackground.mode == CanvasBackgroundMode.DOTS,
        )

        // ---- 连线模式引导胶囊（仅连线模式浮出，不遮挡工具栏）----
        AnimatedVisibility(
            visible = state.connectionMode,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 2 }),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                shadowElevation = 2.dp,
                modifier = Modifier.padding(top = 12.dp),
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_nf_connect),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (state.pendingEdgeSourceId == null) S.connectHintStart else S.connectHintTarget,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { state.toggleConnectionMode() }) {
                        Text(
                            text = S.exit,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }

        // 选中节点时底部浮出属性面板（不遮挡底部导航栏，位于内容区底部）
        AnimatedVisibility(
            visible = state.selectedNodeId != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            NodePropertyPanel(state = state)
        }
    }
    NodeEditDialog(state)
    EdgeLabelDialog(state)
    EdgeEditDialog(state)
}
