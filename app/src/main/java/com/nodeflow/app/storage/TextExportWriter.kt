package com.nodeflow.app.storage

import android.content.Context
import android.net.Uri

/**
 * 文本类导出写入（SVG/JSON 共用）：SAF Uri 由系统授权后写入
 * （storage 封装层，RULES §2.2；PNG 写入见 PngExportWriter）。
 */
object TextExportWriter {

    fun write(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri, "wt")?.use { output ->
            output.write(content.toByteArray(Charsets.UTF_8))
        } ?: error("无法打开导出输出流")
    }
}
