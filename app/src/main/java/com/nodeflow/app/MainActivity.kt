package com.nodeflow.app

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import com.nodeflow.app.canvas.DiagramExportRenderer
import com.nodeflow.app.canvas.SvgExporter
import com.nodeflow.app.model.Diagram
import com.nodeflow.app.model.DiagramTemplates
import com.nodeflow.app.state.EditorController
import com.nodeflow.app.state.EditorState
import com.nodeflow.app.storage.DiagramJson
import com.nodeflow.app.storage.DiagramRepository
import com.nodeflow.app.storage.PngExportWriter
import com.nodeflow.app.storage.TextExportWriter
import com.nodeflow.app.ui.AppLang
import com.nodeflow.app.ui.S
import com.nodeflow.app.ui.components.BottomNavBar
import com.nodeflow.app.ui.components.BottomTab
import com.nodeflow.app.ui.components.ExportDialog
import com.nodeflow.app.ui.components.SaveNameDialog
import com.nodeflow.app.ui.components.SettingsDialog
import com.nodeflow.app.ui.components.TemplateDialog
import com.nodeflow.app.ui.components.TopToolBar
import com.nodeflow.app.ui.components.UnsavedChangesDialog
import com.nodeflow.app.ui.screens.EditorScreen
import com.nodeflow.app.ui.screens.SavedListScreen
import com.nodeflow.app.ui.theme.NodeFlowTheme
import com.nodeflow.app.ui.theme.NodeFlowThemeDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 触发未保存确认后、确认完成前待执行的动作（PRD §3） */
private enum class PendingUnsavedAction { CLEAR, TEMPLATES, IMPORT_JSON, EXIT }

/**
 * NodeFlow 入口：主题挂载、底部导航与页面切换、保存与未保存确认编排、
 * 撤销/重做、整理、模板、导出/导入（V2）。
 */
class MainActivity : ComponentActivity() {

    private val editorState = EditorState()
    private var isDarkTheme by mutableStateOf(false)
    private var selectedTab by mutableStateOf(BottomTab.EDITOR)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLang.init(this)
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

