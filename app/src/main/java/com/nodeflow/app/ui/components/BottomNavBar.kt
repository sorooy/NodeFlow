package com.nodeflow.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.nodeflow.app.ui.S

/** 底部导航页签：编辑器 / 已保存（PRD §2 精简后仅两项），文案随语言切换 */
enum class BottomTab {
    EDITOR,
    SAVED,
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
                icon = { Icon(imageVector = iconFor(tab), contentDescription = labelFor(tab)) },
                label = { Text(labelFor(tab)) },
            )
        }
    }
}

// 仅使用 material-icons-core 内置图标，不引入 icons-extended
private fun iconFor(tab: BottomTab) = when (tab) {
    BottomTab.EDITOR -> Icons.Filled.Home
    BottomTab.SAVED -> Icons.AutoMirrored.Filled.List
}

private fun labelFor(tab: BottomTab): String = when (tab) {
    BottomTab.EDITOR -> S.tabEditor
    BottomTab.SAVED -> S.tabSaved
}
