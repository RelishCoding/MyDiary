package com.mydiary.ui.screen.statistics

import com.mydiary.data.db.DiaryWithTags
import com.mydiary.util.DateUtils
import java.time.LocalDate

/**
 * 统计页用到的纯计算逻辑，与 Android / Room 无关，ViewModel 只负责取数与组装状态。
 * 抽出来是为了能在 app/src/test 里直接覆盖这些算法。
 *
 * 涉及「今天」的函数都把当天作为参数传入（默认取系统日期），测试才能给出确定的期望值。
 */
internal object StatisticsCalculator {

    /**
     * 按数据里实际出现的取值聚合，而不是拿内置列表当白名单过滤：
     * 导入的备份可能带着列表之外的 emoji（[com.mydiary.util.ImportUtils] 不校验心情/天气取值），
     * 用白名单会把这些日记直接漏掉，导致总数与各心情之和对不上。
     *
     * 空白取值（没选）不计入，界面另有「暂无心情数据」分支。
     * 排序：数量从多到少；数量相同时内置取值按 [builtIn] 的原有顺序，其余按字典序，保证顺序稳定。
     */
    fun countByField(values: List<String>, builtIn: List<String>): Map<String, Int> {
        val counts = values
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
        val builtInOrder = builtIn.withIndex().associate { it.value to it.index }
        return counts.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenBy { builtInOrder[it.key] ?: Int.MAX_VALUE }
                    .thenBy { it.key }
            )
            .associate { it.key to it.value }
    }

    /** 一篇日记有多个标签时各计一次；同一标签在一篇里不会重复（关联表主键约束） */
    fun countByTag(diaries: List<DiaryWithTags>): List<TagStat> =
        diaries.asSequence()
            .flatMap { it.tags.asSequence() }
            .groupBy { it.id }
            .map { (id, tags) ->
                val tag = tags.first()
                TagStat(id = id, name = tag.name, color = tag.color, count = tags.size)
            }
            .sortedWith(compareByDescending<TagStat> { it.count }.thenBy { it.name })

    /** 口径：只算正文，不含标题；空白字符（空格、换行、全角空格）不计入；平均值向下取整 */
    fun computeWordStats(diaries: List<DiaryWithTags>): WordStats {
        if (diaries.isEmpty()) return WordStats()
        var total = 0
        var longest = 0
        var longestDate: String? = null
        diaries.forEach { entry ->
            val chars = countChars(entry.diary.content)
            total += chars
            if (chars > longest) {
                longest = chars
                longestDate = entry.diary.date
            }
        }
        return WordStats(
            totalChars = total,
            averageChars = total / diaries.size,
            longestChars = longest,
            longestDate = longestDate
        )
    }

    /**
     * 连续写作统计。未来日期的日记（编辑页允许提前写）不参与计算，否则最长连续会被虚高。
     * 当前连续：今天有日记就从今天往前数；今天还没写但昨天写了，连续不算断（今天还没结束）。
     */
    fun computeStreak(diaries: List<DiaryWithTags>, today: LocalDate = LocalDate.now()): StreakStats {
        val dates = diaries.asSequence()
            .mapNotNull { parseDateOrNull(it.diary.date) }
            .filter { !it.isAfter(today) }
            .toSortedSet()
        if (dates.isEmpty()) return StreakStats()

        var longest = 1
        var longestEnd = dates.first()
        var run = 1
        var previous = dates.first()
        dates.drop(1).forEach { date ->
            run = if (date == previous.plusDays(1)) run + 1 else 1
            if (run > longest) {
                longest = run
                longestEnd = date
            }
            previous = date
        }

        val current = when {
            dates.contains(today) -> countBackwards(dates, today)
            dates.contains(today.minusDays(1)) -> countBackwards(dates, today.minusDays(1))
            else -> 0
        }

        return StreakStats(
            writingDays = dates.size,
            currentStreak = current,
            longestStreak = longest,
            longestStreakEnd = DateUtils.formatDate(longestEnd)
        )
    }

    /** 可选年份：数据里出现过的年份 + 当前年份，从新到旧 */
    fun availableYears(diaries: List<DiaryWithTags>, currentYear: Int = LocalDate.now().year): List<Int> {
        val years = diaries.asSequence()
            .mapNotNull { parseDateOrNull(it.diary.date)?.year }
            .toMutableSet()
        years.add(currentYear)
        return years.sortedDescending()
    }

    /** 指定年份内每天的日记篇数，key 为 yyyy-MM-dd，热力图据此着色 */
    fun countsForYear(diaries: List<DiaryWithTags>, year: Int): Map<String, Int> =
        diaries.asSequence()
            .filter { it.diary.date.startsWith("$year-") }
            .groupingBy { it.diary.date }
            .eachCount()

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
