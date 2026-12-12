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

/**
 * 只负责取数与组装状态；所有聚合算法都在 [StatisticsCalculator] 里，便于单测覆盖。
 */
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
            heatmapCounts = StatisticsCalculator.countsForYear(allDiaries, year)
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
            moodCounts = StatisticsCalculator.countByField(filtered.map { it.diary.mood }, Constants.MOODS),
            weatherCounts = StatisticsCalculator.countByField(filtered.map { it.diary.weather }, Constants.WEATHERS),
            tagCounts = StatisticsCalculator.countByTag(filtered),
            wordStats = StatisticsCalculator.computeWordStats(filtered),
            streak = StatisticsCalculator.computeStreak(all),
            heatmapYear = year,
            heatmapYears = StatisticsCalculator.availableYears(all),
            heatmapCounts = StatisticsCalculator.countsForYear(all, year),
            dateRangeLabel = label,
            isFiltered = fromDate != null || toDate != null,
            isLoaded = true
        )
    }

    private companion object {
        const val MIN_DATE = "0000-01-01"
        const val MAX_DATE = "9999-12-31"
    }
}
