package com.nodeflow.app.storage

import com.nodeflow.app.model.PlanStep
import com.nodeflow.app.model.TodoItem
import org.json.JSONArray
import org.json.JSONObject

/**
 * 待办 JSON 编解码（version 2 写、v1 读兼容）：
 * 本地存储（TodoRepository）与跨设备备份（BackupRepository）共用，避免两套格式漂移。
 */
internal object TodoJson {

    fun encode(items: List<TodoItem>): JSONArray {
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
}
