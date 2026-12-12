package com.mydiary.ui.screen.statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mydiary.util.DateUtils
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    onBack: () -> Unit,
    viewModel: StatisticsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var showFromDatePicker by remember { mutableStateOf(false) }
    var showToDatePicker by remember { mutableStateOf(false) }
    var fromDate by remember { mutableStateOf<String?>(null) }
    var toDate by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("日记统计") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // ── 日期范围筛选 ──
            Text(
                text = "时间范围",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showFromDatePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = fromDate?.let { DateUtils.formatDisplay(it) } ?: "起始日期",
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = { showToDatePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = toDate?.let { DateUtils.formatDisplay(it) } ?: "截止日期",
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.filterByDateRange(fromDate, toDate) },
                    modifier = Modifier.weight(1f)
                ) { Text("统计") }

                if (state.isFiltered) {
                    OutlinedButton(
                        onClick = {
                            fromDate = null
                            toDate = null
                            viewModel.loadAll()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("重置")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── 总数统计 ──
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = state.dateRangeLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${state.totalCount}",
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "篇日记",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            StreakSection(state.streak)

            Spacer(modifier = Modifier.height(24.dp))

            WordSection(state.wordStats)

            Spacer(modifier = Modifier.height(24.dp))

            MoodSection(state)

            Spacer(modifier = Modifier.height(24.dp))

            WeatherSection(state)

            Spacer(modifier = Modifier.height(24.dp))

            TagSection(state)

            Spacer(modifier = Modifier.height(24.dp))

            HeatmapSection(state = state, onYearSelected = viewModel::selectYear)
        }
    }

    // ── 日期选择器 ──
    if (showFromDatePicker) {
        DatePickerSheet(
            onConfirm = { dateStr ->
                fromDate = dateStr
                showFromDatePicker = false
            },
            onDismiss = { showFromDatePicker = false }
        )
    }
    if (showToDatePicker) {
        DatePickerSheet(
            onConfirm = { dateStr ->
                toDate = dateStr
                showToDatePicker = false
            },
            onDismiss = { showToDatePicker = false }
        )
    }
}

/** 连续写作：始终基于全部日记，筛选范围只影响下面按范围统计的分区 */
@Composable
private fun StreakSection(streak: StreakStats) {
    StatSectionTitle(title = "连续写作", note = "基于全部日记，不受上面的时间范围影响")
    Spacer(modifier = Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MetricCard(
            title = "写作天数",
            value = "${streak.writingDays} 天",
            modifier = Modifier.weight(1f)
        )
        MetricCard(
            title = "当前连续",
            value = "${streak.currentStreak} 天",
            modifier = Modifier.weight(1f)
        )
        MetricCard(
            title = "最长连续",
            value = "${streak.longestStreak} 天",
            caption = streak.longestStreakEnd?.let { "截至 ${DateUtils.formatShortDisplay(it)}" },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun WordSection(stats: WordStats) {
    StatSectionTitle(title = "字数统计", note = "只算正文，不含标题与空白字符")
    Spacer(modifier = Modifier.height(12.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MetricCard(
            title = "总字数",
            value = "${stats.totalChars}",
            modifier = Modifier.weight(1f)
        )
        MetricCard(
            title = "平均每篇",
            value = "${stats.averageChars}",
            modifier = Modifier.weight(1f)
        )
        MetricCard(
            title = "单篇最多",
            value = "${stats.longestChars}",
            caption = stats.longestDate?.let { DateUtils.formatShortDisplay(it) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MoodSection(state: StatisticsState) {
    if (state.moodCounts.isNotEmpty()) {
        StatSectionTitle(title = "心情统计")
        Spacer(modifier = Modifier.height(12.dp))

        val maxCount = state.moodCounts.values.maxOrNull() ?: 1
        state.moodCounts.forEach { (mood, count) ->
            StatBarRow(label = mood, count = count, maxCount = maxCount)
            Spacer(modifier = Modifier.height(10.dp))
        }
    } else if (state.isLoaded && state.totalCount > 0) {
        EmptyStatHint("暂无心情数据")
    }
}

@Composable
private fun WeatherSection(state: StatisticsState) {
    if (state.weatherCounts.isNotEmpty()) {
        StatSectionTitle(title = "天气统计")
        Spacer(modifier = Modifier.height(12.dp))

        val maxCount = state.weatherCounts.values.maxOrNull() ?: 1
        state.weatherCounts.forEach { (weather, count) ->
            StatBarRow(label = weather, count = count, maxCount = maxCount)
            Spacer(modifier = Modifier.height(10.dp))
        }
    } else if (state.isLoaded && state.totalCount > 0) {
        EmptyStatHint("暂无天气数据")
    }
}

@Composable
private fun TagSection(state: StatisticsState) {
    if (state.tagCounts.isNotEmpty()) {
        StatSectionTitle(title = "标签统计")
        Spacer(modifier = Modifier.height(12.dp))

        val maxCount = state.tagCounts.maxOf { it.count }
        state.tagCounts.forEach { stat ->
            TagStatRow(stat = stat, maxCount = maxCount)
            Spacer(modifier = Modifier.height(10.dp))
        }
    } else if (state.isLoaded && state.totalCount > 0) {
        EmptyStatHint("暂无标签数据")
    }
}

@Composable
private fun HeatmapSection(state: StatisticsState, onYearSelected: (Int) -> Unit) {
    StatSectionTitle(title = "年度热力图", note = "基于全部日记，不受上面的时间范围影响")
    Spacer(modifier = Modifier.height(12.dp))
    YearHeatmap(
        year = state.heatmapYear,
        years = state.heatmapYears,
        counts = state.heatmapCounts,
        onYearSelected = onYearSelected
    )
}

@Composable
private fun EmptyStatHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.outline
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerSheet(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                datePickerState.selectedDateMillis?.let { millis ->
                    val date = Instant.ofEpochMilli(millis)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                    onConfirm(DateUtils.formatDate(date))
                }
            }) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}
