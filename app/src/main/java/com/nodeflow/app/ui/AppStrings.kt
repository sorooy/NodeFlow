package com.nodeflow.app.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 应用语言（V2 多语言）：中文 / English 双语，顶栏按钮即时切换，
 * 选择通过 SharedPreferences 记忆（下次启动保持）。
 * 文案统一从 [S] 读取，禁止在组件内写死中文（RULES：多语言覆盖）。
 */
object AppLang {

    enum class Lang { ZH, EN }

    var current by mutableStateOf(Lang.ZH)
        private set

    private const val PREFS = "nodeflow_settings"
    private const val KEY = "language"

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        current = prefs.getString(KEY, null)
            ?.let { stored -> runCatching { Lang.valueOf(stored) }.getOrDefault(Lang.ZH) }
            ?: Lang.ZH
    }

    fun toggle(context: Context) {
        current = if (current == Lang.ZH) Lang.EN else Lang.ZH
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, current.name).apply()
    }

    /** 直接设置语言（偏好设置弹窗用），并持久化 */
    fun set(context: Context, lang: Lang) {
        current = lang
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, lang.name).apply()
    }
}

/** 双语文案表。组件内一律引用 S.xxx，随 AppLang.current 即时切换。 */
object S {
    private fun pick(zh: String, en: String): String =
        if (AppLang.current == AppLang.Lang.ZH) zh else en

    // 顶栏
    val undo get() = pick("撤销", "Undo")
    val redo get() = pick("重做", "Redo")
    val save get() = pick("保存", "Save")
    val add get() = pick("添加", "Add")
    val connect get() = pick("连接", "Link")
    val connecting get() = pick("连接中", "Connecting")
    val arrange get() = pick("整理", "Tidy")
    val template get() = pick("模板", "Template")
    val settings get() = pick("设置", "Settings")
    val more get() = pick("更多", "More")
    val fit get() = pick("适应", "Fit")
    val new get() = pick("新建", "New")
    val clear get() = pick("清除", "Clear")
    val export get() = pick("导出", "Export")

    // 四档主题（阶段四）
    val settingsTheme get() = pick("主题", "Theme")
    val themeSystem get() = pick("跟随系统", "System")
    val themeLightMode get() = pick("亮色", "Light")
    val themeDarkMode get() = pick("暗色", "Dark")
    val themePurple get() = pick("紫色", "Purple")
    val settingsCanvasBg get() = pick("画布背景", "Canvas Background")
    val canvasBgDots get() = pick("点阵", "Dots")
    val canvasBgPlain get() = pick("纯白", "Plain")

    // 任务待办（阶段四）
    val tabTodo get() = pick("任务待办", "Tasks")
    val todoTitle get() = pick("任务待办", "Tasks")
    val todoGoal get() = pick("目标…", "Goal…")
    val todoGoalLabel get() = pick("目标（必填）", "Goal (required)")
    val todoAdd get() = pick("添加", "Add")
    val todoEmpty get() = pick("暂无待办，添加第一项吧", "No tasks yet — add your first one")
    val todoDelete get() = pick("删除", "Delete")
    val todoDeleteTitle get() = pick("删除待办", "Delete task")
    fun todoDeleteConfirm(title: String) = pick("确定删除「$title」吗？", "Delete \"$title\"?")

    // 结构化待办：期限 / 计划 / 方法
    val todoDeadline get() = pick("期限", "Deadline")
    val todoNoDeadline get() = pick("无期限", "No deadline")
    val todoToday get() = pick("今天", "Today")
    val todoIn7 get() = pick("7 天内", "Within 7 days")
    val todoIn30 get() = pick("30 天内", "Within 30 days")
    val todoCustom get() = pick("自定义", "Custom")
    val todoDateHint get() = pick("yyyy-MM-dd", "yyyy-MM-dd")
    val todoDateInvalid get() = pick("日期格式无效（yyyy-MM-dd）", "Invalid date (yyyy-MM-dd)")
    val todoPlan get() = pick("计划", "Plan")
    val todoMethod get() = pick("方法", "Method")
    val todoMethodHint get() = pick("做法 / 思路 / 策略…", "Approach / ideas / strategy…")
    val todoSortLabel get() = pick("排序", "Sort")
    val todoSortDefault get() = pick("默认", "Default")
    val todoSortDeadline get() = pick("按期限", "By deadline")
    val todoFilterLabel get() = pick("筛选", "Filter")
    val todoFilterAll get() = pick("全部", "All")
    val todoFilterActive get() = pick("进行中", "Active")
    val todoFilterDone get() = pick("已完成", "Done")
    val todoFilterEmpty get() = pick("没有符合筛选条件的待办", "No tasks match this filter")
    fun todoSummary(active: Int, done: Int) = pick("进行中 $active · 已完成 $done", "$active active · $done done")
    val todoPlanSection get() = pick("计划步骤", "Plan steps")
    val todoMethodSection get() = pick("执行方法", "Execution method")
    val todoStepMoveUp get() = pick("上移", "Move up")
    val todoStepMoveDown get() = pick("下移", "Move down")
    val todoAddStep get() = pick("添加步骤", "Add step")
    val todoStepHint get() = pick("步骤内容…", "Step text…")
    val todoEdit get() = pick("编辑", "Edit")
    fun todoEditTitle(create: Boolean) = if (create) pick("新建待办", "New Task") else pick("编辑待办", "Edit Task")
    fun todoDaysLeft(days: Long) = pick("剩 $days 天", "$days days left")
    val todoDueToday get() = pick("今天截止", "Due today")
    fun todoOverdue(days: Long) = pick("已逾期 $days 天", "$days days overdue")
    fun todoPlanProgress(done: Int, total: Int) = pick("计划 $done/$total", "Plan $done/$total")
    fun todoPlanSectionProgress(done: Int, total: Int) = pick("计划步骤 $done/$total", "Plan steps $done/$total")

