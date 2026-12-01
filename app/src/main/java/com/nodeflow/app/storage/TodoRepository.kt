package com.nodeflow.app.storage

import com.nodeflow.app.model.TodoItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 任务待办本地存储：私有目录 `nodeflow_todos.json`（org.json 手写，无第三方依赖）。
 *
 * 写入 version 2（精简结构）：`{ version:2, items:[{ id, title, deadlineEpochDay?, method?, done, createdAt }] }`
 * 旧数据若含 `planSteps` 字段读取时安全忽略，目标/期限/方法/完成状态保留。
 * 读取兼容 version 1（旧版只有 text 字段）：title 缺省回退读取 text、其余字段缺省为空——
 * 升级后原有条目零丢失，首次保存自动升级为 v2。
 * 读取容错：文件缺失/损坏返回空列表；写入失败抛出由调用方记录（不静默吞错，RULES §3.2）。
 * 条目编解码由 [TodoJson] 统一提供（备份复用同一套格式）。
 */
class TodoRepository(private val filesDir: File) {

    private val file: File
        get() = File(filesDir, FILE_NAME)

    fun load(): List<TodoItem> {
        val f = file
        if (!f.exists()) return emptyList()
        return runCatching {
            val root = JSONObject(f.readText())
            TodoJson.decode(root.optJSONArray("items") ?: JSONArray())
        }.getOrDefault(emptyList())
    }

    /** 写入全部待办（version 2）；失败抛出由调用方记录 */
    fun save(items: List<TodoItem>) {
        val root = JSONObject().apply {
            put("version", 2)
            put("items", TodoJson.encode(items))
        }
        file.writeText(root.toString())
    }

    private companion object {
        const val FILE_NAME = "nodeflow_todos.json"
    }
}
