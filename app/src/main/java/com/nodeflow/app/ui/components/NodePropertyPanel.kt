package com.nodeflow.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nodeflow.app.model.NodeShape
import com.nodeflow.app.state.EditorState
import com.nodeflow.app.ui.S
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults
import com.nodeflow.app.ui.theme.NodePalette

/**
 * 底部上下文节点属性面板（选中节点时浮出，点空白自动收起，不遮挡底部导航栏）：
 * 三行样式色板（填充/边框/文字，含「默认」）+ 快捷操作栏（编辑文本/切换形状/删除节点）。
 * 颜色以 Token 名存于 FlowNode，深浅主题由 NodePalette 解析（架构 §3）。
 */
@Composable
fun NodePropertyPanel(
    state: EditorState,
    modifier: Modifier = Modifier,
) {
    val node = state.nodes.firstOrNull { it.id == state.selectedNodeId } ?: return
    val colors = NodeFlowThemeDefaults.colors

    Surface(
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            TokenRow(
                label = S.panelFill,
                tokens = NodePalette.fillTokens,
                selected = node.fillColorToken,
                colorOf = { NodePalette.fillColor(it, colors) },
                onSelect = { state.setNodeFillColor(node.id, it) },
            )
            TokenRow(
                label = S.panelBorder,
                tokens = NodePalette.borderTokens,
                selected = node.borderColorToken,
                colorOf = { NodePalette.borderColor(it, colors) },
                onSelect = { state.setNodeBorderColor(node.id, it) },
            )
            TokenRow(
                label = S.panelText,
                tokens = NodePalette.textTokens,
                selected = node.textColorToken,
                colorOf = { NodePalette.textColor(it, colors) },
                onSelect = { state.setNodeTextColor(node.id, it) },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
            ) {
                TextButton(onClick = { state.openNodeEditor() }) { Text(S.panelEditText) }
                TextButton(onClick = { state.cycleNodeShape(node.id) }) {
                    Text("${S.panelShape}: ${shapeLabel(node.shape)}")
                }
                TextButton(onClick = { state.deleteNode(node.id) }) {
                    Text(S.panelDelete, color = colors.danger)
                }
            }
        }
    }
}

@Composable
private fun TokenRow(
    label: String,
    tokens: List<String>,
    selected: String?,
    colorOf: (String) -> Color,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(width = 44.dp, height = 28.dp),
        )
        tokens.forEach { token ->
            val color = colorOf(token)
            val isSelected = selected == token
            Box(
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        shape = CircleShape,
                    )
                    .clickable { onSelect(token) },
            )
        }
    }
}

private fun shapeLabel(shape: NodeShape): String = when (shape) {
    NodeShape.ROUNDED_RECTANGLE -> S.shapeRounded()
    NodeShape.RECTANGLE -> S.shapeRect()
    NodeShape.DIAMOND -> S.shapeDiamond()
    NodeShape.PILL -> S.shapePill()
}
