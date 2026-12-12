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

    /**
     * null 表示还没从 DataStore 读出 PIN 状态，此时界面不能渲染任何内容，
     * 否则冷启动会在锁屏出现之前闪一下日记。
     */
    val hasPin: StateFlow<Boolean?> = settingsDataStore.pinHash
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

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

    /** 最近一次退到后台的时刻；0 表示当前在前台 */
    private var backgroundedAt = 0L

    fun onBackgrounded() {
        backgroundedAt = System.currentTimeMillis()
    }

    /**
     * 回到前台时判断是否超过宽限期。
     * 用时间戳比对而不是起计时器：进程被杀后计时器会丢，而冷启动本身就会重新上锁。
     */
    fun onForegrounded() {
        val since = backgroundedAt
        backgroundedAt = 0L
        if (since == 0L || !_isUnlocked.value) return
        viewModelScope.launch {
            val delaySeconds = settingsDataStore.getAutoLockDelaySeconds()
            // 「从不」用负数表示
            if (delaySeconds < 0) return@launch
            if (System.currentTimeMillis() - since >= delaySeconds * 1000L) {
                _isUnlocked.value = false
            }
        }
    }
}
