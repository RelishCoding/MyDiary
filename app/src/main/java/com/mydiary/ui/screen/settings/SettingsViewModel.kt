package com.mydiary.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.repository.DiaryRepository
import com.mydiary.data.settings.AutoLockDelay
import com.mydiary.data.settings.PinAuthResult
import com.mydiary.data.settings.PinAuthenticator
import com.mydiary.data.settings.SettingsDataStore
import com.mydiary.data.settings.ThemeMode
import com.mydiary.ui.theme.ThemeColor
import com.mydiary.util.SecurityUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: DiaryRepository,
    private val settingsDataStore: SettingsDataStore,
    private val authenticator: PinAuthenticator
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

    /** 剩余冷却秒数，0 表示可以输入；与锁屏共用同一份持久化计数 */
    val remainingLockSeconds: StateFlow<Int> = authenticator.remainingLockSeconds
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val autoLockDelay: StateFlow<AutoLockDelay> = settingsDataStore.autoLockDelaySeconds
        .map { AutoLockDelay.fromSeconds(it) }
        .stateIn(viewModelScope, SharingStarted.Lazily, AutoLockDelay.ONE_MINUTE)

    val screenSecure: StateFlow<Boolean> = settingsDataStore.screenSecure
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    private val _exportMessage = MutableStateFlow<String?>(null)
    val exportMessage: StateFlow<String?> = _exportMessage.asStateFlow()

    init {
        viewModelScope.launch {
            _diaryCount.value = repository.getDiaryCount()
        }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            // PBKDF2 迭代开销较大，哈希不能卡在主线程
            val hash = withContext(Dispatchers.Default) { SecurityUtils.hashPin(pin) }
            settingsDataStore.setPinHash(hash)
            authenticator.resetLockout()
        }
    }

    fun removePin() {
        viewModelScope.launch {
            settingsDataStore.setPinHash(null)
            authenticator.resetLockout()
        }
    }

    fun verifyPin(pin: String, onResult: (PinAuthResult) -> Unit) {
        viewModelScope.launch {
            onResult(authenticator.verify(pin))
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

    fun setAutoLockDelay(delay: AutoLockDelay) {
        viewModelScope.launch {
            settingsDataStore.setAutoLockDelaySeconds(delay.seconds)
        }
    }

    fun setScreenSecure(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setScreenSecure(enabled)
        }
    }
}
