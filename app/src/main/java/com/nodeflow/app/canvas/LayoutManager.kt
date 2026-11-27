package com.nodeflow.app.canvas

import com.nodeflow.app.model.FlowEdge
import com.nodeflow.app.model.FlowNode

/**
 * 自动排版（「整理」按钮，V2）：简化分层布局（Sugiyama 思路）。
 * 1. 分层：无入边节点为第 0 层，其余层 = max(来源层) + 1（迭代松弛，环依赖由迭代上限兜底）；
 * 2. 层内按当前 x 排序（保持相对位置，减少整理跳动）；
 * 3. 自上而下等距排布（层间距/水平间距为固定世界 dp）。
 * 纯函数：仅返回新的节点位置（id 不变），历史记录由 EditorState 负责。
 */
object LayoutManager {

    private const val LAYER_GAP_DP = 80f
    private const val NODE_GAP_DP = 40f

    fun arrange(nodes: List<FlowNode>, edges: List<FlowEdge>): List<FlowNode> {
        if (nodes.size < 2) return nodes
        val ids = nodes.map { it.id }.toSet()
        val validEdges = edges.filter {
            it.sourceId in ids && it.targetId in ids && it.sourceId != it.targetId
        }

        // 分层（迭代松弛，环依赖由迭代上限兜底）
        val level = HashMap<String, Int>()
        nodes.forEach { level[it.id] = 0 }
        val iterations = nodes.size.coerceAtMost(64)
        repeat(iterations) {
            var changed = false
            for (edge in validEdges) {
                val src = level[edge.sourceId] ?: 0
                if ((level[edge.targetId] ?: 0) < src + 1) {
                    level[edge.targetId] = src + 1
                    changed = true
                }
            }
            if (!changed) return@repeat
        }

        // 逐层布局：层内按当前 x 排序，自上而下
        val nodeW = FlowNode.DEFAULT_WIDTH
        val nodeH = FlowNode.DEFAULT_HEIGHT
        val result = mutableListOf<FlowNode>()
        var y = 0f
        byLayer(nodes, level).forEach { layerNodes ->
            val sorted = layerNodes.sortedBy { it.x }
            var x = -((sorted.size - 1) * (nodeW + NODE_GAP_DP)) / 2f
            for (node in sorted) {
                result += node.copy(x = x, y = y)
                x += nodeW + NODE_GAP_DP
            }
            y += nodeH + LAYER_GAP_DP
        }
        return result
    }

    private fun byLayer(
        nodes: List<FlowNode>,
        level: Map<String, Int>,
    ): List<List<FlowNode>> {
        val maxLayer = level.values.maxOrNull() ?: 0
        val layers = List(maxLayer + 1) { mutableListOf<FlowNode>() }
        nodes.forEach { node -> layers[(level[node.id] ?: 0).coerceIn(0, maxLayer)] += node }
        return layers
    }
}
