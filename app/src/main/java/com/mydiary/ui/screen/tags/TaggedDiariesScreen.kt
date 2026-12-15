package com.mydiary.ui.screen.tags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mydiary.ui.components.DiaryCard
import com.mydiary.ui.components.EmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaggedDiariesScreen(
    onBack: () -> Unit,
    onDiaryClick: (Long) -> Unit,
    viewModel: TaggedDiariesViewModel = hiltViewModel()
) {
    val diaries by viewModel.diaries.collectAsStateWithLifecycle()
    val tagName = viewModel.tagName

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (tagName.isNotEmpty()) tagName else "标签日记") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (diaries.isEmpty()) {
            EmptyState(
                icon = Icons.AutoMirrored.Filled.MenuBook,
                title = "这个标签下还没有日记",
                subtitle = "去给日记加上这个标签吧",
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(diaries, key = { it.diary.id }) { diaryWithTags ->
                    DiaryCard(
                        diaryWithTags = diaryWithTags,
                        onClick = { onDiaryClick(diaryWithTags.diary.id) }
                    )
                }
            }
        }
    }
}
