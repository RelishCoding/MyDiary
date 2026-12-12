package com.mydiary.ui.screen.statistics

import com.mydiary.data.db.DateCountRow
import com.mydiary.data.db.DiaryContentRow
import com.mydiary.data.db.FieldCountRow
import com.mydiary.data.db.TagCountRow
import com.mydiary.util.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * P3-2 之后聚合（GROUP BY / COUNT / TRIM / DISTINCT）已下推到 DAO 的 SQL，
 * 这里覆盖的是仍然留在 Kotlin 侧的排序、字数统计与连续写作计算。
 * SQL 里的口径（空白取值过滤、回收站排除、标签 JOIN）需要仪器测试才能覆盖。
 */
class StatisticsCalculatorTest {

    private fun field(value: String, count: Int) = FieldCountRow(value, count)

    private fun tag(id: Long, name: String, count: Int) = TagCountRow(id, name, "#8E6CFF", count)

    private fun content(date: String = "2026-01-02", text: String = "") =
        DiaryContentRow(date = date, content = text)

    private fun day(date: String, count: Int = 1) = DateCountRow(date, count)

    private val today = LocalDate.of(2026, 12, 13)

    // ── sortFieldCounts ─────────────────────────────────────

    @Test
    fun `按数量降序排序`() {
        val counts = StatisticsCalculator.sortFieldCounts(
            listOf(field("😢", 1), field("😊", 2)),
            Constants.MOODS
        )
        assertEquals(mapOf("😊" to 2, "😢" to 1), counts)
        assertEquals(listOf("😊", "😢"), counts.keys.toList())
    }

    @Test
    fun `没有聚合行时返回空 map`() {
        assertTrue(StatisticsCalculator.sortFieldCounts(emptyList(), Constants.MOODS).isEmpty())
    }

    @Test
    fun `数量相同时内置取值按原有顺序`() {
        val counts = StatisticsCalculator.sortFieldCounts(
            listOf(field("😢", 1), field("😊", 1)),
            Constants.MOODS
        )
        assertEquals(listOf("😊", "😢"), counts.keys.toList())
    }

    @Test
    fun `列表外取值排在同数量的内置取值之后`() {
        val counts = StatisticsCalculator.sortFieldCounts(
            listOf(field("🥺", 2), field("😊", 1), field("🤯", 1)),
            Constants.MOODS
        )
        assertEquals(listOf("🥺", "😊", "🤯"), counts.keys.toList())
    }

    @Test
    fun `多个列表外取值数量相同时按字典序`() {
        val counts = StatisticsCalculator.sortFieldCounts(
            listOf(field("b", 1), field("a", 1)),
            emptyList()
        )
        assertEquals(listOf("a", "b"), counts.keys.toList())
    }

    // ── sortTagCounts ───────────────────────────────────────

    @Test
    fun `标签按篇数降序并透传 id 与颜色`() {
        val stats = StatisticsCalculator.sortTagCounts(
            listOf(tag(1, "日常", 2), tag(2, "旅行", 1))
        )
        assertEquals(listOf("日常", "旅行"), stats.map { it.name })
        assertEquals(2, stats.first().count)
        assertEquals(1, stats.last().count)
        assertEquals(1L, stats.first().id)
        assertEquals("#8E6CFF", stats.first().color)
    }

    @Test
    fun `数量相同的标签按名称排序`() {
        val stats = StatisticsCalculator.sortTagCounts(listOf(tag(2, "B", 1), tag(1, "A", 1)))
        assertEquals(listOf("A", "B"), stats.map { it.name })
    }

    @Test
    fun `没有标签时返回空列表`() {
        assertTrue(StatisticsCalculator.sortTagCounts(emptyList()).isEmpty())
    }

    // ── computeWordStats ────────────────────────────────────

    @Test
    fun `字数不计空白`() {
        // 标题不计入由 SQL 投影保证（DAO 只查 content 列），这里只验证正文的口径
        val stats = StatisticsCalculator.computeWordStats(
            listOf(content(text = "一二三 四五\n六"))
        )
        assertEquals(6, stats.totalChars)
        assertEquals(6, stats.longestChars)
        assertEquals("2026-01-02", stats.longestDate)
    }

    @Test
    fun `全角空格也不计入字数`() {
        val stats = StatisticsCalculator.computeWordStats(listOf(content(text = "一\u3000二")))
        assertEquals(2, stats.totalChars)
    }

