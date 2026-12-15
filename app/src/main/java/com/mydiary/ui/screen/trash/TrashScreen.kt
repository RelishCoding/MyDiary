package com.mydiary.ui.screen.trash

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mydiary.data.db.DiaryWithTags
import com.mydiary.data.settings.TrashRetention
import com.mydiary.ui.components.EmptyState
import com.mydiary.util.DateUtils
import com.mydiary.util.TrashCleanup

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    onBack: () -> Unit,
    viewModel: TrashViewModel = hiltViewModel()
) {
    val diaries by viewModel.trashedDiaries.collectAsStateWithLifecycle()
    val retention by viewModel.retention.collectAsStateWithLifecycle()
    val purgedCount by viewModel.purgedCount.collectAsStateWithLifecycle()
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }
    var showEmptyConfirm by remember { mutableStateOf(false) }
    var showRetentionDialog by remember { mutableStateOf(false) }
    // 剩余天数按进入页面时的时刻算，不做实时刷新：保留期以天为单位，秒级变化没有意义
    val now = remember { System.currentTimeMillis() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("回收站") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (diaries.isNotEmpty()) {
                        IconButton(onClick = { showEmptyConfirm = true }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "清空回收站")
                        }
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
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 说明区在两个分支外面：列表被自动清理成空时，这段说明是用户唯一的线索
            TrashHeader(
                retention = retention,
                purgedCount = purgedCount,
                onRetentionClick = { showRetentionDialog = true },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )

            if (diaries.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.Delete,
                    title = "回收站是空的",
                    subtitle = "删除的日记会先放到这里\n可以随时恢复，也可以彻底删除",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(diaries, key = { it.diary.id }) { diaryWithTags ->
                        TrashedDiaryItem(
                            diaryWithTags = diaryWithTags,
                            retentionDays = retention.days,
                            now = now,
                            onRestore = { viewModel.restore(diaryWithTags.diary.id) },
                            onDelete = { pendingDeleteId = diaryWithTags.diary.id }
                        )
                    }
                }
            }
        }
    }

    // 彻底删除单篇
    pendingDeleteId?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("彻底删除") },
            text = { Text("彻底删除后无法恢复，确定继续吗？") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePermanently(id)
                    pendingDeleteId = null
                }) { Text("彻底删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) { Text("取消") }
            }
        )
    }

    // 清空回收站
    if (showEmptyConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyConfirm = false },
            title = { Text("清空回收站") },
            text = { Text("将彻底删除回收站中的全部 ${diaries.size} 篇日记，且无法恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.emptyTrash()
                    showEmptyConfirm = false
                }) { Text("清空", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyConfirm = false }) { Text("取消") }
            }
        )
    }

    // 保留时长选择
    if (showRetentionDialog) {
        TrashRetentionDialog(
            current = retention,
            onSelect = { option ->
                viewModel.setRetention(option)
                showRetentionDialog = false
            },
            onDismiss = { showRetentionDialog = false }
        )
    }
}

/**
 * 回收站顶部的说明区：保留时长入口 + 本次自动清理的结果。
 *
 * 列表为空时也要显示——刚被自动清理完时列表就是空的，没有这段说明用户会以为日记丢了。
 */
@Composable
private fun TrashHeader(
    retention: TrashRetention,
    purgedCount: Int,
    onRetentionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "回收站中的日记不会出现在首页、搜索、统计和导出中。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (retention == TrashRetention.NEVER) {
                "保留时长：从不自动清理（点击修改）"
            } else {
                "保留时长：超过 ${retention.label}自动清理（点击修改）"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onRetentionClick)
                .padding(vertical = 4.dp)
        )
        if (purgedCount > 0) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "已自动清理 $purgedCount 篇超过保留期的日记，无法恢复",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/** 保留时长单选弹窗；点整行或点单选圈都是选中并关闭 */
@Composable
private fun TrashRetentionDialog(
    current: TrashRetention,
    onSelect: (TrashRetention) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("保留时长") },
        text = {
            Column {
                TrashRetention.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = current == option,
                            onClick = { onSelect(option) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = option.label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "超过保留期的日记会在下次打开 APP 或进入回收站时被彻底删除，无法恢复。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun TrashedDiaryItem(
    diaryWithTags: DiaryWithTags,
    retentionDays: Int,
    now: Long,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    val diary = diaryWithTags.diary
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${diary.date}  ${DateUtils.getWeekDay(diary.date)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (diary.mood.isNotEmpty()) {
                        Text(text = diary.mood, style = MaterialTheme.typography.titleLarge)
                    }
                    if (diary.weather.isNotEmpty()) {
                        Text(text = diary.weather, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }

            if (diary.title.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = diary.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = diary.content.ifBlank { "（无内容）" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))
            val deletedAt = diary.deletedAt
            val deletedText = deletedAt?.let { "删除于 ${DateUtils.formatDateTime(it)}" } ?: "已删除"
            // deletedAt 为空时不显示剩余时间：这类行不参与自动清理（DAO 里跳过），也无从计算年龄
            val remainText = deletedAt?.let { stamp ->
                when (val days = TrashCleanup.daysRemaining(stamp, retentionDays, now)) {
                    null -> ""
                    0 -> " · 已到期，下次打开时自动清理"
                    else -> " · 还剩 $days 天自动清理"
                }
            }.orEmpty()
            Text(
                text = deletedText + remainText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onRestore) { Text("恢复") }
                TextButton(onClick = onDelete) {
                    Text("彻底删除", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
