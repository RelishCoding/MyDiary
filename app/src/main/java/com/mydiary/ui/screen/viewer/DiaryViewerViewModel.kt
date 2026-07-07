package com.mydiary.ui.screen.viewer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.db.DiaryWithTags
import com.mydiary.data.repository.DiaryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ViewerState(
    val diary: DiaryWithTags? = null,
    val isLoaded: Boolean = false
)

@HiltViewModel
class DiaryViewerViewModel @Inject constructor(
    private val repository: DiaryRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val diaryId: Long = savedStateHandle.get<Long>("diaryId") ?: -1L

    private val _state = MutableStateFlow(ViewerState())
    val state: StateFlow<ViewerState> = _state.asStateFlow()

    init {
        loadDiary()
    }

    fun refresh() = loadDiary()

    private fun loadDiary() {
        viewModelScope.launch {
            val diaryWithTags = if (diaryId > 0) repository.getDiaryById(diaryId) else null
            _state.value = ViewerState(
                diary = diaryWithTags,
                isLoaded = true
            )
        }
    }
}
