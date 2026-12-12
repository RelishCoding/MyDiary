package com.mydiary.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class DateUtilsTest {

    @Test
    fun `formatDate 与 parseDate 互为逆运算`() {
        val date = LocalDate.of(2026, 12, 13)
        assertEquals("2026-12-13", DateUtils.formatDate(date))
        assertEquals(date, DateUtils.parseDate("2026-12-13"))
    }

    @Test
    fun `formatDisplay 输出中文日期并补零`() {
        assertEquals("2026年12月13日", DateUtils.formatDisplay("2026-12-13"))
        assertEquals("2024年01月05日", DateUtils.formatDisplay("2024-01-05"))
    }

    @Test
    fun `formatDisplay 遇到非法日期原样返回`() {
        assertEquals("not-a-date", DateUtils.formatDisplay("not-a-date"))
        assertEquals("", DateUtils.formatDisplay(""))
    }

    @Test
    fun `formatShortDisplay 只保留月日`() {
        assertEquals("12月13日", DateUtils.formatShortDisplay("2026-12-13"))
        assertEquals("not-a-date", DateUtils.formatShortDisplay("not-a-date"))
    }

    @Test
    fun `getWeekDay 返回星期几`() {
        // 2024-01-01 是星期一，2026-01-02 是星期五
        assertEquals("星期一", DateUtils.getWeekDay("2024-01-01"))
        assertEquals("星期日", DateUtils.getWeekDay("2024-01-07"))
        assertEquals("星期五", DateUtils.getWeekDay("2026-01-02"))
    }

    @Test
    fun `getWeekDay 遇到非法日期返回空串`() {
        assertEquals("", DateUtils.getWeekDay("2026-13-45"))
        assertEquals("", DateUtils.getWeekDay(""))
    }

    @Test
    fun `getMonthGrid 补齐到整周且闰年二月有 29 天`() {
        val grid = DateUtils.getMonthGrid(YearMonth.of(2024, 2))
        // 2024-02-01 是星期四，前面补 3 个空位
        assertEquals(3, grid.takeWhile { it == null }.size)
        assertEquals(29, grid.count { it != null })
        assertEquals(0, grid.size % 7)
        assertEquals(LocalDate.of(2024, 2, 1), grid.first { it != null })
        assertEquals(LocalDate.of(2024, 2, 29), grid.last { it != null })
    }

    @Test
    fun `getMonthGrid 平年二月只有 28 天`() {
        val grid = DateUtils.getMonthGrid(YearMonth.of(2026, 2))
        assertEquals(28, grid.count { it != null })
        assertEquals(0, grid.size % 7)
    }

    @Test
    fun `getMonthGrid 月初是星期一时没有前导空位`() {
        // 2024-01-01 是星期一
        val grid = DateUtils.getMonthGrid(YearMonth.of(2024, 1))
        assertEquals(LocalDate.of(2024, 1, 1), grid.first())
    }

    @Test
    fun `isSameDay 比较日期字符串与 LocalDate`() {
        assertTrue(DateUtils.isSameDay("2026-12-13", LocalDate.of(2026, 12, 13)))
        assertFalse(DateUtils.isSameDay("2026-12-13", LocalDate.of(2026, 12, 14)))
        assertFalse(DateUtils.isSameDay("bad", LocalDate.of(2026, 12, 13)))
    }
}
