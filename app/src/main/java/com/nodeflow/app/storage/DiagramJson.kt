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

    /** 图档 id 同时用作私有目录子目录名：仅允许安全字符（UUID / 旧种子 id） */
    private val SAFE_ID = Regex("[A-Za-z0-9_-]{1,64}")
    private const val MAX_NODE_SIZE = 10000f
    private const val MIN_VIEWPORT_SCALE = 0.25f
    private const val MAX_VIEWPORT_SCALE = 4f

    private fun finite(value: Float, fallback: Float): Float =
        if (value.isFinite()) value else fallback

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
        // 图表 id 会作为私有目录下的子目录名：只接受安全字符集（防止损坏/恶意备份路径穿越）
        val diagramId = obj.getString("id").takeIf { SAFE_ID.matches(it) }
            ?: return@runCatching null
        val viewportObj = obj.getJSONObject("viewport")
        val nodes = obj.getJSONArray("nodes").let { arr ->
            (0 until arr.length()).map { i ->
                val n = arr.getJSONObject(i)
                FlowNode(
                    id = n.getString("id"),
                    x = finite(n.getDouble("x").toFloat(), 0f),
                    y = finite(n.getDouble("y").toFloat(), 0f),
                    width = finite(n.getDouble("width").toFloat(), FlowNode.DEFAULT_WIDTH)
                        .coerceIn(1f, MAX_NODE_SIZE),
                    height = finite(n.getDouble("height").toFloat(), FlowNode.DEFAULT_HEIGHT)
                        .coerceIn(1f, MAX_NODE_SIZE),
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
            id = diagramId,
            name = obj.optString("name", ""),
            nodes = nodes,
            edges = edges,
            viewport = ViewportState(
                offsetX = finite(viewportObj.getDouble("offsetX").toFloat(), 0f),
                offsetY = finite(viewportObj.getDouble("offsetY").toFloat(), 0f),
                // 缩放钳制在应用允许的 25%–400%，避免 0/NaN 等损坏值使坐标换算失效
                scale = finite(viewportObj.getDouble("scale").toFloat(), 1f)
                    .coerceIn(MIN_VIEWPORT_SCALE, MAX_VIEWPORT_SCALE),
            ),
            createdAt = obj.optLong("createdAt", 0L),
            updatedAt = obj.optLong("updatedAt", 0L),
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
        // 逐条容错：非法/不安全的 id 条目跳过，不因单条损坏导致整张列表丢失
        (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val f = arr.getJSONObject(i)
                val id = f.getString("id")
                if (!SAFE_ID.matches(id)) return@runCatching null
                SavedFileItem(
                    id = id,
                    name = f.optString("name", ""),
                    createdAt = f.optLong("createdAt", 0L),
                    updatedAt = f.optLong("updatedAt", 0L),
                )
            }.getOrNull()
        }
    }.getOrDefault(emptyList())

    /** 可空字符串字段读取：键缺失或 null 返回 null（旧存档向下兼容） */
    private fun tokenOf(obj: JSONObject, key: String): String? =
        if (obj.has(key) && !obj.isNull(key)) obj.getString(key) else null
}
