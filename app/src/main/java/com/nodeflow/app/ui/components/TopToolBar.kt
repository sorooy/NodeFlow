package com.nodeflow.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.unit.dp
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults

/**
 * 顶部主工具栏：应用标识 + 待保存点（可点击保存）+ 添加/连接/适应/清除 + 主题切换。
 * 撤销/重做/整理/模板/导出 等按钮在后续任务中逐步接入。
 */
@Composable
fun TopToolBar(
    title: String,
    isDirty: Boolean,
    isConnectionMode: Boolean,
    isDarkTheme: Boolean,
    onAddNode: () -> Unit,
    onToggleConnection: () -> Unit,
    onFit: () -> Unit,
    onClear: () -> Unit,
    onSave: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    // targetSdk 36 强制 edge-to-edge：顶栏必须避让状态栏，否则点击会被系统栏拦截
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        shadowElevation = 4.dp,
    ) {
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
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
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
            TextButton(onClick = onAddNode) {
                Text("添加")
            }
            TextButton(
                onClick = onToggleConnection,
                colors = if (isConnectionMode) {
                    ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                } else {
                    ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                },
            ) {
                Text(if (isConnectionMode) "连接中" else "连接")
            }
            TextButton(onClick = onFit) {
                Text("适应")
            }
            TextButton(onClick = onClear) {
                Text("清除")
            }
            TextButton(onClick = onToggleTheme) {
                Text(if (isDarkTheme) "浅色" else "深色")
            }
        }
    }
}
