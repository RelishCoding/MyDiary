package com.mydiary.util

import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

object DateUtils {

    private val dateFormatter = DateTimeFormatter.ofPattern(Constants.DATE_FORMAT_PATTERN)
    private val displayFormatter = DateTimeFormatter.ofPattern(Constants.DATE_DISPLAY_PATTERN)
    private val displayShortFormatter = DateTimeFormatter.ofPattern(Constants.DATE_DISPLAY_SHORT_PATTERN)

    fun today(): String = LocalDate.now().format(dateFormatter)

    fun formatDate(date: LocalDate): String = date.format(dateFormatter)

    fun parseDate(dateStr: String): LocalDate = LocalDate.parse(dateStr, dateFormatter)

    fun formatDisplay(dateStr: String): String {
        return try {
            parseDate(dateStr).format(displayFormatter)
        } catch (_: Exception) {
            dateStr
        }
    }

    fun formatShortDisplay(dateStr: String): String {
        return try {
            parseDate(dateStr).format(displayShortFormatter)
        } catch (_: Exception) {
            dateStr
        }
    }

    private val weekDayNames = arrayOf(
        "星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日"
    )

    /**
     * 由日期字符串（yyyy-MM-dd）计算星期几，返回 "星期一"…"星期日"。
     * 解析失败时返回空字符串。
     */
    fun getWeekDay(dateStr: String): String {
        return try {
            val dayOfWeek = parseDate(dateStr).dayOfWeek.value // Monday=1 … Sunday=7
            weekDayNames[dayOfWeek - 1]
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * 时间戳 → "HH:mm"。
     *
     * 格式化器不缓存成字段：`Locale.getDefault()` 取的是进程启动时的值，缓存后用户运行中改系统语言
     * 格式不会跟着变（lint: ConstantLocale）。这两个函数只在列表与回收站展示时调用，频率很低，
     * 每次新建的开销可以忽略。
     */
    fun formatTime(timestamp: Long): String =
        SimpleDateFormat(Constants.TIME_FORMAT_PATTERN, Locale.getDefault()).format(Date(timestamp))

    /** 时间戳 → "yyyy-MM-dd HH:mm"，用于展示删除时间等精确到分钟的时刻 */
    fun formatDateTime(timestamp: Long): String =
        SimpleDateFormat(Constants.DATE_TIME_FORMAT_PATTERN, Locale.getDefault()).format(Date(timestamp))

    fun getMonthGrid(yearMonth: YearMonth): List<LocalDate?> {
        val firstDay = yearMonth.atDay(1)
        val daysInMonth = yearMonth.lengthOfMonth()
        // Monday = 1, Sunday = 7
        val startOffset = firstDay.dayOfWeek.value - 1

        val grid = mutableListOf<LocalDate?>()
        repeat(startOffset) { grid.add(null) }
        for (day in 1..daysInMonth) {
            grid.add(yearMonth.atDay(day))
        }
        // Pad to complete weeks
        while (grid.size % 7 != 0) {
            grid.add(null)
        }
        return grid
    }

    fun isSameDay(dateStr: String, date: LocalDate): Boolean {
        return try {
            parseDate(dateStr) == date
        } catch (_: Exception) {
            false
        }
    }
}
