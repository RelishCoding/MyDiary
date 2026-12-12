package com.mydiary.ui.screen.tags

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.db.TagEntity
import com.mydiary.data.db.TagWithCount
import com.mydiary.data.repository.DiaryRepository
import com.mydiary.ui.theme.tagColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 保存标签的结果，界面据此决定关闭弹窗还是显示错误 */
sealed interface TagSaveResult {
    data object Success : TagSaveResult
    data class DuplicateName(val name: String) : TagSaveResult
}

@HiltViewModel
class TagsViewModel @Inject constructor(
    private val repository: DiaryRepository
) : ViewModel() {

    /** 标签 + 各自的日记篇数，单条 JOIN 聚合查询（P3-3） */
    val tags: StateFlow<List<TagWithCount>> = repository.getTagsWithDiaryCount()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun addTag(
        name: String,
        color: Color = tagColors.random(),
        onResult: (TagSaveResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val trimmed = name.trim()
            if (repository.isTagNameTaken(trimmed)) {
                onResult(TagSaveResult.DuplicateName(trimmed))
                return@launch
            }
            repository.insertTag(TagEntity(name = trimmed, color = color.toHex()))
            onResult(TagSaveResult.Success)
        }
    }

    fun updateTag(
        id: Long,
        name: String,
        color: Color,
        onResult: (TagSaveResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val trimmed = name.trim()
            // 排除自身：只改颜色不改名时不应被判成重名
            if (repository.isTagNameTaken(trimmed, id)) {
                onResult(TagSaveResult.DuplicateName(trimmed))
                return@launch
            }
            repository.updateTag(TagEntity(id = id, name = trimmed, color = color.toHex()))
            onResult(TagSaveResult.Success)
        }
    }

    fun deleteTag(tag: TagWithCount) {
        viewModelScope.launch {
            repository.deleteTag(TagEntity(id = tag.id, name = tag.name, color = tag.color))
        }
    }

    private fun Color.toHex(): String {
        val argb = this.toArgb()
        return String.format("#%08X", argb)
    }
}
