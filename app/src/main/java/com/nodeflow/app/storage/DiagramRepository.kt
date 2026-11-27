package com.nodeflow.app.storage

import com.nodeflow.app.model.Diagram
import com.nodeflow.app.model.SavedFileItem
import java.io.File

/**
 * 私有目录存储封装（架构 §1/§5.1）：
 * filesDir/nodeflow_diagrams/
 * ├── index.json          # SavedFileItem 列表
 * └── <uuid>/diagram.json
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

    private fun writeAtomic(target: File, content: String) {
        val tmp = File(target.parentFile, target.name + ".tmp")
        tmp.writeText(content)
        if (!tmp.renameTo(target)) {
            // 重命名失败（如跨卷）时退回直接写入，临时文件清理
            target.writeText(content)
            tmp.delete()
        }
    }
}
