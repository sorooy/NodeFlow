package com.nodeflow.app.storage

import com.nodeflow.app.model.TodoItem
import org.json.JSONArray
import org.json.JSONObject

/**
 * 待办 JSON 编解码（version 2）：本地存储（TodoRepository）与跨设备备份（BackupRepository）共用。
 * 阶段五精简后不再写入 `planSteps`；读取旧数据时该字段被安全忽略，
 * 旧条目中的目标 / 期限 / 方法 / 完成状态完整保留。
 */
internal object TodoJson {

    fun encode(items: List<TodoItem>): JSONArray {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    if (item.deadlineEpochDay != null) put("deadlineEpochDay", item.deadlineEpochDay)
                    item.method?.let { put("method", it) }
                    put("done", item.done)
                    put("createdAt", item.createdAt)
                },
            )
        }
        return array
    }

    fun decode(array: JSONArray): List<TodoItem> = buildList {
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            // v2 读 title，v1 回退 text
            val title = obj.optString("title").ifBlank { obj.optString("text") }
                .takeIf { it.isNotBlank() } ?: continue
            val deadline = if (obj.has("deadlineEpochDay") && !obj.isNull("deadlineEpochDay")) {
                obj.optLong("deadlineEpochDay")
            } else {
                null
            }
            add(
                TodoItem(
                    id = obj.optString("id"),
                    title = title,
                    deadlineEpochDay = deadline,
                    method = obj.optString("method").takeIf { it.isNotBlank() },
                    done = obj.optBoolean("done", false),
                    createdAt = obj.optLong("createdAt", 0L),
                ),
            )
        }
    }
}