    var showSaveNameDialog by remember { mutableStateOf(false) }
    var showTemplateDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<PendingUnsavedAction?>(null) }

    // ---- SAF 选择器（须先于编排函数声明）----

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use {
                        it.readBytes().toString(Charsets.UTF_8)
                    }
                }
                val diagram = text?.let { DiagramJson.parseDiagram(it) }
                if (diagram == null) {
                    toast(context, S.importFailed)
                } else {
                    editorState.restoreUnbound(diagram)
                    toast(context, S.importedJson)
                    onTabSelected(BottomTab.EDITOR)
                }
            }
        }
    }

    val exportPngLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    DiagramExportRenderer.render(
                        diagram = Diagram(
                            id = editorState.activeFileId ?: "current",
                            name = editorState.activeFileName ?: "",
                            nodes = editorState.nodes,
                            edges = editorState.edges,
                            viewport = editorState.viewport,
                        ),
                        colors = canvasColors,
                        background = canvasColors.canvasBackground,
                        maxLongestPx = 2048,
                        marginWorldDp = 48f,
                    )
                }
                when {
                    bitmap == null -> toast(context, S.exportEmpty)
                    else -> PngExportWriter.write(context, uri, bitmap)
                        .onSuccess { toast(context, S.exportedPng) }
                        .onFailure { toast(context, S.exportWriteFailed(it.message ?: "")) }
                }
            }
        }
    }

    val exportSvgLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/svg+xml"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val svg = withContext(Dispatchers.IO) {
                    SvgExporter.export(
                        diagram = Diagram(
                            id = editorState.activeFileId ?: "current",
                            name = editorState.activeFileName ?: "",
                            nodes = editorState.nodes,
                            edges = editorState.edges,
                            viewport = editorState.viewport,
                        ),
                        colors = canvasColors,
                        background = canvasColors.canvasBackground,
                        maxLongestPx = 2048,
                        marginWorldDp = 48f,
                    )
                }
                if (svg == null) {
                    toast(context, S.exportEmpty)
                } else {
                    TextExportWriter.write(context, uri, svg)
                        .onSuccess { toast(context, S.exportedSvg) }
                        .onFailure { toast(context, S.exportWriteFailed(it.message ?: "")) }
                }
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = withContext(Dispatchers.IO) {
                    DiagramJson.diagramToJson(
                        Diagram(
                            id = editorState.activeFileId ?: "current",
                            name = editorState.activeFileName ?: "",
                            nodes = editorState.nodes,
                            edges = editorState.edges,
                            viewport = editorState.viewport,
                        ),
                    ).toString()
                }
                TextExportWriter.write(context, uri, json)
                    .onSuccess { toast(context, S.exportedJson) }
                    .onFailure { toast(context, S.exportWriteFailed(it.message ?: "")) }
            }
        }
    }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun runPendingAction(action: PendingUnsavedAction?) {
        when (action) {
            PendingUnsavedAction.CLEAR -> controller.clearCanvas()
            PendingUnsavedAction.TEMPLATES -> showTemplateDialog = true
            PendingUnsavedAction.IMPORT_JSON -> importJsonLauncher.launch(
                arrayOf("application/json", "text/plain", "text/*"),
            )
            PendingUnsavedAction.EXIT -> (context as? Activity)?.finish()
            null -> Unit
        }
    }

    // 状态栏图标深浅色随主题同步：浅色主题用深色图标，深色主题用浅色图标（保证对比度）
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view)
                .isAppearanceLightStatusBars = !isDarkTheme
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
                onArrange = { editorState.applyAutoLayout() },
                onTemplates = {
                    if (editorState.isDirty) {
                        pendingAction = PendingUnsavedAction.TEMPLATES
                    } else {
                        showTemplateDialog = true
                    }
                },
                onSettings = { showSettingsDialog = true },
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
                                toast(if (ok) S.savedPlain else S.saveFailed)
                            }
                        }
                    }
                },
                onExport = { showExportDialog = true },
                onToggleTheme = onToggleTheme,
                onToggleLanguage = { AppLang.toggle(context) },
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
                        toast(S.savedAs(name))
                        runPendingAction(pendingAction)
                        pendingAction = null
                    } else {
                        toast(S.saveFailed)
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

    // 模板选择
    if (showTemplateDialog) {
        TemplateDialog(
            onSelect = { kind ->
                showTemplateDialog = false
                val templates = DiagramTemplates.all().first { it.kind == kind }
                editorState.loadTemplate(templates.nodes, templates.edges)
            },
            onCancel = { showTemplateDialog = false },
        )
    }

    // 偏好设置与使用说明（原「更多」页职责承接）
    if (showSettingsDialog) {
        SettingsDialog(
            currentLang = AppLang.current,
            onSelectLanguage = { lang ->
                AppLang.set(context, lang)
                toast(S.langSwitched(lang))
            },
            onCancel = { showSettingsDialog = false },
        )
    }

    // 导出 / 导入格式选择
    if (showExportDialog) {
        ExportDialog(
            onExportPng = {
                showExportDialog = false
                exportPngLauncher.launch("${editorState.activeFileName ?: "flowchart"}.png")
            },
            onExportSvg = {
                showExportDialog = false
                exportSvgLauncher.launch("${editorState.activeFileName ?: "flowchart"}.svg")
            },
            onExportJson = {
                showExportDialog = false
                exportJsonLauncher.launch("${editorState.activeFileName ?: "flowchart"}.json")
            },
            onImportJson = {
                showExportDialog = false
                if (editorState.isDirty) {
                    pendingAction = PendingUnsavedAction.IMPORT_JSON
                } else {
                    importJsonLauncher.launch(arrayOf("application/json", "text/plain", "text/*"))
                }
            },
            onCancel = { showExportDialog = false },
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
                            toast(S.savedPlain)
                            runPendingAction(action)
                        } else {
                            toast(S.saveFailed)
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

private fun toast(context: android.content.Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
