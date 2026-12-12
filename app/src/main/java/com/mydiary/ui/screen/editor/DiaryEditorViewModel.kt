package com.mydiary.ui.screen.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.db.DiaryEntity
import com.mydiary.data.db.TagEntity
import com.mydiary.data.repository.DiaryRepository
import com.mydiary.util.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditorState(
    val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val date: String = DateUtils.today(),
    val mood: String = "",
    val weather: String = "",
    val selectedTagIds: Set<Long> = emptySet(),
    val isLoaded: Boolean = false,
    val isSaved: Boolean = false,
    val isDeleted: Boolean = false
)

@HiltViewModel
class DiaryEditorViewModel @Inject constructor(
    private val repository: DiaryRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val diaryId: Long = savedStateHandle.get<Long>("diaryId") ?: -1L
    private val date: String = savedStateHandle.get<String>("date") ?: ""

    private val _state = MutableStateFlow(EditorState())
    val state: StateFlow<EditorState> = _state.asStateFlow()

    val allTags: StateFlow<List<TagEntity>> = repository.getAllTags()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init {
        loadDiary()
    }

    private fun loadDiary() {
        viewModelScope.launch {
            if (diaryId > 0) {
                val diaryWithTags = repository.getDiaryById(diaryId)
                if (diaryWithTags != null) {
                    _state.value = EditorState(
                        id = diaryWithTags.diary.id,
                        title = diaryWithTags.diary.title,
                        content = diaryWithTags.diary.content,
                        date = diaryWithTags.diary.date,
                        mood = diaryWithTags.diary.mood,
                        weather = diaryWithTags.diary.weather,
                        selectedTagIds = diaryWithTags.tags.map { it.id }.toSet(),
                        isLoaded = true
                    )
                } else {
                    _state.value = _state.value.copy(isLoaded = true)
                }
            } else {
                _state.value = _state.value.copy(
                    date = if (date.isNotEmpty()) date else DateUtils.today(),
                    isLoaded = true
                )
            }
        }
    }

    fun updateTitle(title: String) {
        _state.value = _state.value.copy(title = title, isSaved = false)
    }

    fun updateContent(content: String) {
        _state.value = _state.value.copy(content = content, isSaved = false)
    }

    fun updateDate(date: String) {
        _state.value = _state.value.copy(date = date, isSaved = false)
    }

    fun updateMood(mood: String) {
        val current = _state.value.mood
        _state.value = _state.value.copy(
            mood = if (current == mood) "" else mood,
            isSaved = false
        )
    }

    fun updateWeather(weather: String) {
        val current = _state.value.weather
        _state.value = _state.value.copy(
            weather = if (current == weather) "" else weather,
            isSaved = false
        )
    }

    fun toggleTag(tagId: Long) {
        val current = _state.value.selectedTagIds
        _state.value = _state.value.copy(
            selectedTagIds = if (tagId in current) current - tagId else current + tagId,
            isSaved = false
        )
    }

    fun save() {
        val current = _state.value
        if (current.title.isBlank() && current.content.isBlank()) return

        viewModelScope.launch {
            val diary = DiaryEntity(
                id = current.id,
                title = current.title.trim(),
                content = current.content.trim(),
                date = current.date,
                mood = current.mood,
                weather = current.weather,
                createdAt = if (current.id == 0L) System.currentTimeMillis() else current.id.let {
                    repository.getDiaryById(it)?.diary?.createdAt ?: System.currentTimeMillis()
                },
                updatedAt = System.currentTimeMillis()
            )
            repository.saveDiary(diary, current.selectedTagIds.toList())
            _state.value = _state.value.copy(isSaved = true)
        }
    }

    fun delete() {
        viewModelScope.launch {
            if (_state.value.id > 0) {
                // 软删除：先进回收站，可在「设置 → 回收站」恢复
                repository.softDeleteDiary(_state.value.id)
            }
            _state.value = _state.value.copy(isDeleted = true)
        }
    }
}
