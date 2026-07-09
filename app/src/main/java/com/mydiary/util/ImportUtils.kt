package com.mydiary.util

import android.content.Context
import android.net.Uri
import com.mydiary.data.db.DiaryEntity
import org.json.JSONArray
import org.json.JSONException
import java.util.regex.Pattern

data class ImportedTagDraft(
    val name: String,
    val color: String = "#8E6CFF"
)

data class ImportedDiaryDraft(
    val diary: DiaryEntity,
    val tags: List<ImportedTagDraft>
)

object ImportUtils {
    fun readTextFromUri(context: Context, uri: Uri): String {
        return context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: throw IllegalArgumentException("无法读取所选文件")
    }

    fun parseBackup(content: String): List<ImportedDiaryDraft> {
        val normalized = content.replace("\uFEFF", "").trim()
        if (normalized.isEmpty()) {
            throw IllegalArgumentException("备份文件内容为空")
        }

        return parseJson(normalized)
    }

    private fun parseJson(content: String): List<ImportedDiaryDraft> {
        if (!content.startsWith("[")) {
            throw IllegalArgumentException("所选文件不是有效的 JSON 备份，请选择本 APP 导出的 JSON 备份文件")
        }

        val array = try {
            JSONArray(content)
        } catch (_: JSONException) {
            throw IllegalArgumentException("JSON 文件格式有误，无法解析，请确认该文件未损坏")
        }

        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val title = item.optString("title").trim()
                val body = item.optString("content")
                val date = item.optString("date").takeIf { it.isNotBlank() } ?: DateUtils.today()
                val mood = item.optString("mood").trim()
                val weather = item.optString("weather").trim()
                val createdAt = item.optLong("createdAt").takeIf { it > 0 } ?: System.currentTimeMillis()
                val updatedAt = item.optLong("updatedAt").takeIf { it > 0 } ?: createdAt
                val tags = parseJsonTags(item.optJSONArray("tags"))

                if (title.isBlank() && body.isBlank()) continue

                add(
                    ImportedDiaryDraft(
                        diary = DiaryEntity(
                            title = title,
                            content = body,
                            date = normalizeDate(date),
                            mood = mood,
                            weather = weather,
                            createdAt = createdAt,
                            updatedAt = updatedAt
                        ),
                        tags = tags
                    )
                )
            }
        }.also { drafts ->
            if (drafts.isEmpty()) {
                throw IllegalArgumentException("JSON 备份中没有可恢复的日记内容")
            }
        }
    }

    private fun parseJsonTags(array: JSONArray?): List<ImportedTagDraft> {
        if (array == null) return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val tag = array.optJSONObject(index) ?: continue
                val name = tag.optString("name").trim()
                if (name.isBlank()) continue
                add(
                    ImportedTagDraft(
                        name = name,
                        color = tag.optString("color").takeIf { it.isNotBlank() } ?: "#8E6CFF"
                    )
                )
            }
        }
    }

    private fun normalizeDate(raw: String): String {
        val trimmed = raw.trim()
        return if (Pattern.matches("""\d{4}-\d{2}-\d{2}""", trimmed)) {
            trimmed
        } else {
            DateUtils.today()
        }
    }
}
