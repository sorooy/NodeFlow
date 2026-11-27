package com.nodeflow.app.canvas

import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * 画布文本测量与绘制助手：基于平台 StaticLayout（Android 标准组件）。
 * 字号为屏幕像素、不随画布缩放变化；单行居中、限宽省略。
 */
internal object CanvasText {

    fun textPaint(color: Color, textSizePx: Float): TextPaint = TextPaint().apply {
        this.color = color.toArgb()
        this.textSize = textSizePx
        isAntiAlias = true
    }

    /** 限宽单行居中布局（宽度为布局宽度，字符在宽度内居中） */
    fun layout(text: String, paint: TextPaint, maxWidthPx: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidthPx.coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(1)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
}
