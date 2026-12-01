package com.nodeflow.app.storage

import android.util.Base64
import com.nodeflow.app.model.Diagram
import com.nodeflow.app.model.SavedFileItem
import com.nodeflow.app.model.TodoItem
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 备份中的单个图表：索引元数据 + 完整图档数据 + 缩略图（可选） */
data class BackupDiagram(
    val item: SavedFileItem,
    val data: Diagram,
    val thumbnail: ByteArray?,
)

/** 备份载荷：全部图表 + 全部待办 + 导出时间 */
data class BackupPayload(
    val diagrams: List<BackupDiagram>,
    val todos: List<TodoItem>,
    val exportedAt: Long,
)

/**
 * 跨设备备份的 JSON 编解码（离线、无第三方依赖）：
 * `{ format:"nodeflow-backup", version:1, exportedAt, diagrams:[{item,data,thumbnail(base64)}], todos:[...] }`
 *
 * 解析严格校验 format/version 与每个图档；任一图档损坏返回 null（导入整体中止，不落盘）。
 * 缩略图解码失败不视为致命（导入时按节点数据重建）。
 */
object BackupRepository {

    const val FORMAT = "nodeflow-backup"
    const val VERSION = 1

    /** 备份文件名：nodeflow-backup-yyyyMMdd-HHmm.json（本地时间） */
    fun fileName(now: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(now))
        return "nodeflow-backup-$stamp.json"
    }

    fun encode(payload: BackupPayload): String {
        val diagrams = JSONArray()
        payload.diagrams.forEach { entry ->
            diagrams.put(
                JSONObject().apply {
                    put(
                        "item",
                        JSONObject().apply {
                            put("id", entry.item.id)
                            put("name", entry.item.name)
                            put("createdAt", entry.item.createdAt)
                            put("updatedAt", entry.item.updatedAt)
                        },
                    )
                    put("data", DiagramJson.diagramToJson(entry.data))
                    put(
                        "thumbnail",
                        entry.thumbnail?.let { Base64.encodeToString(it, Base64.NO_WRAP) }
                            ?: JSONObject.NULL,
                    )
                },
            )
        }
        return JSONObject().apply {
            put("format", FORMAT)
            put("version", VERSION)
            put("exportedAt", payload.exportedAt)
            put("diagrams", diagrams)
            put("todos", TodoJson.encode(payload.todos))
        }.toString()
    }

    /** 解析并校验备份；格式/版本不符或任一图档损坏返回 null */
    fun parse(text: String): BackupPayload? = runCatching {
        val root = JSONObject(text)
        if (root.optString("format") != FORMAT) return@runCatching null
        val version = root.optInt("version", -1)
        if (version < 1 || version > VERSION) return@runCatching null

        val array = root.optJSONArray("diagrams") ?: JSONArray()
        val diagrams = buildList {
            for (i in 0 until array.length()) {
                val entry = array.optJSONObject(i) ?: return@runCatching null
                val dataObj = entry.optJSONObject("data") ?: return@runCatching null
                val data = DiagramJson.parseDiagram(dataObj.toString()) ?: return@runCatching null
                val itemObj = entry.optJSONObject("item")
                val item = SavedFileItem(
                    id = itemObj?.optString("id")?.takeIf { it.isNotBlank() } ?: data.id,
                    name = itemObj?.optString("name")?.takeIf { it.isNotBlank() } ?: data.name,
                    createdAt = itemObj?.optLong("createdAt", data.createdAt) ?: data.createdAt,
                    updatedAt = itemObj?.optLong("updatedAt", data.updatedAt) ?: data.updatedAt,
                )
                val thumbnail = entry.optString("thumbnail")
                    .takeIf { it.isNotBlank() && it != "null" }
                    ?.let(::decodeThumbnail)
                add(BackupDiagram(item, data, thumbnail))
            }
        }
        val todos = TodoJson.decode(root.optJSONArray("todos") ?: JSONArray())
        BackupPayload(
            diagrams = diagrams,
            todos = todos,
            exportedAt = root.optLong("exportedAt", 0L),
        )
    }.getOrNull()

    /** 仅接受具备 PNG 文件头的缩略图（损坏/伪造数据按缺失处理，导入时按节点重建） */
    private fun decodeThumbnail(raw: String): ByteArray? {
        val bytes = runCatching { Base64.decode(raw, Base64.DEFAULT) }.getOrNull() ?: return null
        val isPng = bytes.size > 8 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte()
        return bytes.takeIf { isPng }
    }
}
