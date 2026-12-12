package com.mydiary.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.repository.DiaryRepository
import com.mydiary.data.settings.SettingsDataStore
import com.mydiary.data.settings.ThemeMode
import com.mydiary.ui.theme.ThemeColor
import com.mydiary.util.SecurityUtils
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
class SettingsViewModel @Inject constructor(
    private val repository: DiaryRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    val hasPin: StateFlow<Boolean> = settingsDataStore.pinHash
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    val themeMode: StateFlow<ThemeMode> = settingsDataStore.themeMode
        .map { modeStr ->
            ThemeMode.entries.firstOrNull { it.value == modeStr } ?: ThemeMode.SYSTEM
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, ThemeMode.SYSTEM)

    val themeColor: StateFlow<ThemeColor> = settingsDataStore.themeColor
        .map { colorStr ->
            ThemeColor.entries.firstOrNull { it.value == colorStr } ?: ThemeColor.PURPLE
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, ThemeColor.PURPLE)

    private val _diaryCount = MutableStateFlow(0)
    val diaryCount: StateFlow<Int> = _diaryCount.asStateFlow()

    val trashCount: StateFlow<Int> = repository.getTrashedCount()
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    private val _exportMessage = MutableStateFlow<String?>(null)
    val exportMessage: StateFlow<String?> = _exportMessage.asStateFlow()

    init {
        viewModelScope.launch {
            _diaryCount.value = repository.getDiaryCount()
        }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            settingsDataStore.setPinHash(SecurityUtils.hashPin(pin))
        }
    }

    fun removePin() {
        viewModelScope.launch {
            settingsDataStore.setPinHash(null)
        }
    }

    fun verifyPin(pin: String, onSuccess: () -> Unit, onFailure: () -> Unit) {
        viewModelScope.launch {
            val storedHash = settingsDataStore.getPinHash()
            if (storedHash != null && SecurityUtils.verifyPin(pin, storedHash)) {
                onSuccess()
            } else {
                onFailure()
            }
        }
    }

    fun clearExportMessage() {
        _exportMessage.value = null
    }

    fun refreshCount() {
        viewModelScope.launch {
            _diaryCount.value = repository.getDiaryCount()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsDataStore.setThemeMode(mode)
        }
    }

    fun setThemeColor(color: ThemeColor) {
        viewModelScope.launch {
            settingsDataStore.setThemeColor(color)
        }
    }
}
