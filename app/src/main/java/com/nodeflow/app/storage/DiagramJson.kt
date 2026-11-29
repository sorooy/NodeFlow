package com.nodeflow.app.storage

import com.nodeflow.app.model.Diagram
import com.nodeflow.app.model.FlowEdge
import com.nodeflow.app.model.FlowNode
import com.nodeflow.app.model.NodeShape
import com.nodeflow.app.model.SavedFileItem
import com.nodeflow.app.model.TextAlignment
import com.nodeflow.app.model.ViewportState
import org.json.JSONArray
import org.json.JSONObject

/**
 * 图档与索引的 JSON 序列化（org.json，架构 §4 依赖边界 / §5.3 格式）。
 * 解析失败返回 null / 空列表，由上层给出明确提示，不静默吞错（RULES §3.2）。
 */
object DiagramJson {

    private const val VERSION = 1

    fun diagramToJson(diagram: Diagram): JSONObject = JSONObject().apply {
        put("version", VERSION)
        put("id", diagram.id)
        put("name", diagram.name)
        put("createdAt", diagram.createdAt)
        put("updatedAt", diagram.updatedAt)
        put(
            "viewport",
            JSONObject().apply {
                put("offsetX", diagram.viewport.offsetX.toDouble())
                put("offsetY", diagram.viewport.offsetY.toDouble())
                put("scale", diagram.viewport.scale.toDouble())
            },
        )
        put(
            "nodes",
            JSONArray().apply {
                diagram.nodes.forEach { node ->
                    put(
                        JSONObject().apply {
                            put("id", node.id)
                            put("x", node.x.toDouble())
                            put("y", node.y.toDouble())
                            put("width", node.width.toDouble())
                            put("height", node.height.toDouble())
                            put("text", node.text)
                            put("shape", node.shape.name)
                            // 颜色以语义 Token 名存储（null = 主题默认，架构 §3/§5.2）
                            put("borderColorToken", node.borderColorToken ?: JSONObject.NULL)
                            put("textColorToken", node.textColorToken ?: JSONObject.NULL)
                            put("fillColorToken", node.fillColorToken ?: JSONObject.NULL)
                            // 文本对齐（阶段四）：旧版缺失时解析为 CENTER（DiagramJson.parse）
                            put("textAlign", node.textAlignment.name)
                        },
                    )
                }
            },
        )
        put(
            "edges",
            JSONArray().apply {
                diagram.edges.forEach { edge ->
                    put(
                        JSONObject().apply {
                            put("id", edge.id)
                            put("sourceId", edge.sourceId)
                            put("targetId", edge.targetId)
                            put("label", edge.label ?: JSONObject.NULL)
                        },
                    )
                }
            },
        )
    }

    fun parseDiagram(text: String): Diagram? = runCatching {
        val obj = JSONObject(text)
        val viewportObj = obj.getJSONObject("viewport")
        val nodes = obj.getJSONArray("nodes").let { arr ->
            (0 until arr.length()).map { i ->
                val n = arr.getJSONObject(i)
                FlowNode(
                    id = n.getString("id"),
                    x = n.getDouble("x").toFloat(),
                    y = n.getDouble("y").toFloat(),
                    width = n.getDouble("width").toFloat(),
                    height = n.getDouble("height").toFloat(),
                    text = n.optString("text", ""),
                    shape = runCatching { NodeShape.valueOf(n.getString("shape")) }
                        .getOrDefault(NodeShape.ROUNDED_RECTANGLE),
                    // 向下兼容：缺新字段 → null（主题默认）；旧版仅 colorToken → 映射到边框
                    borderColorToken = tokenOf(n, "borderColorToken") ?: tokenOf(n, "colorToken"),
                    textColorToken = tokenOf(n, "textColorToken"),
                    fillColorToken = tokenOf(n, "fillColorToken"),
                    // 文本对齐：旧图档缺字段/非法值 → 居中（严格向下兼容）
                    textAlignment = runCatching { TextAlignment.valueOf(n.optString("textAlign", "")) }
                        .getOrDefault(TextAlignment.CENTER),
                )
            }
        }
        val edges = obj.getJSONArray("edges").let { arr ->
            (0 until arr.length()).map { i ->
                val e = arr.getJSONObject(i)
                FlowEdge(
                    id = e.getString("id"),
                    sourceId = e.getString("sourceId"),
                    targetId = e.getString("targetId"),
                    label = if (e.isNull("label")) null else e.optString("label"),
                )
            }
        }
        Diagram(
            id = obj.getString("id"),
            name = obj.optString("name", ""),
            nodes = nodes,
            edges = edges,
            viewport = ViewportState(
                offsetX = viewportObj.getDouble("offsetX").toFloat(),
                offsetY = viewportObj.getDouble("offsetY").toFloat(),
                scale = viewportObj.getDouble("scale").toFloat(),
            ),
            createdAt = obj.getLong("createdAt"),
            updatedAt = obj.getLong("updatedAt"),
        )
    }.getOrNull()

    fun indexToJson(items: List<SavedFileItem>): JSONObject = JSONObject().apply {
        put("version", VERSION)
        put(
            "files",
            JSONArray().apply {
                items.forEach { item ->
                    put(
                        JSONObject().apply {
                            put("id", item.id)
                            put("name", item.name)
                            put("createdAt", item.createdAt)
                            put("updatedAt", item.updatedAt)
                        },
                    )
                }
            },
        )
    }

    fun parseIndex(text: String): List<SavedFileItem> = runCatching {
        val obj = JSONObject(text)
        val arr = obj.getJSONArray("files")
        (0 until arr.length()).map { i ->
            val f = arr.getJSONObject(i)
            SavedFileItem(
                id = f.getString("id"),
                name = f.optString("name", ""),
                createdAt = f.getLong("createdAt"),
                updatedAt = f.getLong("updatedAt"),
            )
        }
    }.getOrDefault(emptyList())

    /** 可空字符串字段读取：键缺失或 null 返回 null（旧存档向下兼容） */
    private fun tokenOf(obj: JSONObject, key: String): String? =
        if (obj.has(key) && !obj.isNull(key)) obj.getString(key) else null
}
