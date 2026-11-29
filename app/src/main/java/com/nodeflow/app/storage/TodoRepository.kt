package com.nodeflow.app.storage

import com.nodeflow.app.model.PlanStep
import com.nodeflow.app.model.TodoItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 任务待办本地存储：私有目录 `nodeflow_todos.json`（org.json 手写，无第三方依赖）。
 *
 * 写入 version 2：`{ version:2, items:[{ id, title, deadlineEpochDay?, planSteps:[{id,text,isDone}], method?, done, createdAt }] }`
 * 读取兼容 version 1（旧版只有 text 字段）：title 缺省回退读取 text、其余字段缺省为空——
 * 升级后原有条目零丢失，首次保存自动升级为 v2。
 * 读取容错：文件缺失/损坏返回空列表；写入失败抛出由调用方记录（不静默吞错，RULES §3.2）。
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
                    // v2 读 title，v1 回退 text
                    val title = obj.optString("title").ifBlank { obj.optString("text") }
                        .takeIf { it.isNotBlank() } ?: continue
                    val deadline = if (obj.has("deadlineEpochDay") && !obj.isNull("deadlineEpochDay")) {
                        obj.optLong("deadlineEpochDay")
                    } else {
                        null
                    }
                    val steps = buildList {
                        val stepsArray = obj.optJSONArray("planSteps") ?: JSONArray()
                        for (s in 0 until stepsArray.length()) {
                            val stepObj = stepsArray.optJSONObject(s) ?: continue
                            val text = stepObj.optString("text").takeIf { it.isNotBlank() } ?: continue
                            add(
                                PlanStep(
                                    id = stepObj.optString("id"),
                                    text = text,
                                    isDone = stepObj.optBoolean("isDone", false),
                                ),
                            )
                        }
                    }
                    add(
                        TodoItem(
                            id = obj.optString("id"),
                            title = title,
                            deadlineEpochDay = deadline,
                            planSteps = steps,
                            method = obj.optString("method").takeIf { it.isNotBlank() },
                            done = obj.optBoolean("done", false),
                            createdAt = obj.optLong("createdAt", 0L),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /** 写入全部待办（version 2）；失败抛出由调用方记录 */
    fun save(items: List<TodoItem>) {
        val array = JSONArray()
        items.forEach { item ->
            val steps = JSONArray()
            item.planSteps.forEach { step ->
                steps.put(
                    JSONObject().apply {
                        put("id", step.id)
                        put("text", step.text)
                        put("isDone", step.isDone)
                    },
                )
            }
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    if (item.deadlineEpochDay != null) put("deadlineEpochDay", item.deadlineEpochDay)
                    put("planSteps", steps)
                    item.method?.let { put("method", it) }
                    put("done", item.done)
                    put("createdAt", item.createdAt)
                },
            )
        }
        val root = JSONObject().apply {
            put("version", 2)
            put("items", array)
        }
        file.writeText(root.toString())
    }

    private companion object {
        const val FILE_NAME = "nodeflow_todos.json"
    }
}
