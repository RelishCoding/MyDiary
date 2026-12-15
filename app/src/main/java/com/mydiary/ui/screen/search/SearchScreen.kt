package com.mydiary.ui.screen.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.mydiary.ui.components.DiaryCard
import com.mydiary.ui.components.EmptyState

/**
 * @param onDiaryClick 点击某条搜索结果，参数为日记 id 与当前关键词。
 * 关键词会带进阅读页，让正文里的匹配处也能高亮并逐处跳转。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onDiaryClick: (Long, String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val keyword = query.trim()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("搜索日记") },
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
            // Search bar
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::updateQuery,
                placeholder = { Text("搜索标题或内容...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = viewModel::clearQuery) {
                            Icon(Icons.Default.Clear, contentDescription = "清除")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                singleLine = true
            )

            // Results
            if (query.isBlank()) {
                EmptyState(
                    icon = Icons.Default.Search,
                    title = "输入关键词搜索",
                    subtitle = "支持搜索日记标题和正文内容"
                )
            } else if (results.items.isEmpty()) {
                if (results.keyword != keyword) {
                    // 还在防抖或查询中，结果还没回来
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    EmptyState(
                        icon = Icons.Default.Search,
                        title = "没有找到相关日记",
                        subtitle = "换个关键词试试吧"
                    )
                }
            } else {
                Text(
                    text = if (results.truncated) {
                        "找到 ${results.items.size}+ 篇日记，仅显示前 ${results.items.size} 篇"
                    } else {
                        "找到 ${results.items.size} 篇日记"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(results.items, key = { it.diary.id }) { diaryWithTags ->
                        DiaryCard(
                            diaryWithTags = diaryWithTags,
                            onClick = { onDiaryClick(diaryWithTags.diary.id, keyword) },
                            searchKeyword = keyword
                        )
                    }
                }
            }
        }
    }
}
