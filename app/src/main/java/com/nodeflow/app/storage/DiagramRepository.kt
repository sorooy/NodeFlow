package com.nodeflow.app.storage

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.nodeflow.app.model.Diagram
import com.nodeflow.app.model.SavedFileItem
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * 私有目录存储封装（架构 §1/§5.1）：
 * filesDir/nodeflow_diagrams/
 * ├── index.json          # SavedFileItem 列表
 * └── <uuid>/
 *     ├── diagram.json
 *     └── thumb.png       # 保存成功后生成（512px 上限）
 *
 * 只碰磁盘、不持有编辑状态（RULES §2.2 / 架构 §6）；
 * 写入为临时文件 + 重命名的原子方式，失败返回 Result.failure 由上层提示。
 */
class DiagramRepository(private val baseDir: File) {

    private val dir: File = File(baseDir, "nodeflow_diagrams").apply { if (!exists()) mkdirs() }
    private val indexFile: File = File(dir, "index.json")

    /** 已保存文件列表（按更新时间倒序） */
    fun list(): List<SavedFileItem> =
        DiagramJson.parseIndex(if (indexFile.exists()) indexFile.readText() else "{}")
            .sortedByDescending { it.updatedAt }

    /** 保存图档并更新索引 */
    fun save(diagram: Diagram): Result<Unit> = runCatching {
        val fileDir = File(dir, diagram.id).apply { if (!exists()) mkdirs() }
        writeAtomic(File(fileDir, "diagram.json"), DiagramJson.diagramToJson(diagram).toString())
        val items = list().filterNot { it.id == diagram.id } +
            SavedFileItem(diagram.id, diagram.name, diagram.createdAt, diagram.updatedAt)
        writeAtomic(indexFile, DiagramJson.indexToJson(items).toString())
    }

    /** 读取单个图档；文件缺失或损坏返回 null（上层提示，不静默吞错） */
    fun load(id: String): Diagram? =
        diagramFile(id).takeIf { it.exists() }?.let { DiagramJson.parseDiagram(it.readText()) }

    /** 保存缩略图（失败不影响主数据，列表回退占位显示） */
    fun saveThumbnail(id: String, bitmap: ImageBitmap): Result<Unit> = runCatching {
        val bytes = ByteArrayOutputStream().use { out ->
            bitmap.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        }
        File(dir, id).apply { if (!exists()) mkdirs() }
        writeAtomicBytes(thumbnailFile(id), bytes)
    }

    /** 直接写入缩略图字节（备份导入复用）；仅接受有效 PNG，失败不影响主数据 */
    fun saveThumbnailBytes(id: String, bytes: ByteArray): Result<Unit> = runCatching {
        require(isPng(bytes)) { "invalid thumbnail" }
        File(dir, id).apply { if (!exists()) mkdirs() }
        writeAtomicBytes(thumbnailFile(id), bytes)
    }

    private fun isPng(bytes: ByteArray): Boolean =
        bytes.size > 8 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte()

    /** 读取缩略图原始字节（备份导出复用）；不存在返回 null */
    fun readThumbnailBytes(id: String): ByteArray? =
        thumbnailFile(id).takeIf { it.exists() }?.readBytes()

    /** 读取缩略图；不存在返回 null */
    fun loadThumbnail(id: String): ImageBitmap? =
        thumbnailFile(id).takeIf { it.exists() }
            ?.let { BitmapFactory.decodeFile(it.absolutePath)?.asImageBitmap() }

    /** 重命名：更新 diagram.json 内名称并同步索引 */
    fun rename(id: String, newName: String): Result<Unit> = runCatching {
        val file = diagramFile(id)
        val diagram = DiagramJson.parseDiagram(file.takeIf { it.exists() }?.readText() ?: "")
            ?: error("图档文件缺失或损坏")
        writeAtomic(file, DiagramJson.diagramToJson(diagram.copy(name = newName)).toString())
        val items = list().map { if (it.id == id) it.copy(name = newName) else it }
        writeAtomic(indexFile, DiagramJson.indexToJson(items).toString())
    }

    /** 删除图档目录与索引条目（含缩略图，二次确认由 UI 层负责） */
    fun delete(id: String): Result<Unit> = runCatching {
        File(dir, id).deleteRecursively()
        val items = list().filterNot { it.id == id }
        writeAtomic(indexFile, DiagramJson.indexToJson(items).toString())
    }

    private fun diagramFile(id: String): File = File(File(dir, id), "diagram.json")
    private fun thumbnailFile(id: String): File = File(File(dir, id), "thumb.png")

    private fun writeAtomic(target: File, content: String) = writeAtomicBytes(target, content.toByteArray())

    private fun writeAtomicBytes(target: File, bytes: ByteArray) {
        val tmp = File(target.parentFile, target.name + ".tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(target)) {
            // 重命名失败（如跨卷）时退回直接写入，临时文件清理
            target.writeBytes(bytes)
            tmp.delete()
        }
    }
}
