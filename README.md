# NodeFlow（节点流）

> Android 平板上的**离线优先**流程图绘制应用：点阵画布、拖拽节点、连线标签、本地私有存储、深浅主题、中英双语、PNG / SVG / JSON 导出导入。

[![star](https://gitee.com/op00007/NodeFlow/badge/star.svg?theme=dark)](https://gitee.com/op00007/NodeFlow/stargazers)
[![fork](https://gitee.com/op00007/NodeFlow/badge/fork.svg?theme=dark)](https://gitee.com/op00007/NodeFlow/members)

- 语言 / Language：Kotlin + Jetpack Compose
- 平台：Android 8.0+（minSdk 26），以平板横竖屏触控与手写笔为主要目标
- 版本：`0.1.0`（versionCode 1）
- 依赖边界：仅 Android 官方库，**零第三方运行时依赖、零网络权限**
- 数据边界：所有图表只写入应用私有目录 `filesDir/nodeflow_diagrams/`，不联网、不登录、无广告

---

## 1. 它是什么

NodeFlow 是一个把「画流程图」这件事做轻的 Android 应用：打开即画，画完即存，存完全部离线。没有账号体系、没有云端同步、没有订阅弹窗，所有图档（JSON + 缩略图）都躺在应用私有目录里，随应用卸载一并清理。

交互参考 FlowChart Studio 一类工具的组织方式：顶部两行工具栏、中央点阵画布、底部两个 Tab（编辑器 / 已保存）。

## 2. 功能特性

### 2.1 画布与编辑

| 能力 | 说明 |
| --- | --- |
| 点阵画布 | 点阵网格背景随缩放自适应，节点外区域为空白画布 |
| 缩放与平移 | 双指捏合缩放（以捏合中心为锚点，`scale ∈ [0.25, 4]`）、双指/单指拖拽平移；右下角显示百分比并提供 `+ / −` 快捷缩放 |
| 一键适应 | 顶栏 `适应` 将全部节点居中缩放至可视区；空画布时复位到 100% |
| 节点增删 | 顶栏 `添加` 在视口中心插入节点；`清除` 清空画布（可撤销前快照） |
| 拖拽定位 | 节点平滑跟手拖动，抬起且位移才记入撤销历史 |
| 文本编辑 | 双击/属性面板 `编辑文本` 修改节点文字，长文本自动换行适配 |
| 连线与标签 | `连接` 进入连线模式后依次点选两个节点生成有向连线；连线锚点按节点矩形边界自动路由，节点移动时连线跟随；支持给连线加标签（如 `Yes` / `No`），标签沿法线偏移并带衬底，斜线不压字 |
| 节点样式 | 选中节点底部浮出属性面板：`填充` / `边框` / `文字` 三行语义色板（含「默认」），`32dp` 色块 + 选中双层高亮环；形状切换 `矩形 / 圆角矩形 / 菱形 / 胶囊形`；删除节点级联删除相关连线 |
| 撤销 / 重做 | 快照式历史栈（上限 100 条），覆盖增删、移动、文本、连线、样式与形状变更；栈空按钮自动置灰 |

### 2.2 保存与文件管理

| 能力 | 说明 |
| --- | --- |
| 待保存点 | 标题旁圆点表示存在未落盘修改，同时作为保存入口；保存成功后自动熄灭 |
| 显式保存 | 顶栏 `保存` 按钮，无修改时置灰 |
| 新建 / 续存 | 新建图档首次保存弹窗命名并创建记录；从列表打开的图档再次保存**直接回写原文件**，不产生副本 |
| 未保存拦截 | 存在待保存点时，新建、打开其他文件、导入等可能丢失更改的操作会先弹确认（保存 / 放弃 / 取消） |
| 私有文件列表 | `已保存` 页展示缩略图 + 名称 + 时间，支持打开、重命名、导出、删除（删除二次确认，弹窗均支持无副作用的取消） |
| 缩略图 | 保存成功后生成，内容包围盒 + 24dp 留白，最长边 ≤ 512px，背景随当前主题 |

### 2.3 主题、语言与导出

| 能力 | 说明 |
| --- | --- |
| 浅色 / 深色主题 | 顶栏一键切换，语义化颜色 Token 统一管理，状态栏图标深浅色跟随主题 |
| 中 / 英双语 | 顶栏一键切换，文案表集中在 `ui/AppStrings.kt`，选择经 `SharedPreferences` 持久化 |
| PNG 导出 | 走 SAF「保存到设备」，2 倍渲染、最长边 ≤ 2048px、48dp 留白、背景随主题（避免深色模式下内容不可见） |
| SVG 导出 | 矢量输出，节点、连线、箭头与标签可再编辑 |
| JSON 导出 / 导入 | 源文件级导入导出，导入前同样走未保存确认，便于备份与跨设备迁移 |

### 2.4 已实现但入口暂未开放（V2 预留）

`canvas/LayoutManager.kt`（分层自动排版）与 `model/DiagramTemplates.kt`（内置流程图模板）算法已完成并通过构建验证，但为给顶栏腾出横向空间，当前版本的 `整理` / `模板` 入口已移除，后续计划以设置页或更多菜单形式恢复（见 `TODO.md` 阶段二）。

## 3. 界面结构

```
┌──────────────────────────────────────────────────────────┐
│ NodeFlow ●  文档标题                        [中文] [深色] │  第一行：标题 + 待保存点 + 主题/语言
│ 撤销  重做  保存  添加  连接  适应  清除  导出            │  第二行：8 个编辑操作（竖屏完整排布）
├──────────────────────────────────────────────────────────┤
│                                                          │
│                 ·  ·  ·  ·  ·  ·  ·  ·                   │  中央：点阵画布
│              ┌──────────┐      ┌──────────┐              │        捏合缩放 / 拖拽平移
│              │  接收请求  │─────▶│  判断合法性 │              │        节点拖拽 / 连接模式
│              └──────────┘ Yes  └──────────┘              │
│                 98%   [−] [+]                            │        右下：缩放指示与快捷按钮
├──────────────────────────────────────────────────────────┤
│                    编辑器   │   已保存                     │  底部：两个 Tab
└──────────────────────────────────────────────────────────┘
```

- **节点属性面板**：选中节点时自底部浮出（`AnimatedVisibility`），点空白处自动收起；细分隔线之上为三行色板，之下左侧为 `编辑文本 / 切换形状` 胶囊按钮、右侧为独立 `删除`。
- **弹窗集合**：保存命名、节点文本、连线标签、重命名、删除确认、未保存确认、导出格式选择——统一由 `ui/components/` 提供，取消路径无副作用。

## 4. 技术栈

| 项 | 版本 / 取值 |
| --- | --- |
| 语言 | Kotlin 2.2.10（Compose 编译器插件） |
| UI | Jetpack Compose（BOM 2025.06.01）+ Material 3 |
| 构建 | Gradle 9.3.1 / AGP 9.1.1 / JDK 17 |
| SDK | compileSdk 36 · targetSdk 36 · minSdk 26 |
| 应用 ID | `com.nodeflow.app` |
| 依赖 | `core-ktx`、`activity-compose`、`compose ui`、`material3`、`ui-tooling-preview`、`material-icons-core`；JSON 使用 Android 内置 `org.json` |

## 5. 代码结构

```text
app/src/main/java/com/nodeflow/app/
├── MainActivity.kt                 # 入口：主题挂载、底部导航、页面切换与全局弹窗/意图编排
├── model/                          # 纯数据：Diagram / FlowNode / FlowEdge / ViewportState / SavedFileItem / DiagramTemplates
├── state/                          # EditorState（唯一状态源）+ EditorController（编辑动作与撤销栈）
├── canvas/                         # FlowCanvas、NodeRenderer、EdgeRenderer、EdgeRouting、LayoutManager、SvgExporter、DiagramExportRenderer
├── storage/                        # DiagramRepository、DiagramJson、PngExportWriter、TextExportWriter（只碰磁盘）
├── ui/
│   ├── components/                 # 顶栏、底栏、属性面板与各类弹窗
│   ├── screens/                    # EditorScreen / SavedListScreen
│   └── theme/                      # Color / Theme / Type / NodePalette（语义 Token）
├── util/CoordinateTransformer.kt   # 屏幕坐标 ⇄ 世界坐标唯一换算入口
└── ui/AppStrings.kt                # 中英文案表
```

**分层约定**（实现红线，详见 `RULES.md`）：

- `state/` 是唯一状态源；UI 只发事件，`canvas/` 只读 state 渲染与命中计算。
- `storage/` 只碰磁盘、不持有编辑状态；UI 层不直接调用 `storage/`。
- 坐标换算一律走 `CoordinateTransformer`，禁止在组件内手写 `x * scale + offset`。
- 颜色一律经 `ui/theme` 语义 Token 解析，组件内不写死色值。

## 6. 数据模型与存储

### 6.1 目录布局

```text
filesDir/nodeflow_diagrams/
├── index.json            # 文件列表（SavedFileItem 数组），列表页一次读取
└── <uuid>/
    ├── diagram.json      # 图数据（含 viewport）
    └── thumb.png         # 缩略图（保存成功后生成）
```

### 6.2 核心类型

```kotlin
data class Diagram(id, name, nodes, edges, viewport, createdAt, updatedAt)

data class FlowNode(
    id, x, y, width, height,        // x/y 为左上角世界坐标（dp），默认 160 × 64
    text, shape,                    // NodeShape: RECTANGLE / ROUNDED_RECTANGLE / DIAMOND / PILL
    borderColorToken?, textColorToken?, fillColorToken?   // 语义 Token 名，null = 主题默认
)

data class FlowEdge(id, sourceId, targetId, label: String?)

data class ViewportState(offsetX, offsetY, scale)         // scale ∈ [0.25, 4]
data class SavedFileItem(id, name, createdAt, updatedAt)  // index.json 条目
```

连线锚点**不落盘**：绘制与命中时按两节点矩形边界实时计算，因此节点移动后连线自动跟随，也不会因为缩放/主题变化而失效。

### 6.3 JSON 格式（统一带 `version: 1` 便于迁移）

```json
// diagram.json
{
  "version": 1, "id": "<uuid>", "name": "<文件名>",
  "createdAt": 0, "updatedAt": 0,
  "viewport": { "offsetX": 0, "offsetY": 0, "scale": 1.0 },
  "nodes": [{
    "id": "<uuid>", "x": 0, "y": 0, "width": 160, "height": 64,
    "text": "", "shape": "ROUNDED_RECTANGLE",
    "borderColorToken": null, "textColorToken": null, "fillColorToken": null
  }],
  "edges": [{ "id": "<uuid>", "sourceId": "<uuid>", "targetId": "<uuid>", "label": null }]
}
```

旧版 `colorToken` 字段仍可向下兼容读取。

## 7. 构建与运行

环境要求：JDK 17、Android SDK 36（`local.properties` 指向本机 SDK 路径，该文件不入库）。

```bash
# 调试构建
./gradlew :app:assembleDebug

# 安装到已连接设备
./gradlew :app:installDebug

# 产物
app/build/outputs/apk/debug/app-debug.apk
```

Windows 下用 `gradlew.bat`。首次构建若拉依赖缓慢，可自行为 Maven 仓库配置镜像（例如阿里云 `https://maven.aliyun.com/repository/public`），本工程不内置任何私有仓库。

## 8. 文档索引

| 文档 | 内容 |
| --- | --- |
| [PRD.md](PRD.md) | 产品定位、页面与交互结构、MVP / V2 功能范围、非功能需求 |
| [ARCHITECTURE.md](ARCHITECTURE.md) | 技术选型、版本基线、数据模型与 JSON 格式、状态流向与渲染管线、导出规格 |
| [RULES.md](RULES.md) | AI 协作开发约定：保存一致性、私有目录边界、坐标换算、主题 Token、交付自检 |
| [TODO.md](TODO.md) | 分阶段开发进度与剩余事项 |

## 9. 开发约定摘要

1. **先方案后代码**：涉及新功能或跨文件改动，先给「修改思路 + 文件清单 + 数据/状态影响」。
2. **保存状态一致性**：严格维护 `activeFileId` / `activeFileName` / `isDirty`；续存必须回写原文件；保存成功后重置 `isDirty`；有未保存修改时先弹确认。
3. **单一换算入口**：拖拽、命中、渲染缩放的坐标换算统一走 `CoordinateTransformer`。
4. **错误不吞**：空画布、空列表、重名/空名、读写与导出失败都要有明确提示，先定位根因再修。
5. **交付自检**：每次改动附带 2–3 条 Android 平板验证步骤（含正常路径与边界/异常场景）。

## 10. 路线图

- [x] 点阵画布、缩放平移、节点拖拽与连线标签
- [x] 待保存点、续存与未保存拦截
- [x] 私有文件列表（缩略图 / 打开 / 重命名 / 导出 / 删除）
- [x] 浅色深色主题、Adaptive Icon
- [x] 撤销 / 重做快照历史栈
- [x] 节点样式与形状属性面板
- [x] 中英双语、SVG / JSON 导出与 JSON 导入
- [ ] 恢复自动排版（整理）与预设模板的界面入口
- [ ] 偏好设置与使用说明页
- [ ] 节点尺寸手动调整

## 11. 许可

本仓库暂未附带开源许可证（Authors 保留权利）。如需在其它项目中引用或分发，请先通过仓库 Issue 联系作者。
