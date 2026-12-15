package com.mydiary.ui.screen.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mydiary.data.db.TagEntity
import com.mydiary.ui.components.DatePickerSheet
import com.mydiary.ui.components.tagColor
import com.mydiary.util.Constants
import com.mydiary.util.DateUtils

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
    var showMetaSheet by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    // 键盘弹起时把日期卡、提示行、摘要条和标题都收成一行，把高度让给正文。
    // 注意：WindowInsets.getBottom(density) 返回的是像素，不是 dp
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val imeVisible = imeBottomPx > 0
    val imeBottom = with(density) { imeBottomPx.toDp() }
    // 键盘弹起后标题只显示一行，点一下才展开成完整输入框。
    // 只要标题框持有焦点就保持展开：否则直接点标题时键盘一弹起，标题框会被条件渲染移除，
    // 焦点丢失又带着键盘收回去，然后标题框再出现，来回闪烁
    var titleEditing by remember { mutableStateOf(false) }
    val titleFocusRequester = remember { FocusRequester() }
    // 标题框刚组合出来时会先报告一次「未聚焦」，只有真的拿到过焦点再失去才收起
    var titleEverFocused by remember { mutableStateOf(false) }

    LaunchedEffect(titleEditing) {
        if (titleEditing) {
            titleFocusRequester.requestFocus()
        } else {
            titleEverFocused = false
        }
    }

    // 有未保存改动时，返回键与左上角按钮都要先确认，避免写了半天直接丢掉
    val requestBack = {
        if (state.isDirty) showExitDialog = true else onBack()
    }
    // 全屏编辑自己会处理返回键，此时不要抢
    BackHandler(enabled = state.isDirty && !showFullscreenEditor) {
        showExitDialog = true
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

        // 心情 / 天气 / 标签的当前值摘要：键盘收起时显示在摘要条里，弹起时并进一行信息条
        val hasMeta = state.mood.isNotBlank() ||
            state.weather.isNotBlank() ||
            state.selectedTagIds.isNotEmpty()
        val metaSummary = if (hasMeta) {
            buildList {
                state.mood.takeIf { it.isNotBlank() }?.let { add(it) }
                state.weather.takeIf { it.isNotBlank() }?.let { add(it) }
                val tagNames = allTags
                    .filter { it.id in state.selectedTagIds }
                    .joinToString("、") { it.name }
                if (tagNames.isNotEmpty()) add(tagNames)
            }.joinToString("  ")
        } else {
            "添加心情、天气和标签"
        }
        val dateInfo = "${DateUtils.formatDisplay(state.date)}  ${DateUtils.getWeekDay(state.date)}"
        val compactInfo = if (hasMeta) "$dateInfo  ·  $metaSummary" else dateInfo

        // 页面本身不滚动：正文区独占剩余高度，键盘弹起时由底部内边距压缩。
        // 不能用 padding(innerPadding) + imePadding()：imePadding 给的是「屏幕底到键盘顶边」
        // 的距离，本身已包含导航栏，Scaffold 的 innerPadding 又把导航栏算了一遍，
        // 两处相加就会在正文框和键盘之间多出一块空白。底部只取两者较大值。
        val layoutDirection = LocalLayoutDirection.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    bottom = maxOf(innerPadding.calculateBottomPadding(), imeBottom)
                )
                // 键盘弹起时上下留白减半，再让出 16dp 给正文
                .padding(horizontal = 16.dp, vertical = if (imeVisible) 8.dp else 16.dp)
        ) {
            // 草稿恢复提示（键盘弹起时收起，先把高度让给正文；收起键盘后仍可丢弃）
            if (state.draftRestored && !imeVisible) {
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

            if (imeVisible) {
                // 键盘弹起：日期与心情/天气/标签压成一行，整行可点开面板
                Text(
                    text = compactInfo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showMetaSheet = true }
                        .padding(vertical = 2.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
            } else {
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
            }

            // Title：键盘弹起且焦点不在标题时收成一行，正文区因此再多出一截高度
            if (!imeVisible || titleEditing) {
                OutlinedTextField(
                    value = state.title,
                    onValueChange = viewModel::updateTitle,
                    label = { Text("标题") },
                    placeholder = { Text("给今天起个标题...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocusRequester)
                        // 只有真的拿到过焦点再失去（点了正文）才收起：
                        // 刚展开时 Compose 会先报告一次未聚焦，直接当成失焦会立刻收回去
                        .onFocusChanged {
                            if (it.isFocused) {
                                titleEverFocused = true
                                // 键盘弹起后标题框必须继续显示，否则焦点会随组件被移除一起丢
                                titleEditing = true
                            } else if (titleEverFocused) {
                                titleEverFocused = false
                                titleEditing = false
                            }
                        },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(if (imeVisible) 8.dp else 16.dp))
            } else {
                Text(
                    text = state.title.ifBlank { "添加标题" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.title.isBlank()) {
                        MaterialTheme.colorScheme.outline
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { titleEditing = true }
                        .padding(vertical = 4.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Content
            OutlinedTextField(
                value = state.content,
                onValueChange = viewModel::updateContent,
                label = { Text("正文") },
                placeholder = { Text("写下今天的故事...") },
                // 占满剩余高度：写死 450dp 时矮屏放不下、大屏又只占一半；
                // 页面不滚动后也不会再有框内 / 框外两层滚动互相卡住的问题
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 140.dp),
                keyboardOptions = KeyboardOptions.Default,
                trailingIcon = {
                    IconButton(onClick = { showFullscreenEditor = true }) {
                        Icon(Icons.Default.Fullscreen, contentDescription = "全屏编辑")
                    }
                }
            )

            if (!imeVisible) {
                Spacer(modifier = Modifier.height(12.dp))

                // 心情 / 天气 / 标签收进底部面板，这里只留一行当前值作为入口
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showMetaSheet = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = metaSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasMeta) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }

    // 心情 / 天气 / 标签面板
    if (showMetaSheet) {
        EditorMetaSheet(
            mood = state.mood,
            weather = state.weather,
            selectedTagIds = state.selectedTagIds,
            allTags = allTags,
            onMoodClick = viewModel::updateMood,
            onWeatherClick = viewModel::updateWeather,
            onTagClick = viewModel::toggleTag,
            onDismiss = { showMetaSheet = false }
        )
    }

    // Date picker dialog
    if (showDatePicker) {
        DatePickerSheet(
            initialDate = state.date,
            onConfirm = { viewModel.updateDate(it) },
            onDismiss = { showDatePicker = false }
        )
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
    var textFieldValue by remember { mutableStateOf(TextFieldValue(text)) }
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }

    // Sync external text changes (e.g. from ViewModel) into the TextFieldValue
    LaunchedEffect(text) {
        if (text != textFieldValue.text) {
            textFieldValue = TextFieldValue(
                text = text,
                selection = androidx.compose.ui.text.TextRange(text.length)
            )
        }
    }

    // 光标行贴近视口上下边缘时才滚动：原先是「只要偏离中心超过 1/4 视口就把光标行拉到正中」，
    // 在长文里点一下靠下的位置想接着写，页面会立刻跳走，拖选文字时也跳
    LaunchedEffect(textFieldValue.selection, layoutResult, viewportHeightPx) {
        val layout = layoutResult ?: return@LaunchedEffect
        if (viewportHeightPx <= 0) return@LaunchedEffect
        val cursorOffset = textFieldValue.selection.min
        val line = layout.getLineForOffset(cursorOffset)
        val lineTop = layout.getLineTop(line)
        val lineBottom = layout.getLineBottom(line)
        val margin = viewportHeightPx * 0.15f
        val viewportTop = scrollState.value
        val viewportBottom = viewportTop + viewportHeightPx
        val target = when {
            // 快出下边界：把光标行放到视口靠下六成处，下方还能看到几行下文
            lineBottom > viewportBottom - margin -> lineBottom - viewportHeightPx * 0.6f
            // 快出上边界：把光标行放到视口靠上两成处
            lineTop < viewportTop + margin -> lineTop - viewportHeightPx * 0.2f
            else -> return@LaunchedEffect
        }
        scrollState.animateScrollTo(target.toInt().coerceAtLeast(0))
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

/**
 * 心情 / 天气 / 标签面板。
 *
 * 这三块原先排在正文框下方：写完正文要滚过整块正文才能选到，键盘弹起时又全在键盘后面。
 * 收进底部面板后正文区可以独占剩余高度，选完点面板外或返回即回到正文。
 */
@OptIn(
    ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)
@Composable
private fun EditorMetaSheet(
    mood: String,
    weather: String,
    selectedTagIds: Set<Long>,
    allTags: List<TagEntity>,
    onMoodClick: (String) -> Unit,
    onWeatherClick: (String) -> Unit,
    onTagClick: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 32.dp)
        ) {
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
                mood.takeIf { it.isNotBlank() && it !in Constants.MOODS }
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                moodOptions.forEach { option ->
                    FilterChip(
                        selected = mood == option,
                        onClick = { onMoodClick(option) },
                        label = {
                            Text(
                                text = option,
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

            Text(
                text = "天气",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            // 天气同理：备份里的列表外取值同样要显示成已选中的 chip
            val weatherOptions = Constants.WEATHERS + listOfNotNull(
                weather.takeIf { it.isNotBlank() && it !in Constants.WEATHERS }
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weatherOptions.forEach { option ->
                    FilterChip(
                        selected = weather == option,
                        onClick = { onWeatherClick(option) },
                        label = {
                            Text(
                                text = option,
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
                        val isSelected = tag.id in selectedTagIds
                        val color = tagColor(tag.color, MaterialTheme.colorScheme.primary)
                        FilterChip(
                            selected = isSelected,
                            onClick = { onTagClick(tag.id) },
                            label = { Text(tag.name) },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color.copy(alpha = 0.2f),
                                selectedLabelColor = color
                            )
                        )
                    }
                }
            }
        }
    }
}
