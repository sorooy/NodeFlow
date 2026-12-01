package com.nodeflow.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * NodeFlow 画布扩展语义色。
 * 画布元素（点阵、节点、连线）不属于 Material 色板，统一从这里取色，
 * 保证浅色/深色模式下画布与界面配色一致。
 */
@Immutable
data class NodeFlowColors(
    val canvasBackground: Color,
    val canvasDot: Color,
    val nodeFill: Color,
    val nodeBorder: Color,
    val nodeText: Color,
    val edge: Color,
    val edgeLabelBackground: Color,
    /** 连线标签胶囊描边（淡紫细线，随主题） */
    val edgeLabelBorder: Color,
    val dirtyIndicator: Color,
    val danger: Color,
    /** 顶栏底色（阶段三换肤语义键，浅紫 #F3EDF7 / 深紫面 #2B2635） */
    val topBar: Color,
    /** 底部导航底色 */
    val navBarBg: Color,
    /** 底部导航选中胶囊 */
    val navIndicator: Color,
    /** 右下角缩放胶囊（含 + / − 按钮） */
    val zoomPill: Color,
    /** 节点属性面板底色 */
    val panelBg: Color,
    /** 顶栏操作按钮胶囊底色（设计稿浅色为白色胶囊，深色提亮一档保证可见） */
    val opPillBg: Color,
    /** 拖拽智能辅助对齐线（Smart Guides，虚线，浅/深主题高对比紫） */
    val smartGuide: Color,
    /** 节点样式 Token → 实际颜色映射（面板色块与画布解析共用，深浅主题各自构造） */
    val nodeBorderTokens: Map<String, Color>,
    val nodeTextTokens: Map<String, Color>,
    val nodeFillTokens: Map<String, Color>,
)

val LocalNodeFlowColors = staticCompositionLocalOf {
    lightNodeFlowColors()
}

private fun lightNodeFlowColors() = NodeFlowColors(
    canvasBackground = LightCanvasBackground,
    canvasDot = LightCanvasDot,
    nodeFill = LightNodeFill,
    nodeBorder = LightNodeBorder,
    nodeText = LightNodeText,
    edge = LightEdge,
    edgeLabelBackground = LightEdgeLabelBackground,
    edgeLabelBorder = LightEdgeLabelBorder,
    dirtyIndicator = DirtyIndicatorLight,
    danger = DangerLight,
    topBar = LightTopBar,
    navBarBg = LightNavBarBg,
    navIndicator = LightNavIndicator,
    zoomPill = LightZoomPill,
    panelBg = LightPanelBg,
    opPillBg = LightOpPillBg,
    smartGuide = LightSmartGuide,
    nodeBorderTokens = LightBorderTokens,
    nodeTextTokens = LightTextTokens,
    nodeFillTokens = LightFillTokens,
)

private fun darkNodeFlowColors() = NodeFlowColors(
    canvasBackground = DarkCanvasBackground,
    canvasDot = DarkCanvasDot,
    nodeFill = DarkNodeFill,
    nodeBorder = DarkNodeBorder,
    nodeText = DarkNodeText,
    edge = DarkEdge,
    edgeLabelBackground = DarkEdgeLabelBackground,
    edgeLabelBorder = DarkEdgeLabelBorder,
    dirtyIndicator = DirtyIndicatorDark,
    danger = DangerDark,
    topBar = DarkTopBar,
    navBarBg = DarkNavBarBg,
    navIndicator = DarkNavIndicator,
    zoomPill = DarkZoomPill,
    panelBg = DarkPanelBg,
    opPillBg = DarkOpPillBg,
    smartGuide = DarkSmartGuide,
    nodeBorderTokens = DarkBorderTokens,
    nodeTextTokens = DarkTextTokens,
    nodeFillTokens = DarkFillTokens,
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
)

/** 沉浸紫（亮底高饱和紫罗兰界面）：白色画布 + 浓郁紫顶栏/导航/面板 */
private val PurpleColorScheme = lightColorScheme(
    primary = PurplePrimary,
    onPrimary = Color.White,
    primaryContainer = PurplePrimaryContainer,
    onPrimaryContainer = PurpleOnPrimaryContainer,
    secondaryContainer = PurpleNavIndicator,
    onSecondaryContainer = PurpleOnPrimaryContainer,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = PurpleBackground,
    onBackground = LightOnBackground,
    surface = Color.White,
    onSurface = LightOnSurface,
    surfaceVariant = PurpleSurfaceVariant,
    onSurfaceVariant = PurpleOnSurfaceVariant,
    outline = PurpleOutline,
    outlineVariant = PurpleOutlineVariant,
)

/** 四档主题（阶段四）：跟随系统 / 亮色（浅紫） / 暗色（深紫） / 紫色（沉浸紫） */
enum class ThemeMode { SYSTEM, LIGHT, DARK, PURPLE }

/** 解析实际深浅：SYSTEM 跟随系统；PURPLE 为亮底主题（状态栏用深色图标） */
fun ThemeMode.resolveDark(systemDark: Boolean): Boolean = when (this) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.PURPLE -> false
}

private fun purpleNodeFlowColors() = NodeFlowColors(
    canvasBackground = Color.White,
    canvasDot = PurpleCanvasDot,
    nodeFill = Color.White,
    nodeBorder = PurpleNodeBorder,
    nodeText = LightNodeText,
    edge = PurpleEdge,
    edgeLabelBackground = Color.White,
    edgeLabelBorder = PurpleEdgeLabelBorder,
    dirtyIndicator = DirtyIndicatorLight,
    danger = DangerLight,
    topBar = PurpleTopBar,
    navBarBg = PurpleTopBar,
    navIndicator = PurpleNavIndicator,
    zoomPill = PurpleZoomPill,
    panelBg = PurplePanelBg,
    opPillBg = Color.White,
    smartGuide = PurpleSmartGuide,
    nodeBorderTokens = LightBorderTokens,
    nodeTextTokens = LightTextTokens,
    nodeFillTokens = LightFillTokens,
)

/** 便捷取色入口：NodeFlowThemeDefaults.colors.canvasDot */
object NodeFlowThemeDefaults {
    val colors: NodeFlowColors
        @Composable get() = LocalNodeFlowColors.current
}

@Composable
fun NodeFlowTheme(
    themeMode: ThemeMode,
    systemDark: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = themeMode.resolveDark(systemDark)
    val colorScheme = when (themeMode) {
        ThemeMode.PURPLE -> PurpleColorScheme
        else -> if (dark) DarkColorScheme else LightColorScheme
    }
    CompositionLocalProvider(
        LocalNodeFlowColors provides when (themeMode) {
            ThemeMode.PURPLE -> purpleNodeFlowColors()
            else -> if (dark) darkNodeFlowColors() else lightNodeFlowColors()
        },
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NodeFlowTypography,
            content = content,
        )
    }
}
