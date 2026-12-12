package com.mydiary.util

object Constants {
    val MOODS = listOf("😊", "😢", "😡", "😰", "😌", "🥳", "🤔", "😴")
    val WEATHERS = listOf("☀️", "🌤️", "☁️", "🌧️", "⛈️", "❄️", "🌫️", "🌈")

    const val DATE_FORMAT_PATTERN = "yyyy-MM-dd"
    const val PIN_LENGTH = 4
    const val TIME_FORMAT_PATTERN = "HH:mm"
    const val DATE_TIME_FORMAT_PATTERN = "yyyy-MM-dd HH:mm"
    const val DATE_DISPLAY_PATTERN = "yyyy年MM月dd日"
    const val DATE_DISPLAY_SHORT_PATTERN = "MM月dd日"

    /**
     * JSON 备份格式版本。导出时写入 schemaVersion，导入时据此判断能否解析。
     * 改动备份结构（增删字段 / 改字段含义）时必须加 1，并在 [ImportUtils] 里补上对应版本的解析。
     */
    const val BACKUP_SCHEMA_VERSION = 1
}
