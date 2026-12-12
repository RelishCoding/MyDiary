package com.mydiary.ui.screen.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.db.DiaryWithTags
import com.mydiary.data.repository.DiaryRepository
import com.mydiary.util.Constants
import com.mydiary.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** 单个标签的篇数统计，携带颜色供界面直接渲染色块 */
data class TagStat(
    val id: Long,
    val name: String,
    val color: String,
    val count: Int
)

/**
 * 字数统计。口径：只算正文，不含标题；空白字符（空格、换行、全角空格）不计入。
 * 平均值向下取整；[longestDate] 是字数最多那篇的日记日期。
 */
data class WordStats(
    val totalChars: Int = 0,
    val averageChars: Int = 0,
    val longestChars: Int = 0,
    val longestDate: String? = null
)

/**
 * 连续写作统计，始终基于全部日记（不含回收站），不受日期范围筛选影响。
 * 未来日期的日记（编辑页允许提前写）不参与计算，否则最长连续会被虚高。
 *
 * [currentStreak]：今天有日记就从今天往前数；今天还没写但昨天写了，连续不算断（今天还没结束）。
 */
data class StreakStats(
    val writingDays: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val longestStreakEnd: String? = null
)

data class StatisticsState(
    val totalCount: Int = 0,
    val moodCounts: Map<String, Int> = emptyMap(),
    val weatherCounts: Map<String, Int> = emptyMap(),
    val tagCounts: List<TagStat> = emptyList(),
    val wordStats: WordStats = WordStats(),
    val streak: StreakStats = StreakStats(),
    val heatmapYear: Int = LocalDate.now().year,
    val heatmapYears: List<Int> = emptyList(),
    val heatmapCounts: Map<String, Int> = emptyMap(),
    val dateRangeLabel: String = "全部日记",
    val isFiltered: Boolean = false,
    val isLoaded: Boolean = false
)

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val repository: DiaryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(StatisticsState())
    val state: StateFlow<StatisticsState> = _state.asStateFlow()

    /**
     * 全量日记（不含回收站）。连续天数与热力图始终基于它，不受日期范围筛选影响；
     * 筛选也只是在内存里过滤同一份数据，避免两个维度来自两次查询而不同步。
     */
    private var allDiaries: List<DiaryWithTags> = emptyList()

    init {
        loadAll()
    }

    fun loadAll() {
        viewModelScope.launch {
            val all = repository.getAllDiariesOnce()
            allDiaries = all
            publish(filtered = all, all = all, fromDate = null, toDate = null)
        }
    }

    fun filterByDateRange(fromDate: String?, toDate: String?) {
        viewModelScope.launch {
            val all = repository.getAllDiariesOnce()
            allDiaries = all
            // date 是 yyyy-MM-dd，字典序即时间序，可以直接用区间比较
            val from = fromDate ?: MIN_DATE
            val to = toDate ?: MAX_DATE
            val list = if (fromDate == null && toDate == null) {
                all
            } else {
                all.filter { it.diary.date in from..to }
            }
            publish(filtered = list, all = all, fromDate = fromDate, toDate = toDate)
        }
    }

    /** 切换热力图年份。只重算热力图数据，其余维度不动。 */
    fun selectYear(year: Int) {
        val current = _state.value
        if (year == current.heatmapYear) return
        _state.value = current.copy(
            heatmapYear = year,
            heatmapCounts = countsForYear(allDiaries, year)
        )
    }

    private fun publish(
        filtered: List<DiaryWithTags>,
        all: List<DiaryWithTags>,
        fromDate: String?,
        toDate: String?
    ) {
        val label = when {
            fromDate != null && toDate != null -> "${DateUtils.formatDisplay(fromDate)} ~ ${DateUtils.formatDisplay(toDate)}"
            fromDate != null -> "${DateUtils.formatDisplay(fromDate)} 之后"
            toDate != null -> "${DateUtils.formatDisplay(toDate)} 之前"
            else -> "全部日记"
        }
        val year = _state.value.heatmapYear
        _state.value = StatisticsState(
            totalCount = filtered.size,
            moodCounts = countByField(filtered.map { it.diary.mood }, Constants.MOODS),
            weatherCounts = countByField(filtered.map { it.diary.weather }, Constants.WEATHERS),
            tagCounts = countByTag(filtered),
            wordStats = computeWordStats(filtered),
            streak = computeStreak(all),
            heatmapYear = year,
            heatmapYears = availableYears(all),
            heatmapCounts = countsForYear(all, year),
            dateRangeLabel = label,
            isFiltered = fromDate != null || toDate != null,
            isLoaded = true
        )
    }

    /**
     * 按数据里实际出现的取值聚合，而不是拿内置列表当白名单过滤：
     * 导入的备份可能带着列表之外的 emoji（[com.mydiary.util.ImportUtils] 不校验心情/天气取值），
     * 用白名单会把这些日记直接漏掉，导致总数与各心情之和对不上。
     *
     * 空白取值（没选）不计入，界面另有「暂无心情数据」分支。
     * 排序：数量从多到少；数量相同时内置取值按 [builtIn] 的原有顺序，其余按字典序，保证顺序稳定。
     */
    private fun countByField(values: List<String>, builtIn: List<String>): Map<String, Int> {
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
    private fun countByTag(diaries: List<DiaryWithTags>): List<TagStat> =
        diaries.asSequence()
            .flatMap { it.tags.asSequence() }
            .groupBy { it.id }
            .map { (id, tags) ->
                val tag = tags.first()
                TagStat(id = id, name = tag.name, color = tag.color, count = tags.size)
            }
            .sortedWith(compareByDescending<TagStat> { it.count }.thenBy { it.name })

    private fun computeWordStats(diaries: List<DiaryWithTags>): WordStats {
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

    /** 只算正文；空白字符（空格、换行、全角空格）不计入 */
    private fun countChars(text: String): Int = text.count { !it.isWhitespace() }

    private fun computeStreak(diaries: List<DiaryWithTags>): StreakStats {
        val today = LocalDate.now()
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

    private fun countBackwards(dates: Set<LocalDate>, from: LocalDate): Int {
        var count = 0
        var date = from
        while (dates.contains(date)) {
            count++
            date = date.minusDays(1)
        }
        return count
    }

    /** 可选年份：数据里出现过的年份 + 当前年份，从新到旧 */
    private fun availableYears(diaries: List<DiaryWithTags>): List<Int> {
        val years = diaries.asSequence()
            .mapNotNull { parseDateOrNull(it.diary.date)?.year }
            .toMutableSet()
        years.add(LocalDate.now().year)
        return years.sortedDescending()
    }

    /** 指定年份内每天的日记篇数，key 为 yyyy-MM-dd，热力图据此着色 */
    private fun countsForYear(diaries: List<DiaryWithTags>, year: Int): Map<String, Int> =
        diaries.asSequence()
            .filter { it.diary.date.startsWith("$year-") }
            .groupingBy { it.diary.date }
            .eachCount()

    private fun parseDateOrNull(dateStr: String): LocalDate? = try {
        DateUtils.parseDate(dateStr)
    } catch (_: Exception) {
        null
    }

    private companion object {
        const val MIN_DATE = "0000-01-01"
        const val MAX_DATE = "9999-12-31"
    }
}
