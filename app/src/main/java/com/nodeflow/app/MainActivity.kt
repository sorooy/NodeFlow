package com.nodeflow.app

import android.app.Activity
import android.content.res.Configuration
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.nodeflow.app.model.DiagramTemplates
import com.nodeflow.app.model.SavedFileItem
import com.nodeflow.app.state.BackupController
import com.nodeflow.app.state.BackupImportResult
import com.nodeflow.app.state.EditorController
import com.nodeflow.app.state.EditorState
import com.nodeflow.app.state.ExportResult
import com.nodeflow.app.storage.BackupRepository
import com.nodeflow.app.storage.DiagramRepository
import com.nodeflow.app.ui.AppLang
import com.nodeflow.app.ui.AppCanvasBackground
import com.nodeflow.app.ui.AppTheme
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
import com.nodeflow.app.ui.theme.ThemeMode
import com.nodeflow.app.ui.theme.resolveDark
import kotlinx.coroutines.launch

/** 触发未保存确认后、确认完成前待执行的动作（PRD §3） */
private enum class PendingUnsavedAction { CLEAR, NEW_DRAFT, TEMPLATES, IMPORT_JSON, OPEN_FILE, EXIT }

/**
 * NodeFlow 入口：主题挂载、底部导航与页面切换、保存与未保存确认编排。
 * 导出/导入的渲染与写入统一由 [EditorController] 编排，本界面只发起 SAF 与展示结果。
 */
class MainActivity : ComponentActivity() {

    private val editorState = EditorState()
    private var selectedTab by mutableStateOf(BottomTab.EDITOR)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLang.init(this)
        AppTheme.init(this)
        AppCanvasBackground.init(this)
        setContent {
            // 系统深浅经 LocalConfiguration 观察：SYSTEM 模式下切换系统主题即时重组；
            // uiMode 已加入 configChanges，Activity 不重建、画布不丢失
            val configuration = LocalConfiguration.current
            val systemDark = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            NodeFlowTheme(themeMode = AppTheme.mode, systemDark = systemDark) {
                NodeFlowApp(
                    editorState = editorState,
                    themeMode = AppTheme.mode,
                    resolvedDark = AppTheme.mode.resolveDark(systemDark),
                    onSelectTheme = { AppTheme.set(applicationContext, it) },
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
    themeMode: ThemeMode,
    resolvedDark: Boolean,
    onSelectTheme: (ThemeMode) -> Unit,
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
    val backupController = remember(canvasColors) {
        BackupController(repository, canvasColors)
    }
    val scope = rememberCoroutineScope()

    var showSaveNameDialog by remember { mutableStateOf(false) }
    var showTemplateDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    // 数据版本号：导入备份后自增，驱动「已保存」列表刷新
    var dataVersion by remember { mutableStateOf(0) }
    var pendingAction by remember { mutableStateOf<PendingUnsavedAction?>(null) }
    var pendingOpenItem by remember { mutableStateOf<SavedFileItem?>(null) }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    // ---- SAF 选择器：结果统一交由 controller 编排（渲染/写入/导入），UI 仅展示结果 ----

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                if (controller.importJson(context, uri)) {
                    toast(S.importedJson)
                    onTabSelected(BottomTab.EDITOR)
                } else {
                    toast(S.importFailed)
                }
            }
        }
    }

