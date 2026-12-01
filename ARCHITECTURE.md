# 技术架构文档（ARCHITECTURE.md）—— NodeFlow

## 1. 技术选型与存储边界
- **应用标识：** `NodeFlow`（建议包名 `com.nodeflow.app`）
- **开发语言与 UI 框架：** Kotlin + Jetpack Compose（适配 Android 平板大屏、多手势与主题切换）。
- **私有存储层：** 所有图表数据（JSON）、缩略图及元数据均保存在应用私有目录（`context.filesDir/nodeflow_diagrams/`），不依赖外部公共目录与网络同步。
- **导出层：** 将图表内容渲染至离屏 `Canvas` / `Bitmap` 并编码输出图片（PNG）、由 `SvgExporter` 生成矢量文件（SVG），或序列化 `DiagramJson`（JSON）——三者共用画布渲染/几何规则，供分享或导出使用。

## 2. 目录结构
```text
app/src/main/java/com/nodeflow/app/
├── MainActivity.kt              # NodeFlow 入口、主题挂载、底部导航与页面切换
├── model/                       # 数据模型（Diagram, FlowNode, FlowEdge, ViewportState, SavedFileItem, TodoItem）
├── state/                       # 编辑器状态（isDirty/历史栈/连线选中）、导出编排（EditorController）、任务待办（TodoController）
├── canvas/                      # 点阵画布、节点/连线渲染器、连线几何（EdgeGeometry）、智能对齐（SmartGuides）、自动排版与导出绘制
├── ui/
│   ├── components/              # 顶部工具栏（8 键胶囊/待保存点/⋮ 菜单）、底部导航栏（三页签）、属性面板、各类确认/编辑弹窗
│   ├── screens/                 # 编辑器页（含连线引导胶囊）、已保存文件列表页、任务待办页
│   ├── AppStrings.kt            # 双语字符串表（S）与语言状态（AppLang）
│   ├── AppTheme.kt              # 四档主题状态与持久化（SharedPreferences）
│   ├── AppCanvasBackground.kt   # 画布背景偏好（点阵/纯白）
│   └── theme/                   # 浅紫/深紫/沉浸紫主题与语义化颜色 Token
├── storage/                     # 私有目录文件读写、重命名、删除、缩略图生成、PNG 导出、待办持久化（TodoRepository / TodoJson）、跨设备备份（BackupRepository）
└── util/                        # 屏幕坐标 <-> 世界坐标转换、几何与校验工具、待办倒计时（TodoDeadline）
```

