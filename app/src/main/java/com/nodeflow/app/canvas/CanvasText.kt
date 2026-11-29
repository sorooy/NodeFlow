package com.nodeflow.app.canvas

import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * 画布文本测量与绘制助手：基于平台 StaticLayout（Android 标准组件）。
 * 字号为屏幕像素、不随画布缩放变化。
 */
internal object CanvasText {

    fun textPaint(color: Color, textSizePx: Float): TextPaint = TextPaint().apply {
        this.color = color.toArgb()
        this.textSize = textSizePx
        isAntiAlias = true
    }

    /** 限宽单行居中布局（连线标签用，超长省略） */
    fun layout(text: String, paint: TextPaint, maxWidthPx: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidthPx.coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(1)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

    /**
     * 多行布局（节点文本用）：不限制行数、保留显式换行符 `\n`、按宽度自动换行；
     * alignment 决定行内水平对齐（居中 / 左上起笔）。
     */
    fun layout(text: String, paint: TextPaint, maxWidthPx: Int, alignment: Layout.Alignment): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidthPx.coerceAtLeast(1))
            .setAlignment(alignment)
            .setLineSpacing(0f, 1.1f)
            .build()
}