    val exportPngLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                when (val result = controller.exportPng(context, uri)) {
                    ExportResult.Success -> toast(S.exportedPng)
                    ExportResult.Empty -> toast(S.exportEmpty)
                    is ExportResult.Failure ->
                        toast(S.exportWriteFailed(result.reason))
                }
            }
        }
    }

    val exportSvgLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/svg+xml"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                when (val result = controller.exportSvg(context, uri)) {
                    ExportResult.Success -> toast(S.exportedSvg)
                    ExportResult.Empty -> toast(S.exportEmpty)
                    is ExportResult.Failure ->
                        toast(S.exportWriteFailed(result.reason))
                }
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                when (val result = controller.exportJson(context, uri)) {
                    ExportResult.Success -> toast(S.exportedJson)
                    ExportResult.Empty -> toast(S.exportEmpty)
                    is ExportResult.Failure ->
                        toast(S.exportWriteFailed(result.reason))
                }
            }
        }
    }

    // ---- 跨设备备份：导出为单个 JSON / 导入安全合并（全部已保存图表） ----
    val backupExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                backupController.export(context, uri).fold(
                    onSuccess = { count ->
                        toast(if (count > 0) S.backupExported(count) else S.backupExportEmpty)
                    },
                    onFailure = { toast(S.exportWriteFailed(it.message ?: "write failed")) },
                )
            }
        }
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) {
            toast(S.backupImportCancelled)
        } else {
            scope.launch {
                when (
                    val result = backupController.import(
                        context = context,
                        uri = uri,
                        importedSuffix = S.importedSuffix,
                        fallbackName = S.untitled,
                    )
                ) {
                    is BackupImportResult.Success -> {
                        dataVersion++
                        toast(S.backupImported(result.diagrams, result.renamed))
                    }
                    BackupImportResult.Invalid -> toast(S.backupImportInvalid)
                    is BackupImportResult.Failure -> toast(S.backupImportFailed(result.reason))
                }
            }
        }
    }

    // 打开已保存图档（含未保存确认：由 requestOpen 守卫，避免静默丢弃当前未保存画布）
    fun performOpen(item: SavedFileItem) {
        scope.launch {
            val ok = controller.load(item)
            if (ok) {
                toast(S.opened(item.name))
                onTabSelected(BottomTab.EDITOR)
            } else {
                toast(S.openFailed)
            }
        }
    }

    fun requestOpen(item: SavedFileItem) {
        if (editorState.isDirty) {
            pendingOpenItem = item
            pendingAction = PendingUnsavedAction.OPEN_FILE
        } else {
            performOpen(item)
        }
    }

    fun runPendingAction(action: PendingUnsavedAction?) {
        when (action) {
            PendingUnsavedAction.CLEAR -> controller.clearCanvas()
            PendingUnsavedAction.NEW_DRAFT -> controller.clearCanvas() // 新建=清空并解绑文件，回到未命名新草稿
            PendingUnsavedAction.TEMPLATES -> showTemplateDialog = true
            PendingUnsavedAction.IMPORT_JSON -> importJsonLauncher.launch(
                arrayOf("application/json", "text/plain", "text/*"),
            )
            PendingUnsavedAction.OPEN_FILE -> {
                val item = pendingOpenItem
                pendingOpenItem = null
                if (item != null) performOpen(item)
            }
            PendingUnsavedAction.EXIT -> (context as? Activity)?.finish()
            null -> Unit
        }
    }

    // 状态栏图标深浅色随解析后的主题同步：亮底（亮色/沉浸紫）用深色图标，暗色用浅色图标
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view)
                .isAppearanceLightStatusBars = !resolvedDark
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
                onNew = {
                    if (editorState.isDirty) {
                        pendingAction = PendingUnsavedAction.NEW_DRAFT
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
                // 画布编辑工具栏仅在「编辑器」页显示；其他页签隐藏以释放垂直空间
                showActions = selectedTab == BottomTab.EDITOR,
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
                    onRequestOpen = { requestOpen(it) },
                    refreshKey = dataVersion,
                )
            }
        }
    }

    // 新草稿首次保存：引导输入文件名（默认名按已保存数量一次性计算，避免重组期重复 IO）
    if (showSaveNameDialog) {
        val defaultName = remember(showSaveNameDialog) {
            "流程图 ${repository.list().size + 1}"
        }
        SaveNameDialog(
            defaultName = defaultName,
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
                pendingOpenItem = null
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

    // 设置（原「偏好设置」）：语言 / 主题 / 背景 / 数据备份与迁移 / 使用说明
    if (showSettingsDialog) {
        SettingsDialog(
            currentLang = AppLang.current,
            onSelectLanguage = { lang ->
                AppLang.set(context, lang)
                toast(S.langSwitched(lang))
            },
            currentTheme = themeMode,
            onSelectTheme = onSelectTheme,
            currentBackground = AppCanvasBackground.mode,
            onSelectBackground = { AppCanvasBackground.set(context, it) },
            onExportBackup = {
                showSettingsDialog = false
                backupExportLauncher.launch(BackupRepository.fileName())
            },
            onImportBackup = {
                showSettingsDialog = false
                backupImportLauncher.launch(arrayOf("application/json", "text/plain", "text/*"))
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
                val current = action
                pendingAction = null
                if (controller.isFirstSave) {
                    // 先命名保存，成功后继续原动作
                    pendingAction = current
                    showSaveNameDialog = true
                } else {
                    scope.launch {
                        val ok = controller.saveExisting()
                        if (ok) {
                            toast(S.savedPlain)
                            runPendingAction(current)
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
                pendingOpenItem = null
            },
        )
    }
}
