package com.mydiary.ui.screen.tags

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Label
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mydiary.data.db.TagEntity
import com.mydiary.ui.components.EmptyState
import com.mydiary.ui.theme.tagColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagsScreen(
    onTagClick: (Long, String) -> Unit,
    viewModel: TagsViewModel = hiltViewModel()
) {
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingTag by remember { mutableStateOf<TagEntity?>(null) }
    var deletingTag by remember { mutableStateOf<TagEntity?>(null) }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("标签管理") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("新建标签") }
            )
        }
    ) { innerPadding ->
        if (tags.isEmpty()) {
            EmptyState(
                icon = Icons.Default.Label,
                title = "还没有标签",
                subtitle = "点击右下角按钮创建标签\n标签可以帮你给日记分类",
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tags, key = { it.id }) { tag ->
                    val color = try {
                        Color(android.graphics.Color.parseColor(tag.color))
                    } catch (_: Exception) {
                        MaterialTheme.colorScheme.primary
                    }
                    var count by remember { mutableStateOf(0) }
                    LaunchedEffect(tag.id) {
                        count = viewModel.getTagCount(tag.id)
                    }
                    TagItem(
                        tag = tag,
                        color = color,
                        diaryCount = count,
                        onClick = { onTagClick(tag.id, tag.name) },
                        onEdit = { editingTag = tag },
                        onDelete = { deletingTag = tag }
                    )
                }
            }
        }
    }

    // Add tag dialog
    if (showAddDialog) {
        TagEditDialog(
            title = "新建标签",
            initialName = "",
            initialColor = tagColors.first(),
            onSubmit = { name, color, report ->
                viewModel.addTag(name, color) { result ->
                    when (result) {
                        is TagSaveResult.Success -> {
                            report(null)
                            showAddDialog = false
                        }
                        is TagSaveResult.DuplicateName ->
                            report("已存在名为「${result.name}」的标签")
                    }
                }
            },
            onDismiss = { showAddDialog = false }
        )
    }

    // Edit tag dialog
    editingTag?.let { tag ->
        val initialColor = try {
            Color(android.graphics.Color.parseColor(tag.color))
        } catch (_: Exception) {
            tagColors.first()
        }
        TagEditDialog(
            title = "编辑标签",
            initialName = tag.name,
            initialColor = initialColor,
            onSubmit = { name, color, report ->
                viewModel.updateTag(tag.id, name, color) { result ->
                    when (result) {
                        is TagSaveResult.Success -> {
                            report(null)
                            editingTag = null
                        }
                        is TagSaveResult.DuplicateName ->
                            report("已存在名为「${result.name}」的标签")
                    }
                }
            },
            onDismiss = { editingTag = null }
        )
    }

    // 删除确认：删标签会级联解除关联，必须让用户先知道影响范围
    deletingTag?.let { tag ->
        var count by remember(tag.id) { mutableStateOf(0) }
        LaunchedEffect(tag.id) {
            count = viewModel.getTagCount(tag.id)
        }
        AlertDialog(
            onDismissRequest = { deletingTag = null },
            title = { Text("删除标签") },
            text = {
                Text(
                    text = if (count > 0) {
                        "确定删除标签「${tag.name}」吗？\n\n有 $count 篇日记正在使用它，删除后这些日记会失去这个标签，日记本身不会被删除。此操作无法撤销。"
                    } else {
                        "确定删除标签「${tag.name}」吗？目前没有日记使用它。此操作无法撤销。"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTag(tag)
                        deletingTag = null
                    }
                ) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingTag = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun TagItem(
    tag: TagEntity,
    color: Color,
    diaryCount: Int,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tag.name,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "$diaryCount 篇日记",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "编辑")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun TagEditDialog(
    title: String,
    initialName: String,
    initialColor: Color,
    onSubmit: (name: String, color: Color, report: (String?) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedColor by remember { mutableStateOf(initialColor) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                val error = errorMessage
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null   // 重新输入后旧错误不再成立
                    },
                    label = { Text("标签名称") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = if (error != null) ({ Text(error) }) else null,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("选择颜色", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    tagColors.forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .clickable { selectedColor = c }
                        ) {
                            if (selectedColor == c) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.4f))
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSubmit(name, selectedColor) { errorMessage = it } },
                enabled = name.isNotBlank()
            ) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}



