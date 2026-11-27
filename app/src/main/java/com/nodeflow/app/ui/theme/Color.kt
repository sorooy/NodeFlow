package com.nodeflow.app.ui.theme

import androidx.compose.ui.graphics.Color

// ---- 浅色主题（Material3 基础色板）----
val LightPrimary = Color(0xFF2563EB)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightBackground = Color(0xFFF8FAFC)
val LightOnBackground = Color(0xFF0F172A)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF0F172A)
val LightSurfaceVariant = Color(0xFFE2E8F0)
val LightOnSurfaceVariant = Color(0xFF475569)

// ---- 深色主题（Material3 基础色板）----
val DarkPrimary = Color(0xFF60A5FA)
val DarkOnPrimary = Color(0xFF0B1220)
val DarkBackground = Color(0xFF0F172A)
val DarkOnBackground = Color(0xFFE2E8F0)
val DarkSurface = Color(0xFF1E293B)
val DarkOnSurface = Color(0xFFE2E8F0)
val DarkSurfaceVariant = Color(0xFF334155)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)

// ---- 画布语义色（浅色）----
val LightCanvasBackground = Color(0xFFF8FAFC)
val LightCanvasDot = Color(0xFFCBD5E1)
val LightNodeFill = Color(0xFFFFFFFF)
val LightNodeBorder = Color(0xFF94A3B8)
val LightNodeText = Color(0xFF0F172A)
val LightEdge = Color(0xFF64748B)
val LightEdgeLabelBackground = Color(0xFFFFFFFF)

// ---- 画布语义色（深色）----
val DarkCanvasBackground = Color(0xFF0F172A)
val DarkCanvasDot = Color(0xFF334155)
val DarkNodeFill = Color(0xFF1E293B)
val DarkNodeBorder = Color(0xFF64748B)
val DarkNodeText = Color(0xFFE2E8F0)
val DarkEdge = Color(0xFF94A3B8)
val DarkEdgeLabelBackground = Color(0xFF1E293B)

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
    "dark" to Color(0xFF0F172A),
    "white" to Color(0xFFF8FAFC),
    "blue" to Color(0xFF2563EB),
    "red" to Color(0xFFDC2626),
)
val LightFillTokens = mapOf(
    "default" to LightNodeFill,
    "blue" to Color(0xFFDBEAFE),
    "green" to Color(0xFFDCFCE7),
    "yellow" to Color(0xFFFEF9C3),
    "purple" to Color(0xFFEDE9FE),
    "gray" to Color(0xFFF1F5F9),
)

// ---- 节点样式 Token 调色板（深色主题）----
val DarkBorderTokens = mapOf(
    "default" to DarkNodeBorder,
    "blue" to Color(0xFF60A5FA),
    "green" to Color(0xFF4ADE80),
    "red" to Color(0xFFF87171),
    "orange" to Color(0xFFFBBF24),
    "purple" to Color(0xFFA78BFA),
)
val DarkTextTokens = mapOf(
    "default" to DarkNodeText,
    "dark" to Color(0xFF0F172A),
    "white" to Color(0xFFF8FAFC),
    "blue" to Color(0xFF93C5FD),
    "red" to Color(0xFFFCA5A5),
)
val DarkFillTokens = mapOf(
    "default" to DarkNodeFill,
    "blue" to Color(0xFF1E3A5F),
    "green" to Color(0xFF14532D),
    "yellow" to Color(0xFF713F12),
    "purple" to Color(0xFF4C1D95),
    "gray" to Color(0xFF334155),
)

// ---- 状态色 ----
val DirtyIndicatorLight = Color(0xFFF59E0B)
val DirtyIndicatorDark = Color(0xFFFBBF24)
val DangerLight = Color(0xFFDC2626)
val DangerDark = Color(0xFFF87171)
