package com.mydiary.ui.screen.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mydiary.ui.components.CalendarWidget
import com.mydiary.ui.components.DiaryCard
import com.mydiary.ui.components.EmptyState
import com.mydiary.util.DateUtils

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onDiaryClick: (Long) -> Unit,
    onCreateDiary: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val currentMonth by viewModel.currentMonth.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val diaryDates by viewModel.diaryDates.collectAsStateWithLifecycle()
    val selectedDateDiaries by viewModel.selectedDateDiaries.collectAsStateWithLifecycle()
    val allDiaries by viewModel.allDiaries.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (viewMode) {
                            HomeViewMode.CALENDAR -> "日历"
                            HomeViewMode.LIST -> "我的日记"
                        }
                    )
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleViewMode() }) {
                        Icon(
                            imageVector = when (viewMode) {
                                HomeViewMode.CALENDAR -> Icons.AutoMirrored.Filled.List
                                HomeViewMode.LIST -> Icons.Default.CalendarMonth
                            },
                            contentDescription = "切换视图"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    // 列表模式下没有"选中日期"的概念，固定写今天，
                    // 避免把日记写到日历里选中的历史日期上
                    val date = if (viewMode == HomeViewMode.LIST) {
                        DateUtils.today()
                    } else {
                        DateUtils.formatDate(selectedDate)
                    }
                    onCreateDiary(date)
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("写日记") }
            )
        }
    ) { innerPadding ->
        when (viewMode) {
            HomeViewMode.CALENDAR -> {
                CalendarView(
                    innerPadding = innerPadding,
                    currentMonth = currentMonth,
                    selectedDate = selectedDate,
                    diaryDates = diaryDates,
                    selectedDateDiaries = selectedDateDiaries,
                    onDateSelected = viewModel::selectDate,
                    onMonthChanged = viewModel::changeMonth,
                    onTodayClick = viewModel::goToToday,
                    onDiaryClick = onDiaryClick
                )
            }
            HomeViewMode.LIST -> {
                ListView(
                    innerPadding = innerPadding,
                    allDiaries = allDiaries,
                    onDiaryClick = onDiaryClick
                )
            }
        }
    }
}

@Composable
private fun CalendarView(
    innerPadding: PaddingValues,
    currentMonth: java.time.YearMonth,
    selectedDate: java.time.LocalDate,
    diaryDates: Set<String>,
    selectedDateDiaries: List<com.mydiary.data.db.DiaryWithTags>,
    onDateSelected: (java.time.LocalDate) -> Unit,
    onMonthChanged: (Int) -> Unit,
    onTodayClick: () -> Unit,
    onDiaryClick: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
    ) {
        CalendarWidget(
            currentMonth = currentMonth,
            selectedDate = selectedDate,
            diaryDates = diaryDates,
            onDateSelected = onDateSelected,
            onMonthChanged = onMonthChanged,
            onTodayClick = onTodayClick,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Selected date's diaries
        val selectedDateStr = DateUtils.formatDate(selectedDate)
        Text(
            text = "${DateUtils.formatDisplay(selectedDateStr)}  ${DateUtils.getWeekDay(selectedDateStr)}",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = MaterialTheme.colorScheme.onSurface
        )

        if (selectedDateDiaries.isEmpty()) {
            val today = java.time.LocalDate.now()
            EmptyState(
                title = if (selectedDate == today) "今天还没有日记" else "这天还没有日记",
                subtitle = when {
                    selectedDate == today -> "点击右下角按钮开始写吧"
                    selectedDate.isBefore(today) -> "点击右下角按钮可以补写这一天的日记"
                    else -> "点击右下角按钮可以为这一天提前写一篇"
                },
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(selectedDateDiaries, key = { it.diary.id }) { diaryWithTags ->
                    DiaryCard(
                        diaryWithTags = diaryWithTags,
                        onClick = { onDiaryClick(diaryWithTags.diary.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ListView(
    innerPadding: PaddingValues,
    allDiaries: List<com.mydiary.data.db.DiaryWithTags>,
    onDiaryClick: (Long) -> Unit
) {
    if (allDiaries.isEmpty()) {
        Box(modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)) {
            EmptyState(
                title = "还没有任何日记",
                subtitle = "点击右下角按钮开始写吧"
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(allDiaries, key = { it.diary.id }) { diaryWithTags ->
                DiaryCard(
                    diaryWithTags = diaryWithTags,
                    onClick = { onDiaryClick(diaryWithTags.diary.id) }
                )
            }
        }
    }
}