## 3. 坐标与主题策略
- **坐标系统：** 节点坐标与尺寸统一存储为世界坐标（单位 dp）；连线锚点不落盘，绘制与命中时按两节点矩形边界在世界坐标系实时计算（自动路由，节点移动时连线自动跟随）。交互命中与画布绘制均通过视口偏移（offset）与缩放比例（scale）经统一的坐标转换工具完成换算。
- **主题策略：** 配色由 AI 结合清爽现代的流程图视觉风格统一设计，语义化颜色 Token 封装于 `ui/theme/`，完整支持浅色与深色模式切换，组件内不写死孤立色值。系统状态栏图标深浅色（`isAppearanceLightStatusBars`）随主题同步切换，保证浅色/深色背景下的对比度。
- **阶段三紫色换肤（浅紫/深紫双套）：** 色值锚定设计稿与 Material3 紫色基线——浅色顶栏/导航 `#F3EDF7`、胶囊/缩放条 `#E8DEF8`、画布纯白；深色底 `#1D1B20`、面 `#2B2635`、主色 `#D0BCFF`，点阵提亮至 `#4A4458`、节点文字/描边提对比（`#EADDFF`）。`NodeFlowColors` 扩展 6 个界面语义键：`topBar`（顶栏）、`navBarBg`/`navIndicator`（底部导航底与选中胶囊）、`zoomPill`（缩放胶囊）、`panelBg`（属性面板）、`smartGuide`（拖拽辅助对齐线）；节点样式 Token（填充/边框/文字三组映射）仅调整深色默认值，其余保持内容色稳定。缩略图与 PNG/SVG 导出经 `themeColors` 渲染，深浅主题所见即所得。
- **矢量图标资产（阶段三，现存 18 个）：** `res/drawable/ic_nf_*.xml` 共 18 个 VectorDrawable，供 Compose `painterResource` + 主题 tint 着色：顶栏 `ic_nf_undo/redo/connect/add/fit/delete/new/save`、底部导航 `ic_nf_home/ic_nf_saved/ic_nf_todo`、面板 `ic_nf_edit_text/ic_nf_delete` 与形状预览 `ic_nf_shape_rect/rounded/diamond/pill`（随 `cycleNodeShape` 动态切换）、列表菜单 `ic_nf_rename/ic_nf_export`。语言/主题快捷入口收敛进设置后，原先的 `ic_nf_sun/moon/language/import/editor` 已失去引用，随死代码清理一并移除（可从 git 历史取回）。设计源稿见 `design/icon.svg`、`design/icon-glyph.svg`。
- **设计稿精准对齐（阶段三收尾，源稿 `NodeFlow.ai`）：** 顶栏操作栏重建为「图标+文字」白色胶囊按钮（`opPillBg` 语义键：浅 `#FFFFFF` / 深 `#49454F`，图标 18dp 上、10sp 标签下、圆角 12dp），9 个按钮各占 `weight(1f)` 等宽单元格均匀铺满整行、顺序 `撤销 重做 │ 连接 添加 适应 清除 新建 保存 导出`（重做后 1dp 竖线分组，`outlineVariant` 着色；「新建」位于「保存」左侧，文件操作成组）；「导出」已于后续迭代收拢至顶栏 ⋮ 溢出菜单，操作行精简为 8 键 `撤销 重做 │ 连接 添加 适应 清除 新建 保存`；连接激活态用主色、禁用态（撤销/重做栈空、无待保存点）降为次级色；缩放胶囊圆角改 10dp（对齐设计稿 31% 比例）；底部导航「编辑器」换 `ic_nf_home` 房子图标（对勾图标按需求弃用）。任意宽度下整行均匀分布、行永不溢出（极端字体缩放下标签省略号兜底）；语言/主题入口统一收拢至顶栏 ⋮ → 设置（第一行仅保留标题/待保存点/⋮，精简后无冗余快捷控件）。
- **四档主题（阶段四）：** `ThemeMode` 枚举（SYSTEM 跟随系统 / LIGHT 亮色浅紫 / DARK 暗色深紫 / PURPLE 沉浸紫）——沉浸紫为亮底高饱和紫罗兰界面（顶栏/导航 `#E9DDFA`、选中胶囊 `#D2BEF7`、缩放胶囊 `#D9C8F8`、面板 `#F1EBFF`、主色 `#7C3AED`、画布纯白），`NodeFlowColors` 第三套构造（`purpleNodeFlowColors`）+ `PurpleColorScheme`；切换入口：统一走 ⋮ → 设置「主题」2×2 单选区（`AppTheme.set` 持久化，旧布尔偏好自动迁移；顶栏不再保留主题快捷图标）；状态栏图标随解析后深浅同步（`resolveDark`），导出/缩略图颜色取解析后主题。
- **画布背景模式（阶段四）：** `CanvasBackgroundMode`（DOTS 点阵 / PLAIN 纯白）经 `ui/AppCanvasBackground` 持久化（`canvas_background_mode`，纯视图偏好不入模型/历史）；`FlowCanvas(showGrid)` 条件化网格层——纯白模式整段跳过点阵计算（零开销），节点/连线/拖拽/吸附/命中不受影响；导出与缩略图从不绘制网格，两种模式导出一致；入口为 ⋮ 设置「画布背景」单选区，切换即时生效并跨重启保持。

## 4. 版本基线
| 项 | 值 | 备注 |
| --- | --- | --- |
| Gradle wrapper | 9.3.1 | 本机 `GRADLE_USER_HOME` 已缓存 |
| AGP / Kotlin | 9.1.1 / 2.2.10 | Kotlin Compose 编译器插件 |
| Compose BOM / activity-compose | 2025.06.01 / 1.10.1 | 与参考工程 demo-app 一致 |
| SDK | compileSdk 36 / targetSdk 36 / minSdk 26 | 覆盖 Android 8.0+ 平板 |
| JDK | 17（`JAVA_HOME` 指向 jdk17） | 构建工具链 |
| 依赖边界 | 仅官方库：`core-ktx` / `activity-compose` / `compose ui` / `material3` / `ui-tooling-preview` / `material-icons-core` | 不引入 material-icons-extended（工具栏图标全部自绘矢量资源 `ic_nf_*`）；JSON 用 Android 内置 `org.json`，无第三方重型依赖 |

