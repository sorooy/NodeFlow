package com.nodeflow.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nodeflow.app.R
import com.nodeflow.app.ui.S
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults
import com.nodeflow.app.ui.theme.ThemeMode

/**
 * 顶栏操作胶囊按钮（设计稿 NodeFlow.ai 规格）：白底圆角胶囊，图标在上、两字标签在下。
 * 每个按钮占等宽单元格（weight(1f)）并居中，实现整行均匀分布（RULES 对齐设计稿）；
 * active 态（连线模式）切换 primaryContainer 紫色胶囊 + onPrimaryContainer 高对比，
 * 禁用态（撤销/重做栈空、无待保存点）降为次级色。
 */
@Composable
private fun RowScope.OpPillButton(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    active: Boolean = false,
) {
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        active -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = Modifier.weight(1f),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (active) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        NodeFlowThemeDefaults.colors.opPillBg
                    },
                )
                .clickable(enabled = enabled) { onClick() }
                .padding(horizontal = 4.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/**
 * 顶栏「更多」溢出菜单（⋮）：承载低频操作——整理（自动排版）、载入模板、偏好设置与说明。
 */
@Composable
private fun MoreMenu(
    onArrange: () -> Unit,
    onTemplates: () -> Unit,
    onSettings: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menuOpen = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = S.more)
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(S.arrange) },
                onClick = { menuOpen = false; onArrange() },
            )
            DropdownMenuItem(
                text = { Text(S.template) },
                onClick = { menuOpen = false; onTemplates() },
            )
            DropdownMenuItem(
                text = { Text(S.settings) },
                onClick = { menuOpen = false; onSettings() },
            )
        }
    }
}

/**
 * 顶部主工具栏（两行结构，避免窄屏截断）：
 * 第一行：应用标识/文档标题 + 待保存点（保存入口）+ 更多菜单 + 右上角快捷开关（主题/语言，PRD §2）；
 * 第二行：操作按钮横排（撤销/重做/保存/添加/连接/适应/清除/导出），紧凑内边距下竖屏完整排布。
 */
@Composable
fun TopToolBar(
    title: String,
    isDirty: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    isConnectionMode: Boolean,
    themeMode: ThemeMode,
    resolvedDark: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onAddNode: () -> Unit,
    onToggleConnection: () -> Unit,
    onArrange: () -> Unit,
    onTemplates: () -> Unit,
    onSettings: () -> Unit,
    onFit: () -> Unit,
    onClear: () -> Unit,
    onNew: () -> Unit,
    onSave: () -> Unit,
    onExport: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleLanguage: () -> Unit,
    showActions: Boolean = true,
) {
    // targetSdk 36 强制 edge-to-edge：顶栏必须避让状态栏，否则点击会被系统栏拦截
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        // 阶段三换肤：顶栏底色走语义键（浅紫 #F3EDF7 / 深紫 #2B2635），不写死孤立色值
        color = NodeFlowThemeDefaults.colors.topBar,
        shadowElevation = 4.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isDirty) {
                    // “待保存点”：存在未落盘修改时显示，同时充当保存入口（PRD §2/§3）
                    IconButton(onClick = onSave) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(NodeFlowThemeDefaults.colors.dirtyIndicator, CircleShape),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                MoreMenu(
                    onArrange = onArrange,
                    onTemplates = onTemplates,
                    onSettings = onSettings,
                )
                TextButton(onClick = onToggleLanguage) { Text(S.langButton) }
                // 四档主题菜单：日/月图标随解析后深浅显示，下拉选择 系统/亮色/暗色/紫色
                Box {
                    var themeMenuOpen by remember { mutableStateOf(false) }
                    IconButton(onClick = { themeMenuOpen = true }) {
                        Icon(
                            painter = painterResource(
                                if (resolvedDark) R.drawable.ic_nf_sun else R.drawable.ic_nf_moon,
                            ),
                            contentDescription = S.settingsTheme,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    DropdownMenu(expanded = themeMenuOpen, onDismissRequest = { themeMenuOpen = false }) {
                        listOf(
                            ThemeMode.SYSTEM to S.themeSystem,
                            ThemeMode.LIGHT to S.themeLightMode,
                            ThemeMode.DARK to S.themeDarkMode,
                            ThemeMode.PURPLE to S.themePurple,
                        ).forEach { (mode, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    themeMenuOpen = false
                                    onSelectTheme(mode)
                                },
                                trailingIcon = if (mode == themeMode) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }

            // 操作按钮行（设计稿对齐）：9 个按钮各占等宽单元格均匀铺满整行，竖线分隔历史组与内容操作组；
            // 极端字体缩放下标签省略号兜底（单元格宽度固定，行永不溢出）。
            // 仅「编辑器」页显示（showActions）：其他页签隐藏，释放垂直空间给列表/待办内容。
            if (showActions) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OpPillButton(R.drawable.ic_nf_undo, S.undo, onUndo, enabled = canUndo)
                    OpPillButton(R.drawable.ic_nf_redo, S.redo, onRedo, enabled = canRedo)
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .width(1.dp)
                            .height(40.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                    OpPillButton(
                        iconRes = R.drawable.ic_nf_connect,
                        label = if (isConnectionMode) S.connecting else S.connect,
                        onClick = onToggleConnection,
                        active = isConnectionMode,
                    )
                    OpPillButton(R.drawable.ic_nf_add, S.add, onAddNode)
                    OpPillButton(R.drawable.ic_nf_fit, S.fit, onFit)
                    OpPillButton(R.drawable.ic_nf_delete, S.clear, onClear)
                    OpPillButton(R.drawable.ic_nf_new, S.new, onNew)
                    OpPillButton(R.drawable.ic_nf_save, S.save, onSave, enabled = isDirty)
                    OpPillButton(R.drawable.ic_nf_export, S.export, onExport)
                }
            }
        }
    }
}
