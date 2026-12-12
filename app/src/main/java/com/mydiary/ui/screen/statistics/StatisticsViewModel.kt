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
import javax.inject.Inject

data class StatisticsState(
    val totalCount: Int = 0,
    val moodCounts: Map<String, Int> = emptyMap(),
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

    init {
        loadAll()
    }

    fun loadAll() {
        viewModelScope.launch {
            val all = repository.getAllDiariesOnce()
            val moodCounts = countByMood(all)
            _state.value = StatisticsState(
                totalCount = all.size,
                moodCounts = moodCounts,
                dateRangeLabel = "全部日记",
                isFiltered = false,
                isLoaded = true
            )
        }
    }

    fun filterByDateRange(fromDate: String?, toDate: String?) {
        viewModelScope.launch {
            val list = if (fromDate == null && toDate == null) {
                repository.getAllDiariesOnce()
            } else {
                val from = fromDate ?: "0000-01-01"
                val to = toDate ?: "9999-12-31"
                repository.getDiariesByDateRange(from, to)
            }
            val moodCounts = countByMood(list)
            val label = when {
                fromDate != null && toDate != null -> "${DateUtils.formatDisplay(fromDate)} ~ ${DateUtils.formatDisplay(toDate)}"
                fromDate != null -> "${DateUtils.formatDisplay(fromDate)} 之后"
                toDate != null -> "${DateUtils.formatDisplay(toDate)} 之前"
                else -> "全部日记"
            }
            _state.value = StatisticsState(
                totalCount = list.size,
                moodCounts = moodCounts,
                dateRangeLabel = label,
                isFiltered = fromDate != null || toDate != null,
                isLoaded = true
            )
        }
    }

    /**
     * 按数据里实际出现的心情聚合，而不是拿 [Constants.MOODS] 当白名单过滤：
     * 导入的备份可能带着列表之外的 emoji（[com.mydiary.util.ImportUtils] 不校验心情取值），
     * 用白名单会把这些日记直接漏掉，导致总数与各心情之和对不上。
     *
     * 空白心情（没选心情）不计入，界面另有「暂无心情数据」分支。
     * 排序：数量从多到少；数量相同时内置心情按 [Constants.MOODS] 的原有顺序，其余按字典序，保证顺序稳定。
     */
    private fun countByMood(diaries: List<DiaryWithTags>): Map<String, Int> {
        val counts = diaries
            .map { it.diary.mood.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
        val builtInOrder = Constants.MOODS.withIndex().associate { it.value to it.index }
        return counts.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenBy { builtInOrder[it.key] ?: Int.MAX_VALUE }
                    .thenBy { it.key }
            )
            .associate { it.key to it.value }
    }
}
