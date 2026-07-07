package com.mydiary.ui.screen.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mydiary.data.settings.SettingsDataStore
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
class LockViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    val hasPin: StateFlow<Boolean> = settingsDataStore.pinHash
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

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

    fun unlock() {
        _isUnlocked.value = true
    }
}
