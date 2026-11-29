package com.nodeflow.app.storage

import com.nodeflow.app.model.TodoItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 任务待办本地存储：私有目录 `nodeflow_todos.json`（与图档存储同风格，org.json 手写，无第三方依赖）。
 * 格式：{ "version": 1, "items": [ { id, text, done, createdAt } ] }
 * 读取容错：文件缺失/损坏时返回空列表并在下次保存时重建，不静默吞掉写入失败。
 */
class TodoRepository(private val filesDir: File) {

    private val file: File
        get() = File(filesDir, FILE_NAME)

    fun load(): List<TodoItem> {
        val f = file
        if (!f.exists()) return emptyList()
        return runCatching {
            val root = JSONObject(f.readText())
            val array = root.optJSONArray("items") ?: JSONArray()
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val text = obj.optString("text").takeIf { it.isNotBlank() } ?: continue
                    add(
                        TodoItem(
                            id = obj.optString("id"),
                            text = text,
                            done = obj.optBoolean("done", false),
                            createdAt = obj.optLong("createdAt", 0L),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /** 写入全部待办；失败抛出由调用方记录（不静默吞错，RULES §3.2） */
    fun save(items: List<TodoItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("text", item.text)
                    put("done", item.done)
                    put("createdAt", item.createdAt)
                },
            )
        }
        val root = JSONObject().apply {
            put("version", 1)
            put("items", array)
        }
        file.writeText(root.toString())
    }

    private companion object {
        const val FILE_NAME = "nodeflow_todos.json"
    }
}