    // 属性面板
    val panelFill get() = pick("填充", "Fill")
    val panelBorder get() = pick("边框", "Border")
    val panelText get() = pick("文字", "Text")
    val panelSize get() = pick("尺寸", "Size")
    val panelEditText get() = pick("编辑文本", "Edit Text")
    val panelShape get() = pick("形状", "Shape")
    val panelDelete get() = pick("删除", "Delete")
    val panelAlign get() = pick("对齐", "Align")
    val alignCenter get() = pick("居中", "Center")
    val alignTopLeft get() = pick("左上", "Top-left")
    fun shapeRounded() = pick("圆角", "Rounded")
    fun shapeRect() = pick("矩形", "Rect")
    fun shapeDiamond() = pick("菱形", "Diamond")
    fun shapePill() = pick("胶囊", "Pill")

    // 通用弹窗
    val ok get() = pick("确定", "OK")
    val cancel get() = pick("取消", "Cancel")
    val delete get() = pick("删除", "Delete")
    val discard get() = pick("放弃更改", "Discard")

    // 保存 / 重命名 / 删除 / 未保存确认
    val saveTitle get() = pick("保存流程图", "Save Flowchart")
    val filename get() = pick("文件名", "Name")
    val editNodeTitle get() = pick("编辑节点", "Edit Node")
    val nodeTextLabel get() = pick("节点文本", "Node text")
    val renameTitle get() = pick("重命名", "Rename")
    val deleteTitle get() = pick("删除流程图", "Delete Flowchart")
    fun deleteMsg(name: String) = pick(
        "将删除「$name」及其缩略图，此操作不可恢复。确定删除吗？",
        "This will delete \"$name\" and its thumbnail. This cannot be undone. Delete?",
    )
    val unsavedTitle get() = pick("未保存的更改", "Unsaved Changes")
    val unsavedMsg get() = pick(
        "当前图档存在未保存的修改，继续前要保存吗？",
        "This flowchart has unsaved changes. Save before continuing?",
    )

    // 模板 / 导出
    val templateTitle get() = pick("选择模板", "Choose a Template")
    val tplBlank get() = pick("空白画布", "Blank Canvas")
    val tplBasic get() = pick("基础流程", "Basic Flow")
    val tplApproval get() = pick("审批流", "Approval Flow")
    val settingsTitle get() = pick("设置", "Settings")
    val settingsLanguage get() = pick("语言", "Language")

    // 数据备份与迁移
    val backupSection get() = pick("数据备份与迁移", "Data Backup & Migration")
    val exportBackup get() = pick("导出备份", "Export Backup")
    val importBackup get() = pick("导入备份", "Import Backup")
    val backupHint get() = pick(
        "备份包含全部已保存图表与任务待办，导出为单个 JSON 文件，可传输到其他设备导入。",
        "Backup includes all saved diagrams and todos as a single JSON file you can move to another device.",
    )
    val backupMergeHint get() = pick(
        "导入为安全合并：同名或同 ID 的数据会自动重命名，不会覆盖现有内容。",
        "Imports merge safely: conflicting names or IDs are renamed, existing data is never overwritten.",
    )
    fun backupExported(count: Int) = pick("已导出备份（图表 $count 个）", "Backup exported ($count diagrams)")
    val backupExportEmpty get() = pick("已导出备份（暂无数据）", "Backup exported (no data)")
    val backupImportCancelled get() = pick("已取消导入", "Import cancelled")
    val backupImportInvalid get() = pick("导入失败：备份文件无效或已损坏", "Import failed: invalid or corrupted backup")
    fun backupImportFailed(reason: String) = pick("导入失败：$reason", "Import failed: $reason")
    fun backupImported(diagrams: Int, renamed: Int, todos: Int) = pick(
        "导入完成：图表 $diagrams 个（重命名 $renamed 个），待办 $todos 条",
        "Import complete: $diagrams diagrams ($renamed renamed), $todos todos",
    )
    val importedSuffix get() = pick("（导入）", " (Imported)")
    val untitled get() = pick("未命名", "Untitled")
    val langZh get() = pick("简体中文", "简体中文")
    val langEn get() = pick("English", "English")
    val aboutTitle get() = pick("使用说明", "Tips")
    val aboutText get() = pick(
        "· 离线应用：图表保存在应用私有目录，无需网络与登录\n" +
            "· 标题旁橙点 = 未保存修改，点击即可保存\n" +
            "· 「连接」模式：点起点再点终点建立连线\n" +
            "· 选中节点底部浮出面板：改色/改形状/调尺寸/对齐/删除\n" +
            "· 撤销/重做支持全部操作（含拖拽与样式）",
        "· Offline: diagrams are stored in the app's private directory\n" +
            "· Orange dot next to the title = unsaved changes; tap to save\n" +
            "· Connect mode: tap source then target to link nodes\n" +
            "· Select a node for the bottom panel: colors/shape/size/align/delete\n" +
            "· Undo/Redo covers every operation (including drags and styles)",
    )
    val exportTitle get() = pick("导出 / 导入", "Export / Import")
    val exportPng get() = pick("导出 PNG（当前画布）", "Export PNG (canvas)")
    val exportSvg get() = pick("导出 SVG（当前画布）", "Export SVG (canvas)")
    val exportJson get() = pick("导出 JSON（当前画布）", "Export JSON (canvas)")
    val importJson get() = pick("导入 JSON 到画布", "Import JSON to canvas")