    @Test
    fun `平均字数向下取整`() {
        val stats = StatisticsCalculator.computeWordStats(
            listOf(content(date = "2026-01-02", text = "abc"), content(date = "2026-01-03", text = "de"))
        )
        assertEquals(5, stats.totalChars)
        assertEquals(2, stats.averageChars)
        assertEquals(3, stats.longestChars)
        assertEquals("2026-01-02", stats.longestDate)
    }

    @Test
    fun `没有日记时字数全为 0`() {
        assertEquals(WordStats(), StatisticsCalculator.computeWordStats(emptyList()))
    }

    // ── computeStreak ───────────────────────────────────────

    @Test
    fun `没有日记时连续为 0`() {
        assertEquals(StreakStats(), StatisticsCalculator.computeStreak(emptyList(), today))
    }

    @Test
    fun `今天写了就往前连着数`() {
        val streak = StatisticsCalculator.computeStreak(
            listOf("2026-12-11", "2026-12-12", "2026-12-13"),
            today
        )
        assertEquals(3, streak.writingDays)
        assertEquals(3, streak.currentStreak)
        assertEquals(3, streak.longestStreak)
        assertEquals("2026-12-13", streak.longestStreakEnd)
    }

    @Test
    fun `今天没写但昨天写了连续不算断`() {
        val streak = StatisticsCalculator.computeStreak(listOf("2026-12-11", "2026-12-12"), today)
        assertEquals(2, streak.currentStreak)
    }

    @Test
    fun `昨天也没写时当前连续为 0`() {
        val streak = StatisticsCalculator.computeStreak(listOf("2026-12-10", "2026-12-11"), today)
        assertEquals(0, streak.currentStreak)
        assertEquals(2, streak.longestStreak)
    }

    @Test
    fun `同一天多篇只算一个写作日`() {
        // SQL 已 DISTINCT，这里再喂重复日期，确认 Kotlin 侧仍然去重
        val streak = StatisticsCalculator.computeStreak(listOf("2026-12-13", "2026-12-13"), today)
        assertEquals(1, streak.writingDays)
        assertEquals(1, streak.currentStreak)
    }

    @Test
    fun `未来日期不参与连续计算`() {
        val streak = StatisticsCalculator.computeStreak(
            listOf("2026-12-12", "2026-12-14", "2026-12-15"),
            today
        )
        assertEquals(1, streak.writingDays)
        assertEquals(1, streak.currentStreak)
        assertEquals(1, streak.longestStreak)
    }

    @Test
    fun `最长连续取历史中最长的一段并可跨年`() {
        val streak = StatisticsCalculator.computeStreak(
            listOf("2025-12-30", "2025-12-31", "2026-01-01", "2026-01-02", "2026-01-10"),
            today
        )
        assertEquals(5, streak.writingDays)
        assertEquals(4, streak.longestStreak)
        assertEquals("2026-01-02", streak.longestStreakEnd)
        assertEquals(0, streak.currentStreak)
    }

    @Test
    fun `非法日期不参与统计`() {
        val streak = StatisticsCalculator.computeStreak(listOf("not-a-date", "2026-12-13"), today)
        assertEquals(1, streak.writingDays)
    }

    // ── availableYears / toDailyCounts ──────────────────────

    @Test
    fun `可选年份包含数据年份与当前年份并从新到旧`() {
        val dates = listOf("2024-05-01", "2026-01-02")
        assertEquals(listOf(2026, 2024), StatisticsCalculator.availableYears(dates, currentYear = 2026))
        assertEquals(listOf(2026, 2025, 2024), StatisticsCalculator.availableYears(dates, currentYear = 2025))
    }

    @Test
    fun `没有日记时可选年份只有当前年份`() {
        assertEquals(listOf(2026), StatisticsCalculator.availableYears(emptyList(), currentYear = 2026))
    }

    @Test
    fun `热力图按天计数`() {
        val rows = listOf(day("2026-01-02", 2), day("2026-01-03", 1))
        assertEquals(
            mapOf("2026-01-02" to 2, "2026-01-03" to 1),
            StatisticsCalculator.toDailyCounts(rows)
        )
        assertTrue(StatisticsCalculator.toDailyCounts(emptyList()).isEmpty())
    }
}
