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
    private val timeFormatter = SimpleDateFormat(Constants.TIME_FORMAT_PATTERN, Locale.getDefault())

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

    fun formatTime(timestamp: Long): String = timeFormatter.format(Date(timestamp))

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
