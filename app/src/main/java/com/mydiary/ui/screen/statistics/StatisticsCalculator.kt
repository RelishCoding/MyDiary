package com.mydiary.ui.screen.statistics

import com.mydiary.data.db.DateCountRow
import com.mydiary.data.db.DiaryContentRow
import com.mydiary.data.db.FieldCountRow
import com.mydiary.data.db.TagCountRow
import com.mydiary.util.DateUtils
import java.time.LocalDate

/**
 * 统计页用到的纯计算逻辑，与 Android / Room 无关，ViewModel 只负责取数与组装状态。
 * 抽出来是为了能在 app/src/test 里直接覆盖这些算法。
 *
 * P3-2 之后，聚合（GROUP BY / COUNT / TRIM / DISTINCT）已经下推到 DAO 的 SQL 里，
 * 这里只剩排序、口径解释，以及必须逐字符遍历的字数统计。
 *
 * 涉及「今天」的函数都把当天作为参数传入（默认取系统日期），测试才能给出确定的期望值。
 */
internal object StatisticsCalculator {

    /**
     * 心情 / 天气分布的排序：数量从多到少；数量相同时内置取值按 [builtIn] 的原有顺序，
     * 其余按字典序，保证顺序稳定。
     *
     * 聚合与空白过滤已经在 SQL 里做完（见 `DiaryDao.countMoodsInRange`），这里只排序、
     * 不重新计数——重新聚合会把 SQL 区分开的取值合并掉。
     */
    fun sortFieldCounts(rows: List<FieldCountRow>, builtIn: List<String>): Map<String, Int> {
        val builtInOrder = builtIn.withIndex().associate { it.value to it.index }
        return rows
            .sortedWith(
                compareByDescending<FieldCountRow> { it.count }
                    .thenBy { builtInOrder[it.value] ?: Int.MAX_VALUE }
                    .thenBy { it.value }
            )
            .associate { it.value to it.count }
    }

    /** 标签分布排序：篇数从多到少，篇数相同按名称 */
    fun sortTagCounts(rows: List<TagCountRow>): List<TagStat> =
        rows
            .map { TagStat(id = it.id, name = it.name, color = it.color, count = it.count) }
            .sortedWith(compareByDescending<TagStat> { it.count }.thenBy { it.name })

    /** 口径：只算正文，不含标题；空白字符（空格、换行、全角空格）不计入；平均值向下取整 */
    fun computeWordStats(rows: List<DiaryContentRow>): WordStats {
        if (rows.isEmpty()) return WordStats()
        var total = 0
        var longest = 0
        var longestDate: String? = null
        rows.forEach { row ->
            val chars = countChars(row.content)
            total += chars
            if (chars > longest) {
                longest = chars
                longestDate = row.date
            }
        }
        return WordStats(
            totalChars = total,
            averageChars = total / rows.size,
            longestChars = longest,
            longestDate = longestDate
        )
    }

    /**
     * 连续写作统计。[dates] 是 SQL 去重后的日期列（不含回收站）。
     *
     * 非法日期直接丢弃；未来日期的日记（编辑页允许提前写）不参与计算，否则最长连续会被虚高。
     * 当前连续：今天有日记就从今天往前数；今天还没写但昨天写了，连续不算断（今天还没结束）。
     */
    fun computeStreak(dates: List<String>, today: LocalDate = LocalDate.now()): StreakStats {
        val parsed = dates.asSequence()
            .mapNotNull { parseDateOrNull(it) }
            .filter { !it.isAfter(today) }
            .toSortedSet()
        if (parsed.isEmpty()) return StreakStats()

        var longest = 1
        var longestEnd = parsed.first()
        var run = 1
        var previous = parsed.first()
        parsed.drop(1).forEach { date ->
            run = if (date == previous.plusDays(1)) run + 1 else 1
            if (run > longest) {
                longest = run
                longestEnd = date
            }
            previous = date
        }

        val current = when {
            parsed.contains(today) -> countBackwards(parsed, today)
            parsed.contains(today.minusDays(1)) -> countBackwards(parsed, today.minusDays(1))
            else -> 0
        }

        return StreakStats(
            writingDays = parsed.size,
            currentStreak = current,
            longestStreak = longest,
            longestStreakEnd = DateUtils.formatDate(longestEnd)
        )
    }

    /** 可选年份：数据里出现过的年份 + 当前年份，从新到旧 */
    fun availableYears(dates: List<String>, currentYear: Int = LocalDate.now().year): List<Int> {
        val years = dates.asSequence()
            .mapNotNull { parseDateOrNull(it)?.year }
            .toMutableSet()
        years.add(currentYear)
        return years.sortedDescending()
    }

    /** 热力图数据：SQL 已按日期聚合计数，这里只把行转成 Map */
    fun toDailyCounts(rows: List<DateCountRow>): Map<String, Int> =
        rows.associate { it.date to it.count }

    private fun countChars(text: String): Int = text.count { !it.isWhitespace() }

    private fun countBackwards(dates: Set<LocalDate>, from: LocalDate): Int {
        var count = 0
        var date = from
        while (dates.contains(date)) {
            count++
            date = date.minusDays(1)
        }
        return count
    }

    private fun parseDateOrNull(dateStr: String): LocalDate? = try {
        DateUtils.parseDate(dateStr)
    } catch (_: Exception) {
        null
    }
}
