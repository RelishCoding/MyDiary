package com.mydiary.util

import android.content.Context
import android.net.Uri
import com.mydiary.data.db.DiaryWithTags
import org.json.JSONArray
import org.json.JSONObject

object ExportUtils {

    /**
     * Export diaries to JSON format and write to the given Uri.
     */
    fun exportToJson(diaries: List<DiaryWithTags>): String {
        val jsonArray = JSONArray()
        diaries.forEach { diaryWithTags ->
            val obj = JSONObject().apply {
                put("id", diaryWithTags.diary.id)
                put("title", diaryWithTags.diary.title)
                put("content", diaryWithTags.diary.content)
                put("date", diaryWithTags.diary.date)
                put("mood", diaryWithTags.diary.mood)
                put("weather", diaryWithTags.diary.weather)
                put("createdAt", diaryWithTags.diary.createdAt)
                put("updatedAt", diaryWithTags.diary.updatedAt)
                val tagsArray = JSONArray()
                diaryWithTags.tags.forEach { tag ->
                    val tagObj = JSONObject().apply {
                        put("name", tag.name)
                        put("color", tag.color)
                    }
                    tagsArray.put(tagObj)
                }
                put("tags", tagsArray)
            }
            jsonArray.put(obj)
        }
        return jsonArray.toString(2)
    }

    /**
     * Export diaries to Markdown format.
     */
    fun exportToMarkdown(diaries: List<DiaryWithTags>): String {
        val sb = StringBuilder()
        sb.append("# 我的日记\n\n")

        // Group by date
        val grouped = diaries.groupBy { it.diary.date }
        grouped.forEach { (date, entries) ->
            sb.append("## ${DateUtils.formatDisplay(date)}\n\n")
            entries.forEach { entry ->
                val d = entry.diary
                if (d.title.isNotBlank()) {
                    sb.append("### ${d.title}\n\n")
                }
                if (d.mood.isNotEmpty() || d.weather.isNotEmpty()) {
                    sb.append("> ")
                    if (d.mood.isNotEmpty()) sb.append("心情: ${d.mood} ")
                    if (d.weather.isNotEmpty()) sb.append("天气: ${d.weather}")
                    sb.append("\n\n")
                }
                if (entry.tags.isNotEmpty()) {
                    sb.append("标签: ${entry.tags.joinToString("、") { it.name }}\n\n")
                }
                sb.append("${d.content}\n\n")
                sb.append("---\n\n")
            }
        }

        return sb.toString()
    }

    /**
     * Write content to a Uri (typically from SAF).
     */
    fun writeToUri(context: Context, uri: Uri, content: String) {
        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
            outputStream.write(content.toByteArray(Charsets.UTF_8))
            outputStream.flush()
        }
    }

    fun generateFileName(format: ExportFormat): String {
        val timestamp = System.currentTimeMillis()
        return when (format) {
            ExportFormat.JSON -> "mydiary_export_$timestamp.json"
            ExportFormat.MARKDOWN -> "mydiary_export_$timestamp.md"
        }
    }
}

enum class ExportFormat {
    JSON,
    MARKDOWN
}
