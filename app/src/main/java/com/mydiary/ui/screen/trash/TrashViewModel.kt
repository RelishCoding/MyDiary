package com.mydiary.ui.screen.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.db.DiaryWithTags
import com.mydiary.data.repository.DiaryRepository
import com.mydiary.data.repository.TrashCleaner
import com.mydiary.data.settings.SettingsDataStore
import com.mydiary.data.settings.TrashRetention
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TrashViewModel @Inject constructor(
    private val repository: DiaryRepository,
    private val settingsDataStore: SettingsDataStore,
    private val trashCleaner: TrashCleaner
) : ViewModel() {

    val trashedDiaries: StateFlow<List<DiaryWithTags>> = repository.getTrashedDiaries()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val retention: StateFlow<TrashRetention> = settingsDataStore.trashRetentionDays
        .map { TrashRetention.fromDays(it) }
        .stateIn(viewModelScope, SharingStarted.Lazily, TrashRetention.THIRTY)

    /** 本次进入回收站时自动清理掉的篇数，只在本次停留期间展示，不持久化 */
    private val _purgedCount = MutableStateFlow(0)
    val purgedCount: StateFlow<Int> = _purgedCount.asStateFlow()

    init {
        // 进入页面时再清一次：冷启动已经清过，但用户可能一直不关 App，
        // 保留期在停留期间到期的情况只有这里能捕到
        viewModelScope.launch {
            _purgedCount.value = trashCleaner.purgeExpired()
        }
    }

    fun setRetention(retention: TrashRetention) {
        viewModelScope.launch {
            settingsDataStore.setTrashRetentionDays(retention.days)
        }
    }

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
