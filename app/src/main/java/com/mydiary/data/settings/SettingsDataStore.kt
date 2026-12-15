package com.mydiary.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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
        private val AUTO_LOCK_DELAY_SECONDS = intPreferencesKey("auto_lock_delay_seconds")
        private val SCREEN_SECURE = booleanPreferencesKey("screen_secure")
        private val TRASH_RETENTION_DAYS = intPreferencesKey("trash_retention_days")

        /**
         * 草稿按日记分槽：已有日记用 draft_<id>，新建日记统一用 draft_new。
         * 存的是编辑器快照的 JSON 字符串，保存 / 放弃 / 删除时清除。
         */
        private fun draftKey(diaryId: Long) =
            stringPreferencesKey(if (diaryId > 0) "draft_$diaryId" else "draft_new")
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

    // ── 自动上锁与防截图 ───────────────────────────────────

    val autoLockDelaySeconds: Flow<Int> = context.dataStore.data.map {
        it[AUTO_LOCK_DELAY_SECONDS] ?: AutoLockDelay.ONE_MINUTE.seconds
    }

    suspend fun getAutoLockDelaySeconds(): Int =
        context.dataStore.data.first()[AUTO_LOCK_DELAY_SECONDS] ?: AutoLockDelay.ONE_MINUTE.seconds

    suspend fun setAutoLockDelaySeconds(seconds: Int) {
        context.dataStore.edit { prefs -> prefs[AUTO_LOCK_DELAY_SECONDS] = seconds }
    }

    val screenSecure: Flow<Boolean> = context.dataStore.data.map { it[SCREEN_SECURE] ?: false }

    suspend fun setScreenSecure(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[SCREEN_SECURE] = enabled }
    }

    // ── 回收站保留时长（P2-3）──────────────────────────────

    val trashRetentionDays: Flow<Int> = context.dataStore.data.map {
        it[TRASH_RETENTION_DAYS] ?: TrashRetention.THIRTY.days
    }

    suspend fun getTrashRetentionDays(): Int =
        context.dataStore.data.first()[TRASH_RETENTION_DAYS] ?: TrashRetention.THIRTY.days

    suspend fun setTrashRetentionDays(days: Int) {
        context.dataStore.edit { prefs -> prefs[TRASH_RETENTION_DAYS] = days }
    }

    // ── 编辑器草稿 ───────────────────────────────────────────

    suspend fun getDraft(diaryId: Long): String? = context.dataStore.data.first()[draftKey(diaryId)]

    suspend fun setDraft(diaryId: Long, json: String) {
        context.dataStore.edit { prefs -> prefs[draftKey(diaryId)] = json }
    }

    suspend fun clearDraft(diaryId: Long) {
        context.dataStore.edit { prefs -> prefs.remove(draftKey(diaryId)) }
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

/**
 * 退到后台超过 [seconds] 秒后重新上锁。
 *
 * 宽限期是为了不来回切换 App 时不必每次都输密码：切出去复制一段文字再回来，
 * 离开时间通常只有几秒到几十秒，不会触发上锁；真正会触发的是「放下手机走开」。
 * [NEVER] 表示只要进程没被系统回收就不重新上锁。
 */
enum class AutoLockDelay(val seconds: Int, val label: String) {
    IMMEDIATE(0, "立即"),
    ONE_MINUTE(60, "1 分钟"),
    FIVE_MINUTES(300, "5 分钟"),
    NEVER(-1, "从不");

    companion object {
        fun fromSeconds(seconds: Int): AutoLockDelay =
            entries.firstOrNull { it.seconds == seconds } ?: ONE_MINUTE
    }
}

/**
 * 回收站保留时长（P2-3）。移入回收站超过 [days] 天的日记会在下次 App 启动
 * 或进入回收站页面时被彻底删除。
 *
 * [NEVER] 的 [days] 为 0，表示不自动清理，回收站里的日记一直保留到用户手动清空。
 */
enum class TrashRetention(val days: Int, val label: String) {
    SEVEN(7, "7 天"),
    THIRTY(30, "30 天"),
    NINETY(90, "90 天"),
    NEVER(0, "从不自动清理");

    companion object {
        /** 读不到或读到未知值时一律回落到 30 天，与清单里的默认保留期一致 */
        fun fromDays(days: Int): TrashRetention =
            entries.firstOrNull { it.days == days } ?: THIRTY
    }
}
