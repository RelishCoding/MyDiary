package com.mydiary.ui.screen.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.db.DiaryWithTags
import com.mydiary.data.repository.DiaryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * 搜索结果。[keyword] 是产出这份结果所用的关键词（已 trim），界面拿它判断结果是否
 * 对应当前输入；[truncated] 为 true 表示命中数超过上限，列表只保留前 [SEARCH_LIMIT] 条。
 */
data class SearchResults(
    val keyword: String = "",
    val items: List<DiaryWithTags> = emptyList(),
    val truncated: Boolean = false
)

/**
 * 关键词直接进 SQL 的 `LIKE '%kw%'`，用不上索引，全表扫描的代价随数据量线性增长。
 * 这里做两件事把代价压下来（P3-4）：
 *
 * - 输入停顿 [SEARCH_DEBOUNCE_MS] 才查库，连打时不逐键发查询；
 * - 结果最多取 [SEARCH_LIMIT] 条，不把命中的实体全部读进内存。
 *
 * 清空关键词时不等防抖，立即回到空结果。
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    repository: DiaryRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    // StateFlow 自身不会重发相同的值，所以这里不需要再 distinctUntilChanged
    val results: StateFlow<SearchResults> = _query
        .debounce { if (it.isBlank()) 0L else SEARCH_DEBOUNCE_MS }
        .flatMapLatest { q ->
            if (q.isBlank()) {
                flowOf(SearchResults())
            } else {
                val keyword = q.trim()
                // 多取一条用来判断是否被截断，不影响展示
                repository.searchDiaries(keyword, SEARCH_LIMIT + 1)
                    .map { list ->
                        SearchResults(
                            keyword = keyword,
                            items = list.take(SEARCH_LIMIT),
                            truncated = list.size > SEARCH_LIMIT
                        )
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, SearchResults())

    fun updateQuery(q: String) {
        _query.value = q
    }

    fun clearQuery() {
        _query.value = ""
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
        const val SEARCH_LIMIT = 200
    }
}