    // 已保存列表
    val tabEditor get() = pick("编辑器", "Editor")
    val tabSaved get() = pick("已保存", "Saved")
    val listTitle get() = pick("已保存的流程图", "Saved Flowcharts")
    val listLoading get() = pick("正在加载…", "Loading…")
    val listEmpty get() = pick("暂无已保存的流程图", "No saved flowcharts yet")
    val listEmptyHint get() = pick(
        "在编辑器中绘制后，点击标题旁的待保存点即可保存",
        "Draw in the editor, then tap the dot next to the title to save",
    )
    val thumbNone get() = pick("无预览", "No preview")
    fun updatedAt(time: String) = pick("更新于 $time", "Updated $time")
    val menuOpen get() = pick("打开", "Open")
    val menuRename get() = pick("重命名", "Rename")
    val menuExportPng get() = pick("导出 PNG", "Export PNG")
    val menuDelete get() = pick("删除", "Delete")
    val footer get() = pick(
        "NodeFlow · 离线应用：图表保存在应用私有目录，无需网络与登录",
        "NodeFlow · Offline: diagrams are stored in the app's private directory",
    )

    // Toast / 提示
    fun savedAs(name: String) = pick("已保存「$name」", "Saved \"$name\"")
    val savedPlain get() = pick("已保存", "Saved")
    val saveFailed get() = pick("保存失败，请重试", "Save failed, please retry")
    fun opened(name: String) = pick("已打开「$name」", "Opened \"$name\"")
    val openFailed get() = pick("打开失败：图档缺失或已损坏", "Open failed: diagram missing or corrupted")
    fun renamedTo(name: String) = pick("已重命名为「$name」", "Renamed to \"$name\"")
    val renameDuplicate get() = pick("已存在同名文件，请换个名称", "Name already exists, pick another")
    val renameFailed get() = pick("重命名失败，请重试", "Rename failed, please retry")
    fun deleted(name: String) = pick("已删除「$name」", "Deleted \"$name\"")
    val deleteFailed get() = pick("删除失败，请重试", "Delete failed, please retry")
    val exportedPng get() = pick("已导出 PNG", "PNG exported")
    val exportedSvg get() = pick("已导出 SVG", "SVG exported")
    val exportedJson get() = pick("已导出 JSON", "JSON exported")
    val exportEmpty get() = pick("画布为空，暂无可导出内容", "Canvas is empty, nothing to export")
    fun exportWriteFailed(reason: String) = pick("导出失败：$reason", "Export failed: $reason")
    val importedJson get() = pick("已导入 JSON", "JSON imported")
    val importFailed get() = pick("导入失败：JSON 无效", "Import failed: invalid JSON")
    fun langSwitched(lang: AppLang.Lang) = when (lang) {
        AppLang.Lang.ZH -> pick("已切换到简体中文", "Switched to Chinese")
        AppLang.Lang.EN -> pick("Switched to English", "Switched to English")
    }
    val edgeLabelTitle get() = pick("连线标签", "Edge Label")
    val edgeLabelMsg get() = pick(
        "已选定起点与终点，可输入标签（如 Yes / No），留空则不添加标签。",
        "Source and target selected. Optionally enter a label (e.g. Yes / No); leave empty for none.",
    )
    val edgeLabelHint get() = pick("标签（可留空）", "Label (optional)")

    // 连线模式引导与连线编辑（阶段四）
    val connectHintStart get() = pick("点击起点节点", "Tap a source node")
    val connectHintTarget get() = pick("已选起点，点击目标节点完成连线", "Start selected — tap a target node")
    val exit get() = pick("退出", "Exit")
    val edgeEditTitle get() = pick("编辑连线", "Edit Edge")
    val deleteEdge get() = pick("删除连线", "Delete Edge")
}
