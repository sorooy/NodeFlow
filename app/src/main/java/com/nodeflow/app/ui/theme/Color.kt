package com.nodeflow.app.ui.theme

import androidx.compose.ui.graphics.Color

// ---- 浅色主题（Material3 紫色基线，锚定设计稿：顶栏 #F3EDF7、胶囊 #E8DEF8）----
val LightPrimary = Color(0xFF6750A4)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFEADDFF)
val LightOnPrimaryContainer = Color(0xFF21005D)
val LightSecondaryContainer = Color(0xFFE8DEF8)
val LightOnSecondaryContainer = Color(0xFF1D192B)
// 期限 8–30 天档（暖琥珀衬底，与主/次容器区分）
val LightTertiaryContainer = Color(0xFFFFE8C2)
val LightOnTertiaryContainer = Color(0xFF5C3D00)
val LightBackground = Color(0xFFFEF7FF)
val LightOnBackground = Color(0xFF1D1B20)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF1D1B20)
val LightSurfaceVariant = Color(0xFFE7E0EC)
val LightOnSurfaceVariant = Color(0xFF49454F)
val LightOutline = Color(0xFF79747E)
val LightOutlineVariant = Color(0xFFCAC4D0)

// ---- 深色主题（沉稳深紫：底 #1D1B20、面 #2B2635、主 #D0BCFF，描边/文字对比度提升）----
val DarkPrimary = Color(0xFFD0BCFF)
val DarkOnPrimary = Color(0xFF381E72)
val DarkPrimaryContainer = Color(0xFF4F378B)
val DarkOnPrimaryContainer = Color(0xFFEADDFF)
val DarkSecondaryContainer = Color(0xFF4A4458)
val DarkOnSecondaryContainer = Color(0xFFE8DEF8)
val DarkTertiaryContainer = Color(0xFF5A4316)
val DarkOnTertiaryContainer = Color(0xFFFFE0A3)
val DarkBackground = Color(0xFF1D1B20)
val DarkOnBackground = Color(0xFFE6E0E9)
val DarkSurface = Color(0xFF2B2635)
val DarkOnSurface = Color(0xFFEADDFF)
val DarkSurfaceVariant = Color(0xFF49454F)
val DarkOnSurfaceVariant = Color(0xFFCAC4D0)
val DarkOutline = Color(0xFF938F99)
val DarkOutlineVariant = Color(0xFF49454F)

// ---- 阶段三换肤语义键：顶栏 / 底部导航 / 选中胶囊 / 缩放胶囊 / 属性面板 ----
val LightTopBar = Color(0xFFF3EDF7)
val LightNavBarBg = Color(0xFFF3EDF7)
val LightNavIndicator = Color(0xFFE8DEF8)
val LightZoomPill = Color(0xFFE8DEF8)
val LightPanelBg = Color(0xFFF3EDF7)
val LightOpPillBg = Color(0xFFFFFFFF)
val LightSmartGuide = Color(0xFF7C3AED)

val DarkTopBar = Color(0xFF2B2635)
val DarkNavBarBg = Color(0xFF2B2635)
val DarkNavIndicator = Color(0xFF4A4458)
val DarkZoomPill = Color(0xFF4A4458)
val DarkPanelBg = Color(0xFF2B2635)
val DarkOpPillBg = Color(0xFF49454F)
val DarkSmartGuide = Color(0xFFD0BCFF)

// ---- 画布语义色（浅色：纯白画布 + 紫灰点阵）----
val LightCanvasBackground = Color(0xFFFFFFFF)
val LightCanvasDot = Color(0xFFC9C2DB)
val LightNodeFill = Color(0xFFFFFFFF)
val LightNodeBorder = Color(0xFF8B84A5)
val LightNodeText = Color(0xFF1D1B20)
val LightEdge = Color(0xFF6D6792)
val LightEdgeLabelBackground = Color(0xFFFFFFFF)
val LightEdgeLabelBorder = Color(0xFFCAC4D0)

