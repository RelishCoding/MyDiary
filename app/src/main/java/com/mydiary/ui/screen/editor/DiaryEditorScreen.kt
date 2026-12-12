package com.mydiary.ui.screen.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mydiary.util.Constants
import com.mydiary.util.DateUtils
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun DiaryEditorScreen(
    onBack: () -> Unit,
    viewModel: DiaryEditorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var showFullscreenEditor by remember { mutableStateOf(false) }
    val pageScrollState = rememberScrollState()
    val density = androidx.compose.ui.platform.LocalDensity.current

    // 有未保存改动时，返回键与左上角按钮都要先确认，避免写了半天直接丢掉
    val requestBack = {
        if (state.isDirty) showExitDialog = true else onBack()
    }
    // 全屏编辑自己会处理返回键，此时不要抢
    BackHandler(enabled = state.isDirty && !showFullscreenEditor) {
        showExitDialog = true
    }

    // When content changes (user typing), scroll the page so the content text field
    // area stays visible and centered as much as possible within the viewport.
    LaunchedEffect(state.content) {
        // Approximate vertical offset of the content field within the Column:
        // date card (~72dp) + spacer(16) + title field (~56dp) + spacer(16) ≈ 160dp
        val contentOffsetPx = with(density) { 160.dp.toPx() }.toInt()
        val contentHeightPx = with(density) { 450.dp.toPx() }.toInt()
        val contentCenter = contentOffsetPx + contentHeightPx / 2
        val target = (contentCenter - pageScrollState.viewportSize / 2)
            .coerceIn(0, pageScrollState.maxValue)
        // Only scroll if content field center is off by more than ~100px from viewport center
        val currentCenter = pageScrollState.value + pageScrollState.viewportSize / 2
        if (kotlin.math.abs(currentCenter - contentCenter) > 100) {
            pageScrollState.animateScrollTo(target)
        }
    }

    // Navigate back when saved, deleted or discarded
    LaunchedEffect(state.isSaved, state.isDeleted, state.isDiscarded) {
        if (state.isSaved || state.isDeleted || state.isDiscarded) {
            onBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (state.id > 0) "编辑日记" else "写日记")
                },
                navigationIcon = {
                    IconButton(onClick = requestBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (state.id > 0) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "删除")
                        }
                    }
                    IconButton(
                        onClick = { viewModel.save() },
                        enabled = state.title.isNotBlank() || state.content.isNotBlank()
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "保存")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (!state.isLoaded) {
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(pageScrollState)
                .padding(16.dp)
        ) {
            // 草稿恢复提示
            if (state.draftRestored) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "已恢复上次未保存的草稿",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.discardRestoredDraft() }) {
                            Text("丢弃")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Date selector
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
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "日期",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    TextButton(onClick = { showDatePicker = true }) {
                        Text(
                            text = "${DateUtils.formatDisplay(state.date)}  ${DateUtils.getWeekDay(state.date)}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // 日期不是今天时明确提示，避免没注意到日记被写到了别的日期
            val today = DateUtils.today()
            if (state.date != today) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.date < today) "正在补写过去的日记" else "正在写未来日期的日记",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Title
            OutlinedTextField(
                value = state.title,
                onValueChange = viewModel::updateTitle,
                label = { Text("标题") },
                placeholder = { Text("给今天起个标题...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Content
            OutlinedTextField(
                value = state.content,
                onValueChange = viewModel::updateContent,
                label = { Text("正文") },
                placeholder = { Text("写下今天的故事...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(450.dp),
                keyboardOptions = KeyboardOptions.Default,
                trailingIcon = {
                    IconButton(onClick = { showFullscreenEditor = true }) {
                        Icon(Icons.Default.Fullscreen, contentDescription = "全屏编辑")
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Mood selector
            Text(
                text = "心情",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            // 导入的备份可能带着内置列表之外的心情（ImportUtils 不校验取值），这类值得补一个已选中的
            // chip：否则用户在编辑页看不到当前心情，而 updateMood 是 toggle，点任何内置 chip 只会把它
            // 覆盖掉，既留不住也清不掉。补进来的 chip 再点一次即可清除。
            val moodOptions = Constants.MOODS + listOfNotNull(
                state.mood.takeIf { it.isNotBlank() && it !in Constants.MOODS }
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                moodOptions.forEach { mood ->
                    FilterChip(
                        selected = state.mood == mood,
                        onClick = { viewModel.updateMood(mood) },
                        label = {
                            Text(
                                text = mood,
                                style = MaterialTheme.typography.titleLarge,
                                // 补进来的值可能是任意字符串，限制宽度并省略，避免撑破这一行
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 96.dp)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Weather selector
            Text(
                text = "天气",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            // 天气同理：备份里的列表外取值同样要显示成已选中的 chip
            val weatherOptions = Constants.WEATHERS + listOfNotNull(
                state.weather.takeIf { it.isNotBlank() && it !in Constants.WEATHERS }
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weatherOptions.forEach { weather ->
                    FilterChip(
                        selected = state.weather == weather,
                        onClick = { viewModel.updateWeather(weather) },
                        label = {
                            Text(
                                text = weather,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 96.dp)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Tags
            Text(
                text = "标签",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (allTags.isEmpty()) {
                Text(
                    text = "还没有标签，去标签页创建吧",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    allTags.forEach { tag ->
                        val isSelected = tag.id in state.selectedTagIds
                        val color = try {
                            Color(android.graphics.Color.parseColor(tag.color))
                        } catch (_: Exception) {
                            MaterialTheme.colorScheme.primary
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.toggleTag(tag.id) },
                            label = { Text(tag.name) },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color.copy(alpha = 0.2f),
                                selectedLabelColor = color
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // Date picker dialog
    if (showDatePicker) {
        val initialDate = DateUtils.parseDate(state.date)
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialDate
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val newDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                            viewModel.updateDate(DateUtils.formatDate(newDate))
                        }
                        showDatePicker = false
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Delete confirmation dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("删除日记") },
            text = { Text("确定要删除这篇日记吗？删除后会移入回收站，可随时恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.delete()
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("取消") }
            }
        )
    }

    // Unsaved changes confirmation
    if (showExitDialog) {
        val canSave = state.title.isNotBlank() || state.content.isNotBlank()
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("有未保存的修改") },
            text = { Text("这篇日记还有未保存的内容，直接退出将会丢失。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        viewModel.save()
                    },
                    enabled = canSave
                ) { Text("保存") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showExitDialog = false
                        viewModel.discardChanges()
                    }) { Text("放弃", color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { showExitDialog = false }) { Text("取消") }
                }
            }
        )
    }

    // Fullscreen content editor
    if (showFullscreenEditor) {
        FullscreenContentEditor(
            content = state.content,
            onContentChange = viewModel::updateContent,
            onDismiss = { showFullscreenEditor = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullscreenContentEditor(
    content: String,
    onContentChange: (String) -> Unit,
    onDismiss: () -> Unit
) {
    // Use a full-screen overlay (not Dialog) so that imePadding works correctly.
    // Dialog has its own window which breaks IME inset propagation.
    androidx.activity.compose.BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "编辑正文",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${content.length} 字",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "退出全屏"
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.FullscreenExit, contentDescription = "退出全屏")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                AutoScrollContentTextField(
                    text = content,
                    onTextChange = onContentChange,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * A scrollable text field that keeps the cursor line centered in the viewport.
 *
 * Uses [BasicTextField] with a manual [androidx.compose.foundation.ScrollState] so we can
 * animate scrolling to the cursor's line whenever the selection changes. This solves the
 * problem where the default OutlinedTextField only brings the cursor "just into view"
 * (at the bottom edge), forcing the user to manually scroll down.
 */
@Composable
private fun AutoScrollContentTextField(
    text: String,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "写下今天的故事...",
    enabled: Boolean = true
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var textFieldValue by remember { mutableStateOf(TextFieldValue(text)) }
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var viewportHeightPx by remember { mutableStateOf(0) }

    // Sync external text changes (e.g. from ViewModel) into the TextFieldValue
    LaunchedEffect(text) {
        if (text != textFieldValue.text) {
            textFieldValue = TextFieldValue(
                text = text,
                selection = androidx.compose.ui.text.TextRange(text.length)
            )
        }
    }

    // Auto-scroll to keep cursor line centered whenever the cursor moves
    LaunchedEffect(textFieldValue.selection, layoutResult, viewportHeightPx) {
        val layout = layoutResult ?: return@LaunchedEffect
        if (viewportHeightPx <= 0) return@LaunchedEffect
        val cursorOffset = textFieldValue.selection.min
        val line = layout.getLineForOffset(cursorOffset)
        val lineTop = layout.getLineTop(line)
        val lineBottom = layout.getLineBottom(line)
        val lineHeight = lineBottom - lineTop
        // Target scroll position so the cursor line sits in the vertical center
        val targetScroll = ((lineTop + lineHeight / 2) - viewportHeightPx / 2)
            .coerceAtLeast(0f)
            .toInt()
        // Only animate if the cursor line is not already near the center
        val currentCenter = scrollState.value + viewportHeightPx / 2
        val cursorCenter = (lineTop + lineHeight / 2).toInt()
        if (kotlin.math.abs(currentCenter - cursorCenter) > viewportHeightPx / 4) {
            scope.launch {
                scrollState.animateScrollTo(targetScroll)
            }
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { viewportHeightPx = it.height }
    ) {
        // Placeholder
        if (text.isEmpty()) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
        BasicTextField(
            value = textFieldValue,
            onValueChange = { newTfv ->
                textFieldValue = newTfv
                onTextChange(newTfv.text)
            },
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState),
            enabled = enabled,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions.Default,
            singleLine = false,
            onTextLayout = { layoutResult = it }
        )
    }
}
