package com.nodeflow.app

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.nodeflow.app.state.EditorController
import com.nodeflow.app.state.EditorState
import com.nodeflow.app.storage.DiagramRepository
import com.nodeflow.app.ui.components.BottomNavBar
import com.nodeflow.app.ui.components.BottomTab
import com.nodeflow.app.ui.components.SaveNameDialog
import com.nodeflow.app.ui.components.TopToolBar
import com.nodeflow.app.ui.components.UnsavedChangesDialog
import com.nodeflow.app.ui.screens.EditorScreen
import com.nodeflow.app.ui.screens.SavedListScreen
import com.nodeflow.app.ui.theme.NodeFlowTheme
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults
import kotlinx.coroutines.launch

/** 触发未保存确认后、确认完成前待执行的动作（PRD §3） */
private enum class PendingUnsavedAction { CLEAR, EXIT }

/**
 * NodeFlow 入口：主题挂载、底部导航与页面切换、保存与未保存确认编排。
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
    val context = LocalContext.current
    val view = LocalView.current
    val repository = remember { DiagramRepository(context.filesDir) }
    val canvasColors = NodeFlowThemeDefaults.colors
    val controller = remember(canvasColors) {
        EditorController(editorState, repository, canvasColors)
    }
    val scope = rememberCoroutineScope()

    // 状态栏图标深浅色随主题同步：浅色主题用深色图标，深色主题用浅色图标（保证对比度）
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view)
                .isAppearanceLightStatusBars = !isDarkTheme
        }
    }

    var showSaveNameDialog by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<PendingUnsavedAction?>(null) }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun runPendingAction(action: PendingUnsavedAction?) {
        when (action) {
            PendingUnsavedAction.CLEAR -> controller.clearCanvas()
            PendingUnsavedAction.EXIT -> (context as? Activity)?.finish()
            null -> Unit
        }
    }

    // 存在待保存点时拦截返回键，弹未保存确认（PRD §3 退出场景）
    BackHandler(enabled = editorState.isDirty) {
        pendingAction = PendingUnsavedAction.EXIT
    }

    Scaffold(
        topBar = {
            TopToolBar(
                title = "NodeFlow",
                isDirty = editorState.isDirty,
                canUndo = editorState.canUndo,
                canRedo = editorState.canRedo,
                isConnectionMode = editorState.connectionMode,
                isDarkTheme = isDarkTheme,
                onUndo = { editorState.undo() },
                onRedo = { editorState.redo() },
                onAddNode = { editorState.addNodeAtViewportCenter() },
                onToggleConnection = { editorState.toggleConnectionMode() },
                onFit = { editorState.fitToContent() },
                onClear = {
                    if (editorState.isDirty) {
                        pendingAction = PendingUnsavedAction.CLEAR
                    } else {
                        controller.clearCanvas()
                    }
                },
                onSave = {
                    if (editorState.isDirty) {
                        if (controller.isFirstSave) {
                            showSaveNameDialog = true
                        } else {
                            scope.launch {
                                val ok = controller.saveExisting()
                                toast(if (ok) "已保存" else "保存失败，请重试")
                            }
                        }
                    }
                },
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
                BottomTab.SAVED -> SavedListScreen(
                    controller = controller,
                    onOpenDiagram = { onTabSelected(BottomTab.EDITOR) },
                )
            }
        }
    }

    // 新草稿首次保存：引导输入文件名
    if (showSaveNameDialog) {
        SaveNameDialog(
            defaultName = "流程图 ${repository.list().size + 1}",
            onConfirm = { name ->
                showSaveNameDialog = false
                scope.launch {
                    val ok = controller.saveAs(name)
                    if (ok) {
                        toast("已保存「$name」")
                        runPendingAction(pendingAction)
                        pendingAction = null
                    } else {
                        toast("保存失败，请重试")
                    }
                }
            },
            onCancel = {
                // 取消命名保存视为放弃本次保存动作，避免残留 pendingAction
                // 在后续保存成功时被意外执行（如误触发清除/退出）
                showSaveNameDialog = false
                pendingAction = null
            },
        )
    }

    // 未保存离开确认：保存 / 放弃更改 / 取消
    pendingAction?.let { action ->
        UnsavedChangesDialog(
            onSave = {
                pendingAction = null
                if (controller.isFirstSave) {
                    // 先命名保存，成功后继续原动作
                    pendingAction = action
                    showSaveNameDialog = true
                } else {
                    scope.launch {
                        val ok = controller.saveExisting()
                        if (ok) {
                            toast("已保存")
                            runPendingAction(action)
                        } else {
                            toast("保存失败，请重试")
                        }
                    }
                }
            },
            onDiscard = {
                pendingAction = null
                runPendingAction(action)
            },
            onCancel = {
                pendingAction = null
            },
        )
    }
}
