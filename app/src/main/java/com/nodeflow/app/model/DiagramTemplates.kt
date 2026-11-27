package com.nodeflow.app.model

import java.util.UUID

/**
 * 预设流程图模板（V2「模板」按钮）：相对坐标以世界原点为中心定义，
 * 载入时由 EditorState 重置视口使模板居中，节点/连线 id 全部重新生成。
 * 标签文案由 UI 层按语言映射（ui/AppStrings）。
 */
object DiagramTemplates {

    enum class Kind { BLANK, BASIC, APPROVAL }

    data class Template(
        val kind: Kind,
        val nodes: List<FlowNode>,
        val edges: List<FlowEdge>,
    )

    fun all(): List<Template> {
        val basicNodes = basicNodes()
        val approvalNodes = approvalNodes()
        return listOf(
            Template(Kind.BLANK, emptyList(), emptyList()),
            Template(Kind.BASIC, basicNodes, basicEdges(basicNodes)),
            Template(Kind.APPROVAL, approvalNodes, approvalEdges(approvalNodes)),
        )
    }

    private fun node(text: String, x: Float, y: Float, shape: NodeShape): FlowNode = FlowNode(
        id = UUID.randomUUID().toString(),
        x = x - FlowNode.DEFAULT_WIDTH / 2f,
        y = y - FlowNode.DEFAULT_HEIGHT / 2f,
        text = text,
        shape = shape,
    )

    private fun edge(source: FlowNode, target: FlowNode, label: String? = null): FlowEdge = FlowEdge(
        id = UUID.randomUUID().toString(),
        sourceId = source.id,
        targetId = target.id,
        label = label,
    )

    /** 基础流程：开始 → 处理 → 判断 →(是/否)→ 两个结果 */
    private fun basicNodes(): List<FlowNode> = listOf(
        node("Start", 0f, -240f, NodeShape.PILL),
        node("Process", 0f, -120f, NodeShape.ROUNDED_RECTANGLE),
        node("Decision", 0f, 0f, NodeShape.DIAMOND),
        node("Result A", -180f, 120f, NodeShape.ROUNDED_RECTANGLE),
        node("Result B", 180f, 120f, NodeShape.ROUNDED_RECTANGLE),
    )

    private fun basicEdges(nodes: List<FlowNode>): List<FlowEdge> = listOf(
        edge(nodes[0], nodes[1]),
        edge(nodes[1], nodes[2]),
        edge(nodes[2], nodes[3], "Yes"),
        edge(nodes[2], nodes[4], "No"),
    )

    /** 审批流：提交 → 初审 → 复审 → 归档，复审可驳回至提交 */
    private fun approvalNodes(): List<FlowNode> = listOf(
        node("Submit", 0f, -180f, NodeShape.PILL),
        node("Review 1", 0f, -60f, NodeShape.ROUNDED_RECTANGLE),
        node("Review 2", 0f, 60f, NodeShape.ROUNDED_RECTANGLE),
        node("Archive", 0f, 180f, NodeShape.ROUNDED_RECTANGLE),
    )

    private fun approvalEdges(nodes: List<FlowNode>): List<FlowEdge> = listOf(
        edge(nodes[0], nodes[1]),
        edge(nodes[1], nodes[2]),
        edge(nodes[2], nodes[3], "Pass"),
        edge(nodes[2], nodes[0], "Reject"),
    )
}
