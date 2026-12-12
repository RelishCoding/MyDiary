package com.mydiary.ui.screen.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mydiary.util.DateUtils
import java.time.LocalDate

private val CELL_PITCH = 12.dp
private val MONTH_LABEL_HEIGHT = 18.dp
private val WEEKDAY_LABEL_WIDTH = 14.dp

/**
 * 年度热力图：按周分列、每列 7 天（周一在上），颜色深浅表示当天的日记篇数。
 *
 * 一年 53 周在手机上放不下，所以网格横向滚动，默认停在年末（当年即当前周）。
 * [counts] 的 key 是 `yyyy-MM-dd`，只包含所选年份的数据。
 */
@Composable
fun YearHeatmap(
    year: Int,
    years: List<Int>,
    counts: Map<String, Int>,
    onYearSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val weeks = remember(year) { buildYearWeeks(year) }
    val countsByDate = remember(counts) {
        counts.entries.mapNotNull { (dateStr, count) ->
            try {
                DateUtils.parseDate(dateStr) to count
            } catch (_: Exception) {
                null
            }
        }.toMap()
    }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    val scrollState = rememberScrollState()

    LaunchedEffect(year) {
        selectedDate = null
        // 等布局完成后再滚到年末，否则首次组合时 maxValue 还是 0
        withFrameNanos { }
        scrollState.scrollTo(scrollState.maxValue)
    }

    // years 从新到旧：下标更大的是更早的年份
    val index = years.indexOf(year)
    val canGoOlder = index in 0 until years.lastIndex
    val canGoNewer = index > 0

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { if (canGoOlder) onYearSelected(years[index + 1]) },
                enabled = canGoOlder
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "上一年")
            }
            Text(
                text = "${year}年",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = { if (canGoNewer) onYearSelected(years[index - 1]) },
                enabled = canGoNewer
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "下一年")
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            // 星期标签列
            Column {
                Spacer(modifier = Modifier.height(MONTH_LABEL_HEIGHT))
                listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                    Box(
                        modifier = Modifier.size(width = WEEKDAY_LABEL_WIDTH, height = CELL_PITCH),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Column(modifier = Modifier.horizontalScroll(scrollState)) {
                // 月份标签：落在包含当月 1 号的那一列
                Row(
                    modifier = Modifier.height(MONTH_LABEL_HEIGHT),
                    verticalAlignment = Alignment.Bottom
                ) {
                    weeks.forEach { week ->
                        val monthStart = week.firstOrNull { it?.dayOfMonth == 1 }
                        Box(modifier = Modifier.width(CELL_PITCH)) {
                            if (monthStart != null) {
                                Text(
                                    text = "${monthStart.monthValue}月",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // 格子
                Row {
                    weeks.forEach { week ->
                        Column {
                            week.forEach { date ->
                                HeatCell(
                                    date = date,
                                    count = date?.let { countsByDate[it] } ?: 0,
                                    isFuture = date != null && date.isAfter(today),
                                    isSelected = date != null && date == selectedDate,
                                    onClick = { selectedDate = it }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val selected = selectedDate
        Text(
            text = if (selected == null) {
                "点按方块查看当天的日记篇数"
            } else {
                "${DateUtils.formatDisplay(DateUtils.formatDate(selected))} · ${countsByDate[selected] ?: 0} 篇"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "少",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
            Spacer(modifier = Modifier.width(4.dp))
            listOf(0, 1, 2, 3).forEach { level ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 1.dp)
                        .size(10.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(heatColor(level))
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "多",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
private fun HeatCell(
    date: LocalDate?,
    count: Int,
    isFuture: Boolean,
    isSelected: Boolean,
    onClick: (LocalDate) -> Unit
) {
    // 年首之前的补位与未来日期都只占位，不画色块
    if (date == null || isFuture) {
        Spacer(modifier = Modifier.size(CELL_PITCH))
        return
    }
    Box(
        modifier = Modifier
            .size(CELL_PITCH)
            .padding(1.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(heatColor(count))
            .then(
                if (isSelected) {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(2.dp))
                } else {
                    Modifier
                }
            )
            .clickable { onClick(date) }
    )
}

@Composable
private fun heatColor(count: Int): Color {
    val primary = MaterialTheme.colorScheme.primary
    return when {
        count <= 0 -> MaterialTheme.colorScheme.surfaceVariant
        count == 1 -> primary.copy(alpha = 0.4f)
        count == 2 -> primary.copy(alpha = 0.7f)
        else -> primary
    }
}

/**
 * 把一年摊成「周 × 7」的列：周一在上，年首之前与年末之后用 null 补齐。
 * 每周最多包含一个「1 号」，月份标签据此定位。
 */
private fun buildYearWeeks(year: Int): List<List<LocalDate?>> {
    val firstDay = LocalDate.of(year, 1, 1)
    val startOffset = firstDay.dayOfWeek.value - 1   // 周一 = 0
    val cells = MutableList<LocalDate?>(startOffset) { null }
    for (i in 0 until firstDay.lengthOfYear()) {
        cells.add(firstDay.plusDays(i.toLong()))
    }
    while (cells.size % 7 != 0) {
        cells.add(null)
    }
    return cells.chunked(7)
}
