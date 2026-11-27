package com.nodeflow.app.storage

import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap

/**
 * PNG 导出写入：SAF（ACTION_CREATE_DOCUMENT）返回的 Uri 由系统授权，
 * 这里只负责把已渲染的位图编码写入（storage 封装层，RULES §2.2）。
 */
object PngExportWriter {

    fun write(context: Context, uri: Uri, bitmap: ImageBitmap): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri, "wt")?.use { output ->
            bitmap.asAndroidBitmap().compress(
                android.graphics.Bitmap.CompressFormat.PNG,
                100,
                output,
            )
        } ?: error("无法打开导出输出流")
    }
}