## 5. 数据模型与存储布局
### 5.1 私有目录布局
```text
filesDir/nodeflow_diagrams/
├── index.json            # SavedFileItem 列表，列表页一次读取
└── <uuid>/
    ├── diagram.json      # 图数据（含 viewport）
    └── thumb.png         # 缩略图（保存成功后生成）

filesDir/nodeflow_todos.json   # 任务待办（v2 结构化）：{ version:2, items:[{id,title,deadlineEpochDay?,planSteps,method?,done,createdAt}] }
```

### 5.2 核心类型（Kotlin，`model/`）
```kotlin
data class Diagram(id, name, nodes, edges, viewport, createdAt, updatedAt)
data class FlowNode(id, x, y, width, height, text, shape, borderColorToken?, textColorToken?, fillColorToken?, textAlignment)   // x/y 为节点左上角世界坐标，默认尺寸 160x64；颜色为语义 Token 名（null = 主题默认）；textAlignment: CENTER（默认）/ TOP_LEFT
enum class TextAlignment { CENTER, TOP_LEFT }
enum class NodeShape { RECTANGLE, ROUNDED_RECTANGLE, DIAMOND, PILL }
data class FlowEdge(id, sourceId, targetId, label: String?)                       // sourceId/targetId 指向节点 id
data class ViewportState(offsetX, offsetY, scale)                                 // scale ∈ [0.25, 4]，默认 1
data class SavedFileItem(id, name, createdAt, updatedAt)                          // index.json 条目

// 任务待办（结构化，阶段四升级）
data class PlanStep(id, text, isDone)                                             // 有序计划步骤
data class TodoItem(id, title, deadlineEpochDay: Long?, planSteps: List<PlanStep>, method: String?, done, createdAt)
data class TodoDraft(title, deadlineEpochDay: Long?, planSteps: List<PlanStep>, method: String?)  // 新建/编辑草稿
```
颜色 Token（`default/blue/green/red/orange/purple` 等）由 `ui/theme/NodePalette` 按深浅主题解析为实际颜色，面板色块与画布渲染共用（架构 §3 Token 取色）。

### 5.3 JSON 格式（均带 `version: 1` 便于后续迁移）
```json
// diagram.json
{
  "version": 1, "id": "<uuid>", "name": "<文件名>",
  "createdAt": 0, "updatedAt": 0,
  "viewport": { "offsetX": 0, "offsetY": 0, "scale": 1.0 },
  "nodes": [ { "id": "<uuid>", "x": 0, "y": 0, "width": 160, "height": 64,
               "text": "", "shape": "ROUNDED_RECTANGLE",
               "borderColorToken": null, "textColorToken": null, "fillColorToken": null,
               "textAlign": "CENTER" } ],
  "edges": [ { "id": "<uuid>", "sourceId": "<uuid>", "targetId": "<uuid>", "label": null } ]
}
// index.json
{ "version": 1, "files": [ { "id": "<uuid>", "name": "<文件名>", "createdAt": 0, "updatedAt": 0 } ] }
// nodeflow_todos.json（version 2；v1 兼容：title 缺省回退 text、其余字段为空）
{ "version": 2, "items": [ { "id": "<uuid>", "title": "<目标>", "deadlineEpochDay": 20793,
  "planSteps": [ { "id": "<uuid>", "text": "<步骤>", "isDone": false } ],
  "method": "<方法多行文本>", "done": false, "createdAt": 0 } ] }
// 跨设备备份（SAF 导出，不落私有目录）
{ "format": "nodeflow-backup", "version": 1, "exportedAt": 0,
  "diagrams": [ { "item": { "id": "<uuid>", "name": "<文件名>", "createdAt": 0, "updatedAt": 0 },
                  "data": { /* 完整 diagram.json */ }, "thumbnail": "<base64 PNG | null>" } ],
  "todos": [ /* 同 nodeflow_todos.json 的 items 条目 */ ] }
```

**跨设备备份与迁移（阶段五）：** `storage/BackupRepository` 负责备份 JSON 编解码与严格校验（`format`/`version`/每个图档可解析；缩略图必须是合法 PNG，否则按缺失处理）——编解码与待办共用 `storage/TodoJson`，与本地存储格式同源。`state/BackupController` 编排导出（读 `index.json` + 各图档 + 缩略图字节）与导入：**先整体校验后落盘**，格式/版本不符或任一图档损坏则零副作用失败；合并策略为“绝不覆盖”——图表 ID 或名称冲突时分配新 UUID 并重命名 `（导入）`/` (Imported)`（再冲突追加序号），待办 ID 冲突分配新 ID 保留双方；缩略图缺失/损坏时用 `DiagramExportRenderer` 按节点重建（512px / 当前主题）；导入完成后 `TodoController.replaceAll` 同步待办，主界面 `dataVersion` 自增驱动「已保存」列表刷新。备份不含 `activeFileId` 等编辑态，导入不触碰当前画布。
序列化统一走 `storage/` 封装层（org.json 手写读写），`model/` 不含 IO 逻辑。

