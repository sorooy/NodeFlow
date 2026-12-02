package com.nodeflow.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nodeflow.app.R
import com.nodeflow.app.model.NodeShape
import com.nodeflow.app.model.TextAlignment
import com.nodeflow.app.state.EditorState
import com.nodeflow.app.ui.S
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults
import com.nodeflow.app.ui.theme.NodePalette

/**
 * 底部上下文节点属性面板（选中节点时浮出，点空白自动收起，不遮挡底部导航栏）。
 * 分区分组、留白舒展（RULES 界面调优）：
 * - 三行样式色板（填充/边框/文字），行间距 14dp，色块 32dp、横向可滑动兜底；
 * - 选中色块带双层高亮环（外圈 primary + 内圈描边）；
 * - 细分隔线之下为快捷操作行：左侧「编辑文本 / 形状」胶囊次级按钮，右侧独立「删除」。
 * 颜色以 Token 名存于 FlowNode，深浅主题由 NodePalette 解析（架构 §3）。
 */
@Composable
fun NodePropertyPanel(
    state: EditorState,
    modifier: Modifier = Modifier,
) {
    val node = state.nodes.firstOrNull { it.id == state.selectedNodeId } ?: return
    val colors = NodeFlowThemeDefaults.colors
    // 面板可收起：手机竖屏下选中节点时不再长期占用半屏（点击标题行切换，旋转后保持）
    var expanded by rememberSaveable { mutableStateOf(true) }

    Surface(
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        // 阶段三换肤：面板底色走语义键（浅紫 #F3EDF7 / 深紫 #2B2635）
        color = colors.panelBg,
        shadowElevation = 8.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = if (expanded) 16.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (expanded) 14.dp else 0.dp),
        ) {
            PanelHeader(
                nodeText = node.text,
                expanded = expanded,
                onToggle = { expanded = !expanded },
            )
            if (expanded) {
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

                // 尺寸步进行（V2）：宽/高 ±20dp，范围钳制在 EditorState
                SizeRow(
                    width = node.width,
                    height = node.height,
                    onWidth = { state.setNodeSize(node.id, it, node.height) },
                    onHeight = { state.setNodeSize(node.id, node.width, it) },
                )

                // 文本对齐（阶段四）：居中 / 左上 双选项直接选择（选中态 primaryContainer，入历史栈）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = S.panelAlign,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(48.dp),
                    )
                    AlignChip(
                        label = S.alignTopLeft,
                        selected = node.textAlignment == TextAlignment.TOP_LEFT,
                        onClick = { state.setTextAlignment(node.id, TextAlignment.TOP_LEFT) },
                    )
                    Spacer(Modifier.width(8.dp))
                    AlignChip(
                        label = S.alignCenter,
                        selected = node.textAlignment == TextAlignment.CENTER,
                        onClick = { state.setTextAlignment(node.id, TextAlignment.CENTER) },
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    thickness = 1.dp,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { state.openNodeEditor() },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_nf_edit_text),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(S.panelEditText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.size(10.dp))
                    OutlinedButton(
                        onClick = { state.cycleNodeShape(node.id) },
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        // 形状预览图标随当前形状循环切换（圆角/矩形/菱形/胶囊）
                        Icon(
                            painter = painterResource(shapeIconRes(node.shape)),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${S.panelShape}: ${shapeLabel(node.shape)}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                    TextButton(onClick = { state.deleteNode(node.id) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_nf_delete),
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(S.panelDelete, color = colors.danger)
                    }
                }
            }
        }
    }
}


/** 面板标题行：显示节点文字摘要与收起/展开箭头，整行可点（收起后仍保留快捷入口提示） */
@Composable
private fun PanelHeader(
    nodeText: String,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onToggle() }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = S.panelTitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = nodeText.ifBlank { S.panelUntitled },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = if (expanded) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
            contentDescription = if (expanded) S.panelCollapse else S.panelExpand,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}


/** 尺寸步进行（V2）：宽/高 ±20dp 步进，范围钳制在 EditorState */
@Composable
private fun SizeRow(
    width: Float,
    height: Float,
    onWidth: (Float) -> Unit,
    onHeight: (Float) -> Unit,
) {
    val step = EditorState.SIZE_STEP_DP
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = S.panelSize,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(48.dp),
        )
        Text(
            text = "W ${width.toInt()}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.width(4.dp))
        StepperDot("−") { onWidth(width - step) }
        StepperDot("+") { onWidth(width + step) }
        Spacer(Modifier.width(12.dp))
        Text(
            text = "H ${height.toInt()}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.width(4.dp))
        StepperDot("−") { onHeight(height - step) }
        StepperDot("+") { onHeight(height + step) }
    }
}

/** 步进小圆钮（− / +） */
@Composable
private fun StepperDot(
    symbol: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .padding(horizontal = 3.dp)
            .size(28.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** 单行样式色板：左侧固定宽标签 + 右侧色块横排（可滑动兜底） */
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
            modifier = Modifier.width(48.dp),
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tokens.forEach { token ->
                val color = colorOf(token)
                val isSelected = selected == token
                // 选中态：外圈 primary 高亮环（36dp）+ 内部色块（28dp），热区一致
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .then(
                            if (isSelected) {
                                Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                shape = CircleShape,
                            )
                            .clickable { onSelect(token) },
                    )
                }
            }
        }
    }
}

/** 形状 → 预览图标资源（面板形状按钮随 cycleNodeShape 动态切换） */private fun shapeIconRes(shape: NodeShape) = when (shape) {
    NodeShape.ROUNDED_RECTANGLE -> R.drawable.ic_nf_shape_rounded
    NodeShape.RECTANGLE -> R.drawable.ic_nf_shape_rect
    NodeShape.DIAMOND -> R.drawable.ic_nf_shape_diamond
    NodeShape.PILL -> R.drawable.ic_nf_shape_pill
}

private fun shapeLabel(shape: NodeShape): String = when (shape) {
    NodeShape.ROUNDED_RECTANGLE -> S.shapeRounded()
    NodeShape.RECTANGLE -> S.shapeRect()
    NodeShape.DIAMOND -> S.shapeDiamond()
    NodeShape.PILL -> S.shapePill()
}

/** 对齐选项胶囊（左上 / 居中 并排直接选择；选中态 primary 实底，主题 Token 全适配） */
@Composable
private fun AlignChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(
                if (selected) {
                    // 选中用主色实底（紫色主题下 primaryContainer 与 surfaceVariant 过近，难以分辨）
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
        )
    }
}
