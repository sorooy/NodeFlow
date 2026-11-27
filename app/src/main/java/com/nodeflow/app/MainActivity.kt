package com.nodeflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.nodeflow.app.state.EditorState
import com.nodeflow.app.ui.components.BottomNavBar
import com.nodeflow.app.ui.components.BottomTab
import com.nodeflow.app.ui.components.TopToolBar
import com.nodeflow.app.ui.screens.EditorScreen
import com.nodeflow.app.ui.screens.MoreScreen
import com.nodeflow.app.ui.screens.SavedListScreen
import com.nodeflow.app.ui.theme.NodeFlowTheme

/**
 * NodeFlow 入口：主题挂载、底部导航与页面切换。
 * 编辑器状态（isDirty / activeFileId 等）在后续任务中接入 state/ 模块。
 */
class MainActivity : ComponentActivity() {

    private val editorState = EditorState()
    private var isDarkTheme by mutableStateOf(false)
    private var selectedTab by mutableStateOf(BottomTab.EDITOR)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NodeFlowTheme(darkTheme = isDarkTheme) {
                NodeFlowApp(
                    editorState = editorState,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = { isDarkTheme = !isDarkTheme },
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                )
            }
        }
    }
}

@Composable
private fun NodeFlowApp(
    editorState: EditorState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    selectedTab: BottomTab,
    onTabSelected: (BottomTab) -> Unit,
) {
    Scaffold(
        topBar = {
            TopToolBar(
                title = "NodeFlow",
                isDirty = editorState.isDirty,
                isConnectionMode = editorState.connectionMode,
                isDarkTheme = isDarkTheme,
                onAddNode = { editorState.addNodeAtViewportCenter() },
                onToggleConnection = { editorState.toggleConnectionMode() },
                onFit = { editorState.fitToContent() },
                onToggleTheme = onToggleTheme,
            )
        },
        bottomBar = {
            BottomNavBar(selected = selectedTab, onSelect = onTabSelected)
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (selectedTab) {
                BottomTab.EDITOR -> EditorScreen(state = editorState)
                BottomTab.SAVED -> SavedListScreen()
                BottomTab.MORE -> MoreScreen()
            }
        }
    }
}
