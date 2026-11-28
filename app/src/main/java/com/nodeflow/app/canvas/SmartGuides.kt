package com.nodeflow.app.canvas

import com.nodeflow.app.model.FlowNode
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * 拖拽智能辅助线（Smart Guides）纯几何计算，全部在世界坐标系（dp）中进行，与缩放无关（架构 §6）。
 *
 * 规则：
 * - 移动节点取「左 / 水平中心 / 右」三条竖直候选线、「上 / 垂直中心 / 下」三条水平候选线，
 *   与画布内其余静止节点的对应线比对；
 * - 任一候选线与参照线距离进入 [SNAP_THRESHOLD_DP] 即输出该轴的轻吸附偏移（x/y 独立判定）；
 * - 吸附生效时生成辅助线段：区间覆盖「移动节点 ∪ 全部对齐节点」的包围盒并向两端各延伸
 *   [EXTEND_DP]（只画相关区间，避免满屏乱线）；
 * - 无 Compose 依赖，纯函数便于单测。
 */
/** 单条辅助线段：axis 为竖直线的世界 x（水平线时为世界 y），start/end 为线段两端坐标 */
data class GuideLine(val axis: Float, val start: Float, val end: Float)

/** 辅助线覆盖层（世界坐标）：拖拽过程中的瞬态 UI 状态，不入 Diagram/历史/导出 */
data class GuideOverlay(
    val vertical: List<GuideLine> = emptyList(),
    val horizontal: List<GuideLine> = emptyList(),
) {
    val isEmpty: Boolean get() = vertical.isEmpty() && horizontal.isEmpty()
}

/** 吸附结果：x/y 各自独立的偏移量（0 表示该轴未吸附）+ 吸附后的辅助线覆盖层 */
data class SnapResult(
    val snapDx: Float = 0f,
    val snapDy: Float = 0f,
    val overlay: GuideOverlay = GuideOverlay(),
)

object SmartGuides {

    /** 轻吸附阈值（世界 dp）：候选线与参照线距离进入该值即吸附，越出即平滑脱离 */
    const val SNAP_THRESHOLD_DP = 6f

    /** 吸附生效后判定「同一条线」的容差（收集全部对齐节点用，世界 dp） */
    private const val MATCH_EPSILON_DP = 0.5f

    /** 辅助线段两端向外延伸量（世界 dp） */
    private const val EXTEND_DP = 24f

    /**
     * 计算吸附与辅助线。
     * @param candidateX/Y 未吸附时的候选位置（拖拽起点 + 累计原始位移，世界 dp）
     * @param width/height 移动节点尺寸（世界 dp）
     * @param others 其余静止节点（调用方排除被拖节点自身）
     */
    fun compute(
        candidateX: Float,
        candidateY: Float,
        width: Float,
        height: Float,
        others: List<FlowNode>,
    ): SnapResult {
        val movingX = floatArrayOf(candidateX, candidateX + width / 2f, candidateX + width)
        val movingY = floatArrayOf(candidateY, candidateY + height / 2f, candidateY + height)

        var bestXDiff = Float.MAX_VALUE
        var bestXAxis = 0f
        var bestYDiff = Float.MAX_VALUE
        var bestYAxis = 0f

        for (n in others) {
            // 竖直候选线 × 参照节点的左/中/右
            val refX0 = n.x
            val refX1 = n.x + n.width / 2f
            val refX2 = n.x + n.width
            for (ml in movingX) {
                var d = refX0 - ml
                if (abs(d) <= SNAP_THRESHOLD_DP && abs(d) < abs(bestXDiff)) { bestXDiff = d; bestXAxis = refX0 }
                d = refX1 - ml
                if (abs(d) <= SNAP_THRESHOLD_DP && abs(d) < abs(bestXDiff)) { bestXDiff = d; bestXAxis = refX1 }
                d = refX2 - ml
                if (abs(d) <= SNAP_THRESHOLD_DP && abs(d) < abs(bestXDiff)) { bestXDiff = d; bestXAxis = refX2 }
            }
            // 水平候选线 × 参照节点的上/中/下
            val refY0 = n.y
            val refY1 = n.y + n.height / 2f
            val refY2 = n.y + n.height
            for (ml in movingY) {
                var d = refY0 - ml
                if (abs(d) <= SNAP_THRESHOLD_DP && abs(d) < abs(bestYDiff)) { bestYDiff = d; bestYAxis = refY0 }
                d = refY1 - ml
                if (abs(d) <= SNAP_THRESHOLD_DP && abs(d) < abs(bestYDiff)) { bestYDiff = d; bestYAxis = refY1 }
                d = refY2 - ml
                if (abs(d) <= SNAP_THRESHOLD_DP && abs(d) < abs(bestYDiff)) { bestYDiff = d; bestYAxis = refY2 }
            }
        }

        val xSnapped = bestXDiff != Float.MAX_VALUE
        val ySnapped = bestYDiff != Float.MAX_VALUE

        // 竖直辅助线：吸附轴上所有对齐节点 ∪ 移动节点的包围盒，两端延伸
        val vertical = if (xSnapped) {
            var top = candidateY
            var bottom = candidateY + height
            for (n in others) {
                val hit = abs(n.x - bestXAxis) <= MATCH_EPSILON_DP ||
                    abs(n.x + n.width / 2f - bestXAxis) <= MATCH_EPSILON_DP ||
                    abs(n.x + n.width - bestXAxis) <= MATCH_EPSILON_DP
                if (hit) {
                    top = min(top, n.y)
                    bottom = max(bottom, n.y + n.height)
                }
            }
            listOf(GuideLine(bestXAxis, top - EXTEND_DP, bottom + EXTEND_DP))
        } else {
            emptyList()
        }

        // 水平辅助线：同上，轴为世界 y，线段沿 x 展开
        val horizontal = if (ySnapped) {
            var left = candidateX
            var right = candidateX + width
            for (n in others) {
                val hit = abs(n.y - bestYAxis) <= MATCH_EPSILON_DP ||
                    abs(n.y + n.height / 2f - bestYAxis) <= MATCH_EPSILON_DP ||
                    abs(n.y + n.height - bestYAxis) <= MATCH_EPSILON_DP
                if (hit) {
                    left = min(left, n.x)
                    right = max(right, n.x + n.width)
                }
            }
            listOf(GuideLine(bestYAxis, left - EXTEND_DP, right + EXTEND_DP))
        } else {
            emptyList()
        }

        return SnapResult(
            snapDx = if (xSnapped) bestXDiff else 0f,
            snapDy = if (ySnapped) bestYDiff else 0f,
            overlay = GuideOverlay(vertical, horizontal),
        )
    }
}
