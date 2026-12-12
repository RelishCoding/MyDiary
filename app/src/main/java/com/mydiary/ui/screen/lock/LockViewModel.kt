package com.mydiary.ui.screen.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.settings.PinAuthResult
import com.mydiary.data.settings.PinAuthenticator
import com.mydiary.data.settings.SettingsDataStore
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
class LockViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val authenticator: PinAuthenticator
) : ViewModel() {

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    val hasPin: StateFlow<Boolean> = settingsDataStore.pinHash
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    /** 剩余冷却秒数，0 表示可以输入 */
    val remainingLockSeconds: StateFlow<Int> = authenticator.remainingLockSeconds
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    fun verifyPin(pin: String, onResult: (PinAuthResult) -> Unit) {
        viewModelScope.launch {
            onResult(authenticator.verify(pin))
        }
    }

    fun unlock() {
        _isUnlocked.value = true
    }
}
