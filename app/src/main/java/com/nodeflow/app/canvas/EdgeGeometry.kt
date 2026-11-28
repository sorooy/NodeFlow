package com.nodeflow.app.canvas

import androidx.compose.ui.geometry.Offset
import com.nodeflow.app.model.FlowNode
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

/**
 * 连线几何（阶段四）：轴向自适应侧锚 + 三次贝塞尔平滑曲线，全部世界坐标（dp）。
 *
 * 路由规则：水平趋势（|dx| ≥ |dy|）自源/目标节点的左右边中点出线，控制点沿水平轴
 * 延伸 [CONTROL_RATIO] × 轴距；垂直趋势自上下边中点出线、控制点沿垂直轴延伸——
 * 曲线平滑无折角，箭头切线取末端导出方向（P3 − C2），精确对齐节点边缘不穿模。
 * 纯函数无 Compose 绘制依赖，画布 / SVG / 单测共用同一几何。
 */
object EdgeGeometry {

    /** 控制点沿锚出轴的延伸比例（占两中心最大轴距） */
    private const val CONTROL_RATIO = 0.45f

    /** 连线曲线：两端锚点、两个控制点与标签锚点（曲线中点，世界 dp） */
    data class Curve(
        val start: Offset,
        val c1: Offset,
        val c2: Offset,
        val end: Offset,
        val labelCenter: Offset,
    )

    fun compute(source: FlowNode, target: FlowNode): Curve {
        val sc = Offset(source.centerX, source.centerY)
        val tc = Offset(target.centerX, target.centerY)
        val dx = tc.x - sc.x
        val dy = tc.y - sc.y
        val horizontal = abs(dx) >= abs(dy)
        val ext = max(abs(dx), abs(dy)).coerceAtLeast(1f) * CONTROL_RATIO

        val start: Offset
        val end: Offset
        val c1: Offset
        val c2: Offset
        if (horizontal) {
            val sxEdge = if (dx >= 0) source.x + source.width else source.x
            val txEdge = if (dx >= 0) target.x else target.x + target.width
            val dir = if (dx >= 0) 1f else -1f
            start = Offset(sxEdge, sc.y)
            end = Offset(txEdge, tc.y)
            c1 = Offset(start.x + ext * dir, start.y)
            c2 = Offset(end.x - ext * dir, end.y)
        } else {
            val syEdge = if (dy >= 0) source.y + source.height else source.y
            val tyEdge = if (dy >= 0) target.y else target.y + target.height
            val dir = if (dy >= 0) 1f else -1f
            start = Offset(sc.x, syEdge)
            end = Offset(tc.x, tyEdge)
            c1 = Offset(start.x, start.y + ext * dir)
            c2 = Offset(end.x, end.y - ext * dir)
        }
        return Curve(start, c1, c2, end, bezierAt(start, c1, c2, end, 0.5f))
    }

    /** 三次贝塞尔 t 处坐标（de Casteljau） */
    fun bezierAt(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
        val u = 1f - t
        val a = u * u * u
        val b = 3f * u * u * t
        val c = 3f * u * t * t
        val d = t * t * t
        return Offset(
            a * p0.x + b * p1.x + c * p2.x + d * p3.x,
            a * p0.y + b * p1.y + c * p2.y + d * p3.y,
        )
    }

    /** 末端切线方向（箭头指向）：P3 − C2（随曲线平滑过渡，尖端贴合节点边缘） */
    fun endTangent(curve: Curve): Offset =
        Offset(curve.end.x - curve.c2.x, curve.end.y - curve.c2.y)

    /**
     * 命中测试：贝塞尔按 24 段采样成折线，任一段到命中点距离 ≤ toleranceDp（世界 dp）即命中。
     * 标签命中由调用方以标签胶囊矩形另行判定。
     */
    fun hitTest(curve: Curve, worldX: Float, worldY: Float, toleranceDp: Float): Boolean {
        val segments = 24
        var prev = curve.start
        for (i in 1..segments) {
            val p = bezierAt(curve.start, curve.c1, curve.c2, curve.end, i / segments.toFloat())
            if (segmentDistance(worldX, worldY, prev, p) <= toleranceDp) return true
            prev = p
        }
        return false
    }

    private fun segmentDistance(px: Float, py: Float, a: Offset, b: Offset): Float {
        val abx = b.x - a.x
        val aby = b.y - a.y
        val lenSq = abx * abx + aby * aby
        if (lenSq <= 0f) return hypot(px - a.x, py - a.y)
        val t = (((px - a.x) * abx + (py - a.y) * aby) / lenSq).coerceIn(0f, 1f)
        return hypot(a.x + abx * t - px, a.y + aby * t - py)
    }
}
