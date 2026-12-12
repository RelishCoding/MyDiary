package com.mydiary.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mydiary.ui.theme.ThemeColor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsDataStore(private val context: Context) {

    companion object {
        private val PIN_HASH = stringPreferencesKey("pin_hash")
        private val PIN_FAILED_ATTEMPTS = intPreferencesKey("pin_failed_attempts")
        private val PIN_LOCKED_UNTIL = longPreferencesKey("pin_locked_until")
        private val THEME_MODE = stringPreferencesKey("theme_mode")
        private val THEME_COLOR = stringPreferencesKey("theme_color")
    }

    val pinHash: Flow<String?> = context.dataStore.data.map { it[PIN_HASH] }

    suspend fun setPinHash(hash: String?) {
        context.dataStore.edit { prefs ->
            if (hash == null) {
                prefs.remove(PIN_HASH)
            } else {
                prefs[PIN_HASH] = hash
            }
        }
    }

    suspend fun getPinHash(): String? = context.dataStore.data.first()[PIN_HASH]

    // ── PIN 失败计数与冷却 ───────────────────────────────────
    // 持久化的目的：杀进程或重装界面都不能清零失败次数，否则冷却形同虚设

    val pinLockedUntil: Flow<Long> = context.dataStore.data.map { it[PIN_LOCKED_UNTIL] ?: 0L }

    suspend fun getPinLockedUntil(): Long = context.dataStore.data.first()[PIN_LOCKED_UNTIL] ?: 0L

    suspend fun setPinLockedUntil(until: Long) {
        context.dataStore.edit { prefs -> prefs[PIN_LOCKED_UNTIL] = until }
    }

    /** 记录一次失败，返回累计失败次数 */
    suspend fun recordPinFailure(): Int {
        var attempts = 0
        context.dataStore.edit { prefs ->
            attempts = (prefs[PIN_FAILED_ATTEMPTS] ?: 0) + 1
            prefs[PIN_FAILED_ATTEMPTS] = attempts
        }
        return attempts
    }

    suspend fun resetPinFailures() {
        context.dataStore.edit { prefs ->
            prefs.remove(PIN_FAILED_ATTEMPTS)
            prefs.remove(PIN_LOCKED_UNTIL)
        }
    }

    // ── 主题模式 ─────────────────────────────────────────────

    val themeMode: Flow<String> = context.dataStore.data.map { it[THEME_MODE] ?: ThemeMode.SYSTEM.value }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[THEME_MODE] = mode.value
        }
    }

    // ── 主题配色 ─────────────────────────────────────────────

    val themeColor: Flow<String> = context.dataStore.data.map { it[THEME_COLOR] ?: ThemeColor.PURPLE.value }

    suspend fun setThemeColor(color: ThemeColor) {
        context.dataStore.edit { prefs ->
            prefs[THEME_COLOR] = color.value
        }
    }
}

enum class ThemeMode(val value: String, val label: String) {
    SYSTEM("system", "跟随系统"),
    LIGHT("light", "亮色模式"),
    DARK("dark", "暗色模式")
}
