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
    val dirtyIndicator: Color,
    val danger: Color,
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
    dirtyIndicator = DirtyIndicatorLight,
    danger = DangerLight,
)

private fun darkNodeFlowColors() = NodeFlowColors(
    canvasBackground = DarkCanvasBackground,
    canvasDot = DarkCanvasDot,
    nodeFill = DarkNodeFill,
    nodeBorder = DarkNodeBorder,
    nodeText = DarkNodeText,
    edge = DarkEdge,
    edgeLabelBackground = DarkEdgeLabelBackground,
    dirtyIndicator = DirtyIndicatorDark,
    danger = DangerDark,
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
)

/** 便捷取色入口：NodeFlowThemeDefaults.colors.canvasDot */
object NodeFlowThemeDefaults {
    val colors: NodeFlowColors
        @Composable get() = LocalNodeFlowColors.current
}

@Composable
fun NodeFlowTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    CompositionLocalProvider(
        LocalNodeFlowColors provides if (darkTheme) darkNodeFlowColors() else lightNodeFlowColors(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NodeFlowTypography,
            content = content,
        )
    }
}
