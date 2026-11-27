package com.nodeflow.app.canvas

import androidx.compose.ui.geometry.Offset
import com.nodeflow.app.model.FlowNode
import com.nodeflow.app.model.NodeShape
import kotlin.math.abs
import kotlin.math.min

/**
 * 连线锚点自动路由（架构 §3）：锚点不落盘，
 * 绘制/命中时按节点边界朝对方中心方向实时计算，节点移动时连线自动跟随。
 * 全部在世界坐标（dp）空间计算。
 */
object EdgeRouting {

    /** 从节点边界出发、朝 towards（世界坐标）方向的边界交点 */
    fun anchorPoint(node: FlowNode, towards: Offset): Offset {
        val cx = node.centerX
        val cy = node.centerY
        val dx = towards.x - cx
        val dy = towards.y - cy
        if (dx == 0f && dy == 0f) return Offset(cx, cy)
        return when (node.shape) {
            NodeShape.DIAMOND -> {
                // 菱形边界：|px-cx|/(w/2) + |py-cy|/(h/2) = 1
                val t = 0.5f / (abs(dx) / node.width + abs(dy) / node.height)
                Offset(cx + dx * t, cy + dy * t)
            }
            else -> {
                // 矩形/圆角矩形/胶囊边界：取与垂直边交点的较小参数
                // （胶囊端部圆弧对锚点影响极小，近似用矩形边界公式，线端略入圆角内）
                val halfW = node.width / 2f
                val halfH = node.height / 2f
                val t = min(
                    if (dx != 0f) halfW / abs(dx) else Float.MAX_VALUE,
                    if (dy != 0f) halfH / abs(dy) else Float.MAX_VALUE,
                )
                Offset(cx + dx * t, cy + dy * t)
            }
        }
    }
}
