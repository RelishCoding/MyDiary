package com.mydiary.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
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