## 6. 状态流向与渲染管线
- **单一状态源：** `state/EditorState` 持有 `nodes / edges / viewport / isDirty / activeFileId / activeFileName`（Compose State），撤销/重做历史栈亦挂于此。
- **配置变更与主题持久化：** `MainActivity` 在 Manifest 声明 `configChanges`（orientation/screenSize/screenLayout/smallestScreenSize/keyboardHidden/**uiMode**），旋转/分屏/系统深浅切换均不重建 Activity，画布内容/撤销历史/页签/视口天然保留（旋转后节点仍在原世界坐标，必要时「适应」回中）；主题偏好经 `ui/AppTheme`（SharedPreferences `nodeflow_settings`，与 `AppLang` 同文件）持久化——四档 `ThemeMode`（SYSTEM/LIGHT/DARK/PURPLE），系统深浅经 `LocalConfiguration` 观察并在 SYSTEM 模式即时跟随重组，启动时自动迁移旧版布尔键 `is_dark_theme`；进程被杀后主题不重置；未保存画布内容在进程死亡时按 PRD 显式保存模型清空。
- **视口与「适应」（阶段五）：** `EditorState.fitToContent()` 以内容真实包围盒（节点矩形 ∪ 连线贝塞尔采样点 ∪ 标签胶囊世界尺寸）计算缩放——四边留白左右/上 56dp、底部 104dp（避让右下角缩放胶囊与底栏），目标缩放夹在 25%–**125%**（`FIT_MAX_SCALE`，避免 2–4 节点小图被放大到 300%+ 贴边），定位取「可用区中心」（水平居中、垂直略偏上）。视口变化不入历史栈、不置 `isDirty`；打开图档沿用其保存视口，需要重新构图时点「适应」。
- **撤销/重做（快照式）：** 任何可逆修改（节点增删、拖拽结束位移、文本修改、连线增删、样式/形状变更）在变更前将内容快照入 undo 栈并清空 redo 栈；节点连续拖拽过程不入栈，仅在手指抬起且位置变化时记录一次；栈上限 100 条。`isDirty` 为派生值：当前内容与已保存基线快照（`markSaved` 时记录）不一致即为未保存——撤销回退到已保存状态时待保存点自动熄灭。
- **节点属性面板：** 选中节点时底部浮出（AnimatedVisibility）：填充/边框/文字三行 Token 色板（行距 14dp、色块 32dp、选中色块双层高亮环、横向滑动兜底），细分隔线之下为快捷操作行——左侧「编辑文本 / 切换形状」胶囊次级按钮、右侧独立「删除」；颜色变更经 `NodePalette` 按 Token 解析。
- **整理与模板（⋮ 入口）：** `canvas/LayoutManager`（分层自动排版）与 `model/DiagramTemplates`（预设模板）经顶栏 `⋮` 更多菜单暴露入口（模板新建走未保存确认闭环）。
- **流向：** UI 事件（手势/按钮）→ `state/` 状态变更 → `canvas/` 只读 state 渲染与命中计算 → 保存时由 `state/` 快照交给 `storage/` 落盘 → 成功后更新基线重置待保存点。
- **节点辅助对齐线（Smart Guides，阶段四）：** 纯几何计算封装于 `canvas/SmartGuides`（无 Compose 依赖）：拖拽节点取左/水平中/右与上/垂直中/下三条候选线，与其余静止节点对应线比对，差值 ≤6dp（`SNAP_THRESHOLD_DP`，世界坐标系）即输出该轴轻吸附偏移（x/y 独立判定）；吸附生效时生成贯穿「移动节点 ∪ 全部对齐节点」包围盒、两端各延伸 24dp 的辅助线段。候选位置基于「拖拽起点 + 累计原始位移」（吸附只校正落点），保证手指越出阈值即平滑脱离、不黏线。状态：`EditorState.dragGuides`（瞬态 Compose State，不入 Diagram/历史/JSON）；清理钩子覆盖 `commitNodeDrag`（抬手）/`discardNodeDrag`（未位移抬起、切双指）/`clearForNewDraft`/`restoreFromDiagram`/`restoreUnbound`。渲染：FlowCanvas 于节点/连线层之上绘制 1.5dp 虚线（`smartGuide` 语义 Token，浅 `#7C3AED`/深 `#D0BCFF`）——对齐列常与节点边缘/中心重合，垫在下层会被节点填充完全遮挡，置顶绘制为设计工具标准做法。历史与导出零侵入：吸附只影响最终落点（每手势仍一条快照），PNG/SVG/缩略图/JSON 不含辅助线。
- **连线几何与选中编辑（阶段四）：** 路由几何封装于 `canvas/EdgeGeometry`（纯函数）：轴向自适应侧锚（|dx|≥|dy| 走左右边中点，否则上下边中点）+ 三次贝塞尔曲线（控制点沿锚出轴延伸 45%），末端切线 = P3−C2 供箭头对齐节点边缘，标签锚点 = 曲线 t=0.5；画布 `EdgeRenderer` 与 `SvgExporter` 共用同一几何（PNG/缩略图复用 `drawEdge`）。选中编辑：`EditorState.selectedEdgeId` / `edgeEditRequest` 驱动高亮与编辑弹窗（标签再编辑 + 删除连线，均入历史栈）；命中优先级「标签胶囊矩形 → 节点 → 连线曲线（12dp 容差采样）」——标签为小目标且可能叠在节点矩形内故优先；清理钩子覆盖清场/载入/历史跳转校验/删节点级联。连接模式：顶栏 active 胶囊 + 画布顶部引导胶囊（`EditorScreen`，文案随 `pendingEdgeSourceId` 切换）+ 节点四边中点锚点圆圈与起点光环（`drawNode` 的 `showAnchors`，仅画布层、导出不含）。
- **「新建」状态闭环（阶段四）：** 工具栏「新建」在 `isDirty` 时先经未保存确认（`PendingUnsavedAction.NEW_DRAFT`）：「保存并新建」= 先走保存/首次命名流程再执行新建，「放弃更改」= 直接新建，「取消」= 零副作用；动作本身复用 `clearForNewDraft`（清空节点连线、解绑 `activeFileId/activeFileName`、重置视口/历史栈/选中/拖拽/辅助线状态），与「清除」共用同一清场管线、仅语义（解绑文件）不同。
- **画布工具栏可见性（阶段四）：** 顶栏第二行画布编辑工具栏（`撤销 重做 │ 连接 添加 适应 清除 新建 保存`，8 键；「导出」已移入 ⋮ 溢出菜单）经 `TopToolBar(showActions)` 仅在底部导航处于「编辑器」时渲染；「已保存」/「任务待办」页签隐藏该行（Scaffold topBar 高度自动收缩、内容区经 innerPadding 舒展），顶栏第一行（标题/待保存点/⋮）三页签常驻可用；工具栏启用态（撤销/重做栈、isDirty、连接中高亮）由 `EditorState` 派生，切回编辑器天然恢复，无状态迁移。
- **任务待办（阶段四/五，策略闭环）：** 底部导航第三页签，围绕「目标 → 期限 → 计划 → 方法」组织。`state/TodoController`（`items` Compose State）承载新增/编辑（目标必填）、完成切换、删除、计划步骤增删勾选与 ↑↓ 调序（`moveStep`，即时落盘）；每次变更经 `storage/TodoRepository` 即时落盘 `filesDir/nodeflow_todos.json`（**version 2**，org.json；v1 读取兼容：`title` 缺省回退旧 `text` 字段，旧条目零丢失，首次保存自动升级）。期限以 `deadlineEpochDay`（本地日期天粒度）存储，`util/TodoDeadline` 计算倒计时与**五档紧迫度**：逾期（errorContainer）/ 今天与 ≤3 天（primaryContainer）/ 4–7 天（secondaryContainer）/ 8–30 天（tertiaryContainer）/ >30 天（surfaceVariant），无期限 NONE。UI：标题下为进行中/已完成计数；「筛选」全部 / 进行中 / 已完成（`TodoFilter`，内存态）与「排序」默认 / 按期限（短→长）协同——先筛选后排序的派生视图，不回写存储；卡片摘要含期限徽章 + `计划 x/y` + 方法标识；展开区分「计划步骤」（标题 + x/y + 细进度条 + 勾选/↑↓调序/删除/内联新增）与「执行方法」（分隔线 + surfaceVariant 圆角衬底正文）两个区块，底部为编辑入口；卡片长按触发删除（二次确认「删除待办 · 确定删除「目标」吗？」，取消零副作用，删除即时落盘并收起展开态）。完整编辑弹窗：期限快捷档位「今天 / 7 天内 / 30 天内 / 自定义」+ yyyy-MM-dd 校验与清除、步骤排序、方法多行。与图档编辑状态完全独立（不入 isDirty/历史/导出）。
- **边界：** `storage/` 只碰磁盘、不持有编辑状态；UI 层不直接调用 `storage/`；`canvas/` 不依赖 Compose 页面组件。

## 7. 缩略图与导出规格
- **统一世界坐标缩放（阶段四补充）：** 画布内所有元素尺寸定义为世界 dp，渲染时统一 `× viewport.scale`（再 × density）：连线线宽与选中加粗、箭头大小、连线标签字号/内边距/胶囊圆角/描边、节点边框与选中高亮、连线起点光环、锚点圆、点阵直径。极小倍率下描边/箭头/点径设 1px 保底（仅防消失，不破坏比例）。连线标签尺寸单一来源 `canvas/EdgeLabelMetrics`（世界常量 + 胶囊尺寸估算），`EdgeRenderer` 渲染、`EditorState.labelAtScreen` 命中、`SvgExporter` 导出三处共用，避免 38% 等小倍率下"标签相对节点偏大"。SVG 导出所有尺寸 `× 导出 scale`（字号/描边/箭头/胶囊），文本换行按世界宽度估算，保证与画布所见一致。例外：智能辅助对齐线为拖拽瞬态 UI，保持屏幕像素（1.5dp 虚线），不参与世界缩放。
- **节点文本排版（阶段四）：** `FlowNode.textAlignment` 支持 CENTER（默认，行内居中 + 文本块垂直居中）与 TOP_LEFT（从形状安全内边距左上起笔）；两模式均为多行布局（保留显式 `\n`、按可用宽度自动换行，超长由形状裁剪）。安全内边距按形状计算：矩形/圆角矩形 8dp；胶囊 水平 `h×0.28`；菱形 水平 `w×0.12` + 垂直 `h×0.10`——保证左上起笔不压边框。画布 `drawNode`（缩略图/PNG 复用）、SVG 导出（逐行 `<text>`，顶左 `text-anchor="start"`、居中 `middle`，字符宽 0.62×字号估算换行）共用同一排版规则；旧图档缺 `textAlign` 字段时按居中解析（严格向下兼容）。**字号与自适应（阶段四补充）：** 文本字号为 14dp 世界单位 × 画布缩放（画布、缩略图、PNG、SVG 四处一致，修复导出文字偏小与缩放时字号漂移）；提交文本时 `canvas/NodeAutoSize` 按「节点宽度 − 形状安全内边距」测量内容高度，节点高度自动调整到「内容高度 + 上下内边距」（最小 64dp、向上取整到 8dp、上限 800dp，宽度保持用户设定），文本与高度作为同一快照入撤销栈。交互：属性面板「尺寸」下方为独立「对齐」行，`左上 / 居中` 两枚胶囊并排直接点选（左上在前）（`EditorState.setTextAlignment`，无变化不入栈），选中态用 `primary` 实底 + `onPrimary` 文字——紫色主题下 `primaryContainer` 与 `surfaceVariant` 过近，实底主色才能明确区分选中项；编辑弹窗文本框为多行输入（minLines 2 / maxLines 5）。
- **缩略图：** 保存成功后生成；内容包围盒 + 24dp 留白；最长边 ≤ 512px；PNG；背景色随当前主题。
- **PNG 导出：** 走系统 SAF「保存到设备」对话框（`ACTION_CREATE_DOCUMENT`，零权限，文件名默认 `<name>.png`）；内容包围盒 + 48dp 留白；2 倍渲染，最长边 ≤ 2048px；背景色随当前主题，避免深色模式下内容不可见或被裁切。
- **SVG 导出：** 几何与画布同源——`SvgExporter` 与 `EdgeRenderer` 共用 `EdgeGeometry` 贝塞尔路由与侧锚规则，连线为 `C` 三次曲线 + 切线箭头，标签为全圆角胶囊（淡紫描边），颜色取当前主题 `NodeFlowColors` 解析值；临时提示元素（锚点圆圈、引导胶囊、智能对齐线）从不进入任何导出产物。