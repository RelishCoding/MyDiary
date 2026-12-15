package com.mydiary.ui.screen.viewer

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mydiary.data.db.DiaryWithTags
import com.mydiary.ui.components.findKeywordMatches
import com.mydiary.ui.components.highlightKeyword
import com.mydiary.ui.components.tagColor
import com.mydiary.util.DateUtils

/** 正文为空时显示的占位文案。搜索匹配也按它算，保证计数与高亮一致。 */
private const val NO_CONTENT_TEXT = "（无内容）"

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun DiaryViewerScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    keyword: String = "",
    viewModel: DiaryViewerViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // 从搜索页带过来的关键词：正文里所有匹配处都高亮，并可在多处匹配间跳转。
    // 日记内容变了（编辑后返回）匹配位置会重算，序号回到第一处。
    val content = state.diary?.diary?.content?.ifBlank { NO_CONTENT_TEXT }.orEmpty()
    val matches = remember(content, keyword) { findKeywordMatches(content, keyword) }
    var currentMatch by remember(content, keyword) { mutableIntStateOf(0) }

    // Refresh diary data when returning to this screen (e.g. after editing)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("阅读日记") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (matches.isNotEmpty()) {
                        Text(
                            text = "${currentMatch + 1}/${matches.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(
                            onClick = { currentMatch = (currentMatch - 1 + matches.size) % matches.size }
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "上一个匹配")
                        }
                        IconButton(
                            onClick = { currentMatch = (currentMatch + 1) % matches.size }
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "下一个匹配")
                        }
                    }
                    if (state.diary != null) {
                        IconButton(onClick = { onEdit(state.diary!!.diary.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "编辑")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (!state.isLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val diaryWithTags = state.diary
        if (diaryWithTags == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "日记不存在",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            return@Scaffold
        }

        DiaryViewerContent(
            diaryWithTags = diaryWithTags,
            keyword = keyword,
            matches = matches,
            currentMatch = currentMatch,
            onEdit = { onEdit(diaryWithTags.diary.id) },
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun DiaryViewerContent(
    diaryWithTags: DiaryWithTags,
    keyword: String,
    matches: List<IntRange>,
    currentMatch: Int,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val diary = diaryWithTags.diary
    val scrollState = rememberScrollState()
    var showHint by remember { mutableStateOf(false) }
    var contentLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    // 正文在滚动内容里的纵向位置，用来把匹配行换算成 scrollState 的目标值
    var contentTop by remember { mutableFloatStateOf(0f) }
    // 可视区域高度（滚动容器自身的高度）
    var viewportHeight by remember { mutableIntStateOf(0) }

    // 切换当前匹配时把那一行滚到可视区域靠上三分之一处，避免贴着顶栏
    LaunchedEffect(currentMatch, matches, contentLayout, contentTop, viewportHeight) {
        val layout = contentLayout ?: return@LaunchedEffect
        val range = matches.getOrNull(currentMatch) ?: return@LaunchedEffect
        if (contentTop <= 0f || viewportHeight <= 0) return@LaunchedEffect
        val line = layout.getLineForOffset(range.first)
        val target = contentTop + layout.getLineTop(line) - viewportHeight / 3f
        scrollState.animateScrollTo(target.toInt().coerceIn(0, scrollState.maxValue))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .onGloballyPositioned { viewportHeight = it.size.height }
            .padding(16.dp)
    ) {
        // Date / mood / weather row
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${DateUtils.formatDisplay(diary.date)}  ${DateUtils.getWeekDay(diary.date)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (diary.mood.isNotEmpty()) {
                        Text(text = diary.mood, style = MaterialTheme.typography.headlineMedium)
                    }
                    if (diary.weather.isNotEmpty()) {
                        Text(text = diary.weather, style = MaterialTheme.typography.headlineMedium)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Title
        if (diary.title.isNotBlank()) {
            Text(
                text = highlightKeyword(diary.title, keyword),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Tags
        if (diaryWithTags.tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                diaryWithTags.tags.forEach { tag ->
                    val color = tagColor(tag.color, MaterialTheme.colorScheme.primary)
                    AssistChip(
                        onClick = {},
                        label = {
                            Text(
                                text = tag.name,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = color.copy(alpha = 0.15f),
                            labelColor = color
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Content — double tap to edit
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { contentTop = it.positionInParent().y }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { onEdit() },
                        onTap = { showHint = true }
                    )
                }
        ) {
            Text(
                text = highlightKeyword(
                    text = diary.content.ifBlank { NO_CONTENT_TEXT },
                    keyword = keyword,
                    activeMatchIndex = currentMatch
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                onTextLayout = { contentLayout = it },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (showHint) {
            Text(
                text = "双击正文可进入编辑",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}
