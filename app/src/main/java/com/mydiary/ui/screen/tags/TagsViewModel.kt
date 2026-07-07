package com.mydiary.ui.screen.tags

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.db.TagEntity
import com.mydiary.data.repository.DiaryRepository
import com.mydiary.ui.theme.tagColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TagsViewModel @Inject constructor(
    private val repository: DiaryRepository
) : ViewModel() {

    val tags: StateFlow<List<TagEntity>> = repository.getAllTags()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun addTag(name: String, color: Color = tagColors.random()) {
        viewModelScope.launch {
            if (repository.getTagByName(name.trim()) == null) {
                repository.insertTag(TagEntity(name = name.trim(), color = color.toHex()))
            }
        }
    }

    fun updateTag(tag: TagEntity) {
        viewModelScope.launch {
            repository.updateTag(tag)
        }
    }

    fun deleteTag(tag: TagEntity) {
        viewModelScope.launch {
            repository.deleteTag(tag)
        }
    }

    suspend fun getTagCount(tagId: Long): Int =
        repository.getDiaryCountForTag(tagId)

    private fun Color.toHex(): String {
        val argb = this.toArgb()
        return String.format("#%08X", argb)
    }
}