// ---- 画布语义色（深色：深紫底 + 提亮点阵/描边，保证不发闷）----
val DarkCanvasBackground = Color(0xFF1D1B20)
val DarkCanvasDot = Color(0xFF4A4458)
val DarkNodeFill = Color(0xFF2B2635)
val DarkNodeBorder = Color(0xFF8F86B3)
val DarkNodeText = Color(0xFFEADDFF)
val DarkEdge = Color(0xFFA49BC0)
val DarkEdgeLabelBackground = Color(0xFF2B2635)
val DarkEdgeLabelBorder = Color(0xFF49454F)

// ---- 节点样式 Token 调色板（浅色主题，面板色块与解析共用）----
val LightBorderTokens = mapOf(
    "default" to LightNodeBorder,
    "blue" to Color(0xFF2563EB),
    "green" to Color(0xFF16A34A),
    "red" to Color(0xFFDC2626),
    "orange" to Color(0xFFEA580C),
    "purple" to Color(0xFF7C3AED),
)
val LightTextTokens = mapOf(
    "default" to LightNodeText,
    "dark" to Color(0xFF1D1B20),
    "white" to Color(0xFFFEF7FF),
    "blue" to Color(0xFF2563EB),
    "red" to Color(0xFFDC2626),
)
val LightFillTokens = mapOf(
    "default" to LightNodeFill,
    "blue" to Color(0xFFDBEAFE),
    "green" to Color(0xFFDCFCE7),
    "yellow" to Color(0xFFFEF9C3),
    "purple" to Color(0xFFEDE9FE),
    "gray" to Color(0xFFF1EFF5),
)

// ---- 节点样式 Token 调色板（深色主题）----
val DarkBorderTokens = mapOf(
    "default" to DarkNodeBorder,
    "blue" to Color(0xFF93C5FD),
    "green" to Color(0xFF4ADE80),
    "red" to Color(0xFFF87171),
    "orange" to Color(0xFFFBBF24),
    "purple" to Color(0xFFB39DFA),
)
val DarkTextTokens = mapOf(
    "default" to DarkNodeText,
    "dark" to Color(0xFF1D1B20),
    "white" to Color(0xFFFEF7FF),
    "blue" to Color(0xFF93C5FD),
    "red" to Color(0xFFFCA5A5),
)
val DarkFillTokens = mapOf(
    "default" to DarkNodeFill,
    "blue" to Color(0xFF24344F),
    "green" to Color(0xFF1B4332),
    "yellow" to Color(0xFF5C3D10),
    "purple" to Color(0xFF45286B),
    "gray" to Color(0xFF3A3548),
)

// ---- 状态色 ----
val DirtyIndicatorLight = Color(0xFFF59E0B)
val DirtyIndicatorDark = Color(0xFFFBBF24)
val DangerLight = Color(0xFFB3261E)
val DangerDark = Color(0xFFF2B8B5)

// ---- 四档主题·沉浸紫（亮底高饱和紫罗兰界面，阶段四）----
val PurplePrimary = Color(0xFF7C3AED)
val PurplePrimaryContainer = Color(0xFFE8DDFE)
val PurpleOnPrimaryContainer = Color(0xFF2E1065)
val PurpleBackground = Color(0xFFF7F3FF)
val PurpleSurfaceVariant = Color(0xFFEADFF9)
val PurpleOnSurfaceVariant = Color(0xFF57516B)
val PurpleOutline = Color(0xFF7C6F9B)
val PurpleOutlineVariant = Color(0xFFD3C8E8)
val PurpleTopBar = Color(0xFFE9DDFA)
val PurpleNavIndicator = Color(0xFFD2BEF7)
val PurpleZoomPill = Color(0xFFD9C8F8)
val PurplePanelBg = Color(0xFFF1EBFF)
val PurpleCanvasDot = Color(0xFFCDC2E4)
val PurpleNodeBorder = Color(0xFF8B7FB0)
val PurpleEdge = Color(0xFF7C6BA8)
val PurpleEdgeLabelBorder = Color(0xFFCFC2E8)
val PurpleSmartGuide = Color(0xFF7C3AED)
