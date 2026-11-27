# NodeFlow（节点流）

Android 平板上的**离线优先流程图应用**：在点阵画布上拖拽节点、连线、加标签，图档存在应用私有目录——不联网、不登录、无广告。

- **技术栈**：Kotlin + Jetpack Compose（Material 3）
- **平台**：Android 8.0+（minSdk 26 / targetSdk 36），面向平板触控与手写笔
- **版本**：`0.1.0` ｜ **应用 ID**：`com.nodeflow.app` ｜ **依赖**：仅 Android 官方库

## 核心功能

- **画布**：点阵网格、双指缩放平移（25%–400%）、一键适应、拖拽节点、增删与改字、节点连线及连线标签
- **编辑**：撤销 / 重做（快照栈，100 步）、节点填充 / 边框 / 文字色板、四种形状（矩形 / 圆角 / 菱形 / 胶囊）
- **保存**：待保存点提示、新建首次命名保存、已打开文件回写原文件、未保存离开确认
- **文件**：私有目录列表 + 缩略图，支持打开 / 重命名 / 导出 / 删除
- **导出**：PNG（2 倍渲染，最长边 ≤ 2048px）、SVG 矢量、JSON 源文件导出与导入
- **外观**：浅色 / 深色主题、中英双语切换

## 构建

需要 JDK 17 与 Android SDK 36（`local.properties` 自行指向本机 SDK）：

```bash
./gradlew :app:assembleDebug     # 产物 app/build/outputs/apk/debug/app-debug.apk
```

## 文档

| 文件 | 内容 |
| --- | --- |
| [PRD.md](PRD.md) | 产品需求与功能范围 |
| [ARCHITECTURE.md](ARCHITECTURE.md) | 技术架构、数据模型与 JSON 格式 |
| [RULES.md](RULES.md) | 开发约定与红线 |
| [TODO.md](TODO.md) | 开发进度与待办 |

## 许可

暂未附带开源许可证。如需引用或分发，请先通过 Issue 联系作者。
