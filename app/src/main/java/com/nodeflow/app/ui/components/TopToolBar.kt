package com.nodeflow.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.nodeflow.app.R
import com.nodeflow.app.ui.S
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults

/** 顶栏紧凑文字按钮：压缩内边距与热区，保证全部按钮在竖屏宽度内完整排布 */
@Composable
private fun RowScope.ToolbarButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    contentColor: Color = MaterialTheme.colorScheme.primary,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 10.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
    isDarkTheme: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onAddNode: () -> Unit,
    onToggleConnection: () -> Unit,
    onArrange: () -> Unit,
    onTemplates: () -> Unit,
    onSettings: () -> Unit,
    onFit: () -> Unit,
    onClear: () -> Unit,
    onSave: () -> Unit,
    onExport: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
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
                // 主题切换：日/月图标随当前主题互换（浅色显示月→切深色，深色显示日→切浅色），
                // 图标为单色矢量资源，tint 走 primary 保证深浅主题对比度
                IconButton(onClick = onToggleTheme) {
                    Icon(
                        painter = painterResource(
                            if (isDarkTheme) R.drawable.ic_nf_sun else R.drawable.ic_nf_moon,
                        ),
                        contentDescription = if (isDarkTheme) S.themeLight else S.themeDark,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            // 操作按钮行：紧凑内边距下 8 个按钮竖屏完整排布；horizontalScroll 仅作窄屏兜底
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToolbarButton(S.undo, onUndo, enabled = canUndo)
                ToolbarButton(S.redo, onRedo, enabled = canRedo)
                // 显式保存入口：与待保存点共用保存流程（isDirty 时可点），形成点亮⇄熄灭闭环
                ToolbarButton(S.save, onSave, enabled = isDirty)
                ToolbarButton(S.add, onAddNode)
                ToolbarButton(
                    text = if (isConnectionMode) S.connecting else S.connect,
                    onClick = onToggleConnection,
                    contentColor = if (isConnectionMode) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                ToolbarButton(S.fit, onFit)
                ToolbarButton(S.clear, onClear)
                ToolbarButton(S.export, onExport)
            }
        }
    }
}
