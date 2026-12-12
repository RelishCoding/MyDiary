package com.mydiary.ui.screen.statistics

import com.mydiary.data.db.DiaryEntity
import com.mydiary.data.db.DiaryWithTags
import com.mydiary.data.db.TagEntity
import com.mydiary.util.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StatisticsCalculatorTest {

    private fun entry(
        id: Long = 1L,
        date: String = "2026-01-02",
        title: String = "",
        content: String = "",
        mood: String = "",
        weather: String = "",
        tags: List<TagEntity> = emptyList()
    ) = DiaryWithTags(
        diary = DiaryEntity(
            id = id,
            title = title,
            content = content,
            date = date,
            mood = mood,
            weather = weather
        ),
        tags = tags
    )

    private val today = LocalDate.of(2026, 12, 13)

    // ── countByField ────────────────────────────────────────

    @Test
    fun `按数量降序聚合且忽略空白取值`() {
        val counts = StatisticsCalculator.countByField(
            listOf("😊", "", "  ", "😊", "😢"),
            Constants.MOODS
        )
        assertEquals(mapOf("😊" to 2, "😢" to 1), counts)
        assertEquals(listOf("😊", "😢"), counts.keys.toList())
    }

    @Test
    fun `取值会先 trim 再聚合`() {
        val counts = StatisticsCalculator.countByField(listOf(" 😊 ", "😊"), Constants.MOODS)
        assertEquals(mapOf("😊" to 2), counts)
    }

    @Test
    fun `数量相同时内置取值按原有顺序`() {
        val counts = StatisticsCalculator.countByField(listOf("😢", "😊"), Constants.MOODS)
        assertEquals(listOf("😊", "😢"), counts.keys.toList())
    }

    @Test
    fun `列表外取值排在同数量的内置取值之后`() {
        val counts = StatisticsCalculator.countByField(
            listOf("🥺", "😊", "🤯", "🥺"),
            Constants.MOODS
        )
        assertEquals(listOf("🥺", "😊", "🤯"), counts.keys.toList())
    }

    @Test
    fun `多个列表外取值数量相同时按字典序`() {
        val counts = StatisticsCalculator.countByField(listOf("b", "a"), emptyList())
        assertEquals(listOf("a", "b"), counts.keys.toList())
    }

    // ── countByTag ──────────────────────────────────────────

    @Test
    fun `标签按篇数统计且多标签各计一次`() {
        val diaries = listOf(
            entry(id = 1, tags = listOf(TagEntity(1, "日常"), TagEntity(2, "旅行"))),
            entry(id = 2, tags = listOf(TagEntity(1, "日常")))
        )
        val stats = StatisticsCalculator.countByTag(diaries)
        assertEquals(listOf("日常", "旅行"), stats.map { it.name })
        assertEquals(2, stats.first().count)
        assertEquals(1, stats.last().count)
    }

    @Test
    fun `数量相同的标签按名称排序`() {
        val diaries = listOf(
            entry(id = 1, tags = listOf(TagEntity(2, "B"))),
            entry(id = 2, tags = listOf(TagEntity(1, "A")))
        )
        assertEquals(listOf("A", "B"), StatisticsCalculator.countByTag(diaries).map { it.name })
    }

    @Test
    fun `没有标签时返回空列表`() {
        assertTrue(StatisticsCalculator.countByTag(listOf(entry())).isEmpty())
    }

    // ── computeWordStats ────────────────────────────────────

    @Test
    fun `字数只算正文且不计空白与标题`() {
        val stats = StatisticsCalculator.computeWordStats(
            listOf(entry(title = "标题不计入", content = "一二三 四五\n六"))
        )
        assertEquals(6, stats.totalChars)
        assertEquals(6, stats.longestChars)
        assertEquals("2026-01-02", stats.longestDate)
    }

    @Test
    fun `全角空格也不计入字数`() {
        val stats = StatisticsCalculator.computeWordStats(listOf(entry(content = "一\u3000二")))
        assertEquals(2, stats.totalChars)
    }

    @Test
    fun `平均字数向下取整`() {
        val stats = StatisticsCalculator.computeWordStats(
            listOf(entry(id = 1, content = "abc"), entry(id = 2, content = "de"))
        )
        assertEquals(5, stats.totalChars)
        assertEquals(2, stats.averageChars)
        assertEquals(3, stats.longestChars)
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
        val diaries = listOf(
            entry(id = 1, date = "2026-12-11"),
            entry(id = 2, date = "2026-12-12"),
            entry(id = 3, date = "2026-12-13")
        )
        val streak = StatisticsCalculator.computeStreak(diaries, today)
        assertEquals(3, streak.writingDays)
        assertEquals(3, streak.currentStreak)
        assertEquals(3, streak.longestStreak)
        assertEquals("2026-12-13", streak.longestStreakEnd)
    }

    @Test
    fun `今天没写但昨天写了连续不算断`() {
        val diaries = listOf(entry(id = 1, date = "2026-12-11"), entry(id = 2, date = "2026-12-12"))
        assertEquals(2, StatisticsCalculator.computeStreak(diaries, today).currentStreak)
    }

    @Test
    fun `昨天也没写时当前连续为 0`() {
        val diaries = listOf(entry(id = 1, date = "2026-12-10"), entry(id = 2, date = "2026-12-11"))
        val streak = StatisticsCalculator.computeStreak(diaries, today)
        assertEquals(0, streak.currentStreak)
        assertEquals(2, streak.longestStreak)
    }

    @Test
    fun `同一天多篇只算一个写作日`() {
        val diaries = listOf(entry(id = 1, date = "2026-12-13"), entry(id = 2, date = "2026-12-13"))
        val streak = StatisticsCalculator.computeStreak(diaries, today)
        assertEquals(1, streak.writingDays)
        assertEquals(1, streak.currentStreak)
    }

    @Test
    fun `未来日期不参与连续计算`() {
        val diaries = listOf(
            entry(id = 1, date = "2026-12-12"),
            entry(id = 2, date = "2026-12-14"),
            entry(id = 3, date = "2026-12-15")
        )
        val streak = StatisticsCalculator.computeStreak(diaries, today)
        assertEquals(1, streak.writingDays)
        assertEquals(1, streak.currentStreak)
        assertEquals(1, streak.longestStreak)
    }

    @Test
    fun `最长连续取历史中最长的一段并可跨年`() {
        val diaries = listOf(
            entry(id = 1, date = "2025-12-30"),
            entry(id = 2, date = "2025-12-31"),
            entry(id = 3, date = "2026-01-01"),
            entry(id = 4, date = "2026-01-02"),
            entry(id = 5, date = "2026-01-10")
        )
        val streak = StatisticsCalculator.computeStreak(diaries, today)
        assertEquals(5, streak.writingDays)
        assertEquals(4, streak.longestStreak)
        assertEquals("2026-01-02", streak.longestStreakEnd)
        assertEquals(0, streak.currentStreak)
    }

    @Test
    fun `非法日期不参与统计`() {
        val diaries = listOf(entry(id = 1, date = "not-a-date"), entry(id = 2, date = "2026-12-13"))
        assertEquals(1, StatisticsCalculator.computeStreak(diaries, today).writingDays)
    }

    // ── availableYears / countsForYear ──────────────────────

    @Test
    fun `可选年份包含数据年份与当前年份并从新到旧`() {
        val diaries = listOf(entry(id = 1, date = "2024-05-01"), entry(id = 2, date = "2026-01-02"))
        assertEquals(listOf(2026, 2024), StatisticsCalculator.availableYears(diaries, currentYear = 2026))
        assertEquals(listOf(2026, 2025, 2024), StatisticsCalculator.availableYears(diaries, currentYear = 2025))
    }

    @Test
    fun `没有日记时可选年份只有当前年份`() {
        assertEquals(listOf(2026), StatisticsCalculator.availableYears(emptyList(), currentYear = 2026))
    }

    @Test
    fun `热力图只统计所选年份并按天计数`() {
        val diaries = listOf(
            entry(id = 1, date = "2026-01-02"),
            entry(id = 2, date = "2026-01-02"),
            entry(id = 3, date = "2026-01-03"),
            entry(id = 4, date = "2025-12-31")
        )
        assertEquals(
            mapOf("2026-01-02" to 2, "2026-01-03" to 1),
            StatisticsCalculator.countsForYear(diaries, 2026)
        )
        assertEquals(mapOf("2025-12-31" to 1), StatisticsCalculator.countsForYear(diaries, 2025))
        assertTrue(StatisticsCalculator.countsForYear(diaries, 2024).isEmpty())
    }
}
