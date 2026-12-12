package com.mydiary.ui.screen.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.repository.DiaryRepository
import com.mydiary.util.Constants
import com.mydiary.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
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
 * 只负责取数与组装状态：聚合在 DAO 的 SQL 里，排序与字数统计在 [StatisticsCalculator] 里。
 *
 * P3-2 之前这里会拉全表实体再在内存里数，现在每个维度各发一条聚合查询，
 * 只有字数统计仍要读正文（口径按 UTF-16 码元计，SQL 侧复现不了）。
 */
@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val repository: DiaryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(StatisticsState())
    val state: StateFlow<StatisticsState> = _state.asStateFlow()

    /** 连续切换筛选时丢弃上一次还没跑完的查询，避免旧结果后到把新状态覆盖掉 */
    private var refreshJob: Job? = null

    init {
        loadAll()
    }

    fun loadAll() {
        refresh(fromDate = null, toDate = null)
    }

    fun filterByDateRange(fromDate: String?, toDate: String?) {
        refresh(fromDate, toDate)
    }

    /** 切换热力图年份。只重查热力图数据，其余维度不动。 */
    fun selectYear(year: Int) {
        if (year == _state.value.heatmapYear) return
        viewModelScope.launch {
            val counts = repository.countByDateForYear(yearPattern(year))
            _state.value = _state.value.copy(
                heatmapYear = year,
                heatmapCounts = StatisticsCalculator.toDailyCounts(counts)
            )
        }
    }

    private fun refresh(fromDate: String?, toDate: String?) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val year = _state.value.heatmapYear

            // 受筛选影响的维度：总数、心情、天气、标签、字数
            val total = repository.countDiariesInRange(fromDate, toDate)
            val moods = repository.countMoodsInRange(fromDate, toDate)
            val weathers = repository.countWeathersInRange(fromDate, toDate)
            val tags = repository.countTagsInRange(fromDate, toDate)
            val contents = repository.loadContentsInRange(fromDate, toDate)

            // 全量维度：连续写作与热力图始终基于全部日记，不受日期范围筛选影响
            val allDates = repository.distinctDiaryDates()
            val heatmap = repository.countByDateForYear(yearPattern(year))

            _state.value = StatisticsState(
                totalCount = total,
                moodCounts = StatisticsCalculator.sortFieldCounts(moods, Constants.MOODS),
                weatherCounts = StatisticsCalculator.sortFieldCounts(weathers, Constants.WEATHERS),
                tagCounts = StatisticsCalculator.sortTagCounts(tags),
                wordStats = StatisticsCalculator.computeWordStats(contents),
                streak = StatisticsCalculator.computeStreak(allDates),
                heatmapYear = year,
                heatmapYears = StatisticsCalculator.availableYears(allDates),
                heatmapCounts = StatisticsCalculator.toDailyCounts(heatmap),
                dateRangeLabel = dateRangeLabel(fromDate, toDate),
                isFiltered = fromDate != null || toDate != null,
                isLoaded = true
            )
        }
    }

    private fun dateRangeLabel(fromDate: String?, toDate: String?): String = when {
        fromDate != null && toDate != null ->
            "${DateUtils.formatDisplay(fromDate)} ~ ${DateUtils.formatDisplay(toDate)}"
        fromDate != null -> "${DateUtils.formatDisplay(fromDate)} 之后"
        toDate != null -> "${DateUtils.formatDisplay(toDate)} 之前"
        else -> "全部日记"
    }

    /** date 是 yyyy-MM-dd，LIKE 模式与 `startsWith("$year-")` 等价 */
    private fun yearPattern(year: Int): String = "$year-%"
}
