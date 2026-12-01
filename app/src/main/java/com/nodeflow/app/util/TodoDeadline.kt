package com.nodeflow.app.util

import com.nodeflow.app.model.TodoItem
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 期限状态（徽章配色用）：无期限 / 已逾期 / 今天 / ≤3 天 / 4–7 天 / 8–30 天 / 更远 */
enum class DeadlineStatus { NONE, OVERDUE, TODAY, SOON, THIS_WEEK, THIS_MONTH, LATER }

/** 倒计时派生数据：日期文本、剩余天数（负数为逾期）与状态 */
data class DeadlineInfo(
    val epochDay: Long?,
    val dateText: String,
    val daysRemaining: Long,
    val status: DeadlineStatus,
)

/**
 * 待办期限倒计时纯逻辑（世界无关、可单测）：
 * 以系统本地日期（年-月-日）与截止日计算剩余天数——>0 剩余、=0 今天、<0 逾期。
 * 未设期限返回 NONE（UI 留空或显示"无期限"，不报错）。
 */
object TodoDeadline {

    /** 临近阈值：≤ 该天数视为 SOON */
    const val SOON_DAYS = 3L

    /** 本周阈值：4–7 天 */
    const val WEEK_DAYS = 7L

    /** 本月阈值：8–30 天 */
    const val MONTH_DAYS = 30L

    fun compute(deadlineEpochDay: Long?, today: LocalDate = LocalDate.now()): DeadlineInfo {
        if (deadlineEpochDay == null) {
            return DeadlineInfo(null, "", 0L, DeadlineStatus.NONE)
        }
        val deadline = LocalDate.ofEpochDay(deadlineEpochDay)
        val days = ChronoUnit.DAYS.between(today, deadline)
        val status = when {
            days < 0L -> DeadlineStatus.OVERDUE
            days == 0L -> DeadlineStatus.TODAY
            days <= SOON_DAYS -> DeadlineStatus.SOON
            days <= WEEK_DAYS -> DeadlineStatus.THIS_WEEK
            days <= MONTH_DAYS -> DeadlineStatus.THIS_MONTH
            else -> DeadlineStatus.LATER
        }
        return DeadlineInfo(deadlineEpochDay, deadline.toString(), days, status)
    }

    /** 解析 yyyy-MM-dd 自定义日期；非法返回 null */
    fun parseDate(text: String): LocalDate? =
        runCatching { LocalDate.parse(text.trim()) }.getOrNull()

    /**
     * 按期限倒计时升序（短 → 长）稳定排序：
     * 有期限在前（未设期限排最后）→ 期限日期升序（逾期负数自然最前）→ 创建时间稳定兜底。
     * 纯函数：只返回新列表，不修改入参与存储顺序。
     */
    fun sortByDeadlineAscending(items: List<TodoItem>): List<TodoItem> =
        items.sortedWith(
            compareBy<TodoItem>(
                { it.deadlineEpochDay == null },
                { it.deadlineEpochDay ?: Long.MAX_VALUE },
                { it.createdAt },
            ),
        )
}
