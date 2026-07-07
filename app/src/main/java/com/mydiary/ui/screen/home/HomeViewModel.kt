package com.mydiary.ui.screen.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.db.DiaryWithTags
import com.mydiary.data.repository.DiaryRepository
import com.mydiary.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: DiaryRepository
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _currentMonth = MutableStateFlow(YearMonth.now())
    val currentMonth: StateFlow<YearMonth> = _currentMonth.asStateFlow()

    private val _viewMode = MutableStateFlow(HomeViewMode.LIST)
    val viewMode: StateFlow<HomeViewMode> = _viewMode.asStateFlow()

    // All dates that have diary entries
    val diaryDates: StateFlow<Set<String>> = repository.getAllDates()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptySet())

    // Diaries for the selected date
    val selectedDateDiaries: StateFlow<List<DiaryWithTags>> = _selectedDate
        .flatMapLatest { date ->
            repository.getDiariesByDate(DateUtils.formatDate(date))
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // All diaries (for list view)
    val allDiaries: StateFlow<List<DiaryWithTags>> = repository.getAllDiaries()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun changeMonth(delta: Int) {
        _currentMonth.value = _currentMonth.value.plusMonths(delta.toLong())
    }

    fun goToToday() {
        val today = LocalDate.now()
        _currentMonth.value = YearMonth.from(today)
        _selectedDate.value = today
    }

    fun toggleViewMode() {
        _viewMode.value = when (_viewMode.value) {
            HomeViewMode.CALENDAR -> HomeViewMode.LIST
            HomeViewMode.LIST -> HomeViewMode.CALENDAR
        }
    }
}

enum class HomeViewMode {
    CALENDAR,
    LIST
}
