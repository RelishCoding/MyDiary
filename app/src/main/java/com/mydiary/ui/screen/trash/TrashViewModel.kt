package com.mydiary.ui.screen.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.db.DiaryWithTags
import com.mydiary.data.repository.DiaryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TrashViewModel @Inject constructor(
    private val repository: DiaryRepository
) : ViewModel() {

    val trashedDiaries: StateFlow<List<DiaryWithTags>> = repository.getTrashedDiaries()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun restore(id: Long) {
        viewModelScope.launch { repository.restoreDiary(id) }
    }

    fun deletePermanently(id: Long) {
        viewModelScope.launch { repository.permanentlyDeleteDiary(id) }
    }

    fun emptyTrash() {
        viewModelScope.launch { repository.emptyTrash() }
    }
}
