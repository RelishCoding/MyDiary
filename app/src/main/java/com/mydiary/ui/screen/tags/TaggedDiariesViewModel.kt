package com.mydiary.ui.screen.tags

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.db.DiaryWithTags
import com.mydiary.data.repository.DiaryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.net.URLDecoder
import javax.inject.Inject

@HiltViewModel
class TaggedDiariesViewModel @Inject constructor(
    repository: DiaryRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val tagId: Long = savedStateHandle.get<Long>("tagId") ?: -1L

    val tagName: String = try {
        URLDecoder.decode(savedStateHandle.get<String>("tagName") ?: "", "UTF-8")
    } catch (_: Exception) {
        savedStateHandle.get<String>("tagName") ?: ""
    }

    val diaries: StateFlow<List<DiaryWithTags>> = repository.getDiariesByTag(tagId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
}
