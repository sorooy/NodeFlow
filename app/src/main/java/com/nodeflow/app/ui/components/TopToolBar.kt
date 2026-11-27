package com.nodeflow.app.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nodeflow.app.ui.S
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults

/**
 * 顶部主工具栏（两行结构，避免窄屏截断）：
 * 第一行：应用标识/文档标题 + 待保存点（保存入口）+ 右上角快捷开关（主题/语言，PRD §2）；
 * 第二行：操作按钮横排可滚动（撤销/重做/保存/添加/连接/整理/模板/适应/清除/导出）。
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
                TextButton(onClick = onToggleLanguage) { Text(S.langButton) }
                TextButton(onClick = onToggleTheme) {
                    Text(if (isDarkTheme) S.themeLight else S.themeDark)
                }
            }

            // 操作按钮行：横向滚动防溢出
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onUndo, enabled = canUndo) { Text(S.undo) }
                TextButton(onClick = onRedo, enabled = canRedo) { Text(S.redo) }
                // 显式保存入口：与待保存点共用保存流程（isDirty 时可点），形成点亮⇄熄灭闭环
                TextButton(
                    onClick = onSave,
                    enabled = isDirty,
                ) {
                    Text(S.save)
                }
                TextButton(onClick = onAddNode) {
                    Text(S.add)
                }
                TextButton(
                    onClick = onToggleConnection,
                    colors = if (isConnectionMode) {
                        ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    } else {
                        ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                ) {
                    Text(if (isConnectionMode) S.connecting else S.connect)
                }
                TextButton(onClick = onArrange) {
                    Text(S.arrange)
                }
                TextButton(onClick = onTemplates) {
                    Text(S.template)
                }
                TextButton(onClick = onFit) {
                    Text(S.fit)
                }
                TextButton(onClick = onClear) {
                    Text(S.clear)
                }
                TextButton(onClick = onExport) {
                    Text(S.export)
                }
            }
        }
    }
}
