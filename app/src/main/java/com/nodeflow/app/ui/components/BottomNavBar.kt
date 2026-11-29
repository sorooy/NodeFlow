package com.nodeflow.app.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import com.nodeflow.app.R
import com.nodeflow.app.ui.S
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults

/** 底部导航页签：编辑器 / 已保存 / 任务待办（阶段四扩展），文案随语言切换 */
enum class BottomTab {
    EDITOR,
    SAVED,
    TODO,
}

/**
 * 底部导航（阶段四三页签）：紫色底 + 选中胶囊指示器，
 * 图标使用项目矢量资源 ic_nf_editor / ic_nf_saved / ic_nf_todo（单色，随主题 tint 着色）。
 */
@Composable
fun BottomNavBar(
    selected: BottomTab,
    onSelect: (BottomTab) -> Unit,
) {
    val colors = NodeFlowThemeDefaults.colors
    NavigationBar(containerColor = colors.navBarBg) {
        BottomTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = {
                    Icon(
                        painter = painterResource(iconResFor(tab)),
                        contentDescription = labelFor(tab),
                    )
                },
                label = { Text(labelFor(tab)) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = colors.navIndicator,
                ),
            )
        }
    }
}

// 矢量资源图标：编辑器=房子，已保存=文件夹+文档，任务待办=勾选清单
private fun iconResFor(tab: BottomTab) = when (tab) {
    BottomTab.EDITOR -> R.drawable.ic_nf_home
    BottomTab.SAVED -> R.drawable.ic_nf_saved
    BottomTab.TODO -> R.drawable.ic_nf_todo
}

private fun labelFor(tab: BottomTab): String = when (tab) {
    BottomTab.EDITOR -> S.tabEditor
    BottomTab.SAVED -> S.tabSaved
    BottomTab.TODO -> S.tabTodo
}
