package com.nodeflow.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/** 底部导航页签：编辑器 / 已保存 / 更多 */
enum class BottomTab(val label: String) {
    EDITOR("编辑器"),
    SAVED("已保存"),
    MORE("更多"),
}

@Composable
fun BottomNavBar(
    selected: BottomTab,
    onSelect: (BottomTab) -> Unit,
) {
    NavigationBar {
        BottomTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { Icon(imageVector = iconFor(tab), contentDescription = tab.label) },
                label = { Text(tab.label) },
            )
        }
    }
}

// 仅使用 material-icons-core 内置图标，不引入 icons-extended
private fun iconFor(tab: BottomTab) = when (tab) {
    BottomTab.EDITOR -> Icons.Filled.Home
    BottomTab.SAVED -> Icons.AutoMirrored.Filled.List
    BottomTab.MORE -> Icons.Filled.MoreVert
}
