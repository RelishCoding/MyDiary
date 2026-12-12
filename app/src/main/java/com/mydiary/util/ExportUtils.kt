package com.mydiary.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.TextPaint
import com.mydiary.BuildConfig
import com.mydiary.data.db.DiaryWithTags
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter

object ExportUtils {

    /**
     * 生成带日期范围的文档标题，如 "我的日记（2026年06月01日 ~ 2026年07月08日）"
     */
    private fun getDocTitle(diaries: List<DiaryWithTags>): String {
        val start = diaries.minByOrNull { it.diary.date }?.diary?.date
        val end = diaries.maxByOrNull { it.diary.date }?.diary?.date
        return if (start != null && end != null) {
            "我的日记（${DateUtils.formatDisplay(start)} ~ ${DateUtils.formatDisplay(end)}）"
        } else {
            "我的日记"
        }
    }

    // ── 纯文本 TXT ──────────────────────────────────────────

    fun exportToTxt(diaries: List<DiaryWithTags>): String {
        val sb = StringBuilder()
        sb.append("${getDocTitle(diaries)}\n\n")

        val grouped = diaries.groupBy { it.diary.date }
        grouped.forEach { (date, entries) ->
            sb.append("【${DateUtils.formatDisplay(date)}  ${DateUtils.getWeekDay(date)}】\n\n")
            entries.forEach { entry ->
                val d = entry.diary
                if (d.title.isNotBlank()) {
                    sb.append("${d.title}\n\n")
                }
                val metaParts = mutableListOf<String>()
                if (d.mood.isNotEmpty()) metaParts.add("心情: ${d.mood}")
                if (d.weather.isNotEmpty()) metaParts.add("天气: ${d.weather}")
                if (entry.tags.isNotEmpty()) {
                    metaParts.add("标签: ${entry.tags.joinToString("、") { it.name }}")
                }
                if (metaParts.isNotEmpty()) {
                    sb.append("${metaParts.joinToString("  ")}\n\n")
                }
                sb.append("${d.content}\n\n")
                sb.append("———————————————\n\n\n\n")
            }
        }

        return sb.toString()
    }

    // ── Word（HTML 包装的 .doc） ───────────────────────────────

    /**
     * 生成 Word 能直接打开的 HTML 文档。
     *
     * 内容是 HTML 而非 OOXML，所以必须存成 .doc：Word 打开 .doc 时会按「Word HTML」识别，
     * 而 .docx 是 OOXML 容器，内容对不上会弹「文件格式与扩展名不匹配」。
     */
    fun exportToWord(diaries: List<DiaryWithTags>): String {
        val sb = StringBuilder()
        sb.append("<html xmlns:o=\"urn:schemas-microsoft-com:office:office\" ")
        sb.append("xmlns:w=\"urn:schemas-microsoft-com:office:word\" ")
        sb.append("xmlns=\"http://www.w3.org/TR/REC-html40\">")
        sb.append("<head><meta charset=\"UTF-8\"><style>")
        sb.append("body { font-family: '宋体', SimSun, serif; font-size: 12pt; line-height: 1.6; }")
        sb.append("h1 { text-align: center; font-size: 22pt; }")
        sb.append("h2 { font-size: 14pt; color: #6B4EFF; }")
        sb.append("h3 { font-size: 13pt; }")
        sb.append(".meta { color: #666; font-size: 10pt; margin: 4px 0; }")
        sb.append(".content { margin: 8px 0; }")
        sb.append("hr { border: none; border-top: 1px dashed #ccc; margin: 12px 0 24px 0; }")
        sb.append("</style></head><body>")

        // 文档标题（含日期范围）
        sb.append("<h1>${escapeHtml(getDocTitle(diaries))}</h1>")

        val grouped = diaries.groupBy { it.diary.date }
        grouped.forEach { (date, entries) ->
            entries.forEach { entry ->
                val d = entry.diary
                // 第一行：日期 + 星期几
                sb.append("<h2>${DateUtils.formatDisplay(date)} ${DateUtils.getWeekDay(date)}</h2>")
                // 第二行：标题
                if (d.title.isNotBlank()) {
                    sb.append("<h3>${escapeHtml(d.title)}</h3>")
                }
                // 第三行：心情、天气、标签
                val metaParts = mutableListOf<String>()
                if (d.mood.isNotEmpty()) metaParts.add("心情: ${d.mood}")
                if (d.weather.isNotEmpty()) metaParts.add("天气: ${d.weather}")
                if (entry.tags.isNotEmpty()) {
                    metaParts.add("标签: ${entry.tags.joinToString("、") { it.name }}")
                }
                if (metaParts.isNotEmpty()) {
                    sb.append("<p class=\"meta\">${metaParts.joinToString("  ")}</p>")
                }
                // 正文
                val content = escapeHtml(d.content).replace("\n", "<br>")
                sb.append("<p class=\"content\">$content</p>")
                // 横线 + 空行
                sb.append("<hr><br>")
            }
        }

        sb.append("</body></html>")
        return sb.toString()
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }

    // ── PDF（android.graphics.pdf.PdfDocument） ───────────────

    fun exportToPdf(diaries: List<DiaryWithTags>, context: Context, uri: Uri) {
        val document = PdfDocument()

        // A4 尺寸（以点为单位，1pt = 1/72 inch）
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f  // 0.5 inch
        val contentWidth = pageWidth - 2 * margin

        val titlePaint = TextPaint().apply {
            textSize = 20f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val datePaint = TextPaint().apply {
            textSize = 14f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val headingPaint = TextPaint().apply {
            textSize = 13f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = TextPaint().apply {
            textSize = 11f
            isAntiAlias = true
        }
        val metaPaint = TextPaint().apply {
            textSize = 10f
            isAntiAlias = true
        }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas
        var y = margin

        fun newPage() {
            document.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            page = document.startPage(pageInfo)
            canvas = page.canvas
            y = margin
        }

        // 检查是否需要换页
        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > pageHeight - margin) {
                newPage()
            }
        }

        // 标题（含日期范围）
        val titleText = getDocTitle(diaries)
        canvas.drawText(titleText, (pageWidth - titlePaint.measureText(titleText)) / 2, y + 20, titlePaint)
        y += 36f

        val grouped = diaries.groupBy { it.diary.date }
        grouped.forEach { (date, entries) ->
            // 日期标题
            ensureSpace(40f)
            val dateText = "${DateUtils.formatDisplay(date)} ${DateUtils.getWeekDay(date)}"
            canvas.drawText(dateText, margin, y + 14, datePaint)
            y += 24f

            entries.forEach { entry ->
                val d = entry.diary
                // 日记标题
                if (d.title.isNotBlank()) {
                    ensureSpace(24f)
                    canvas.drawText(d.title, margin, y + 12, headingPaint)
                    y += 20f
                }
                // 心情/天气/标签
                val metaParts = mutableListOf<String>()
                if (d.mood.isNotEmpty()) metaParts.add("心情: ${d.mood}")
                if (d.weather.isNotEmpty()) metaParts.add("天气: ${d.weather}")
                if (entry.tags.isNotEmpty()) {
                    metaParts.add("标签: ${entry.tags.joinToString("、") { it.name }}")
                }
                if (metaParts.isNotEmpty()) {
                    ensureSpace(18f)
                    canvas.drawText(metaParts.joinToString("  "), margin, y + 10, metaPaint)
                    y += 16f
                }
                // 正文（支持换行）
                if (d.content.isNotBlank()) {
                    val lines = d.content.split("\n")
                    lines.forEach { line ->
                        if (line.isBlank()) {
                            ensureSpace(16f)
                            y += 14f
                        } else {
                            val staticLayout = android.text.StaticLayout.Builder
                                .obtain(line, 0, line.length, bodyPaint, contentWidth.toInt())
                                .build()
                            val lineHeight = staticLayout.lineCount * 14f
                            ensureSpace(lineHeight + 4f)
                            // 逐行绘制 StaticLayout
                            canvas.save()
                            canvas.translate(margin, y)
                            staticLayout.draw(canvas)
                            canvas.restore()
                            y += lineHeight + 4f
                        }
                    }
                }
                // 分隔线 + 空行
                ensureSpace(28f)
                canvas.drawLine(margin, y + 8, pageWidth - margin, y + 8, bodyPaint.apply { strokeWidth = 0.5f })
                y += 64f
            }
        }

        document.finishPage(page)

        context.contentResolver.openOutputStream(uri)?.use { out ->
            document.writeTo(out)
            out.flush()
        }
        document.close()
    }

    // ── JSON ─────────────────────────────────────────────────

    /**
     * Export diaries to JSON format and write to the given Uri.
     *
     * 外层结构为 { schemaVersion, appVersion, exportedAt, diaries }，导入端据此判断格式版本。
     * diaries 里每篇日记的字段与旧版纯数组格式完全一致，所以旧备份仍可被解析。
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
        return JSONObject().apply {
            put("schemaVersion", Constants.BACKUP_SCHEMA_VERSION)
            put("appVersion", BuildConfig.VERSION_NAME)
            put("exportedAt", System.currentTimeMillis())
            put("diaries", jsonArray)
        }.toString(2)
    }

    // ── Markdown ─────────────────────────────────────────────

    /**
     * Export diaries to Markdown format.
     */
    fun exportToMarkdown(diaries: List<DiaryWithTags>): String {
        val sb = StringBuilder()
        sb.append("# ${getDocTitle(diaries)}\n\n")

        // Group by date
        val grouped = diaries.groupBy { it.diary.date }
        grouped.forEach { (date, entries) ->
            entries.forEach { entry ->
                val d = entry.diary
                sb.append("## ${DateUtils.formatDisplay(date)} ${DateUtils.getWeekDay(date)}\n\n")
                if (d.title.isNotBlank()) {
                    sb.append("### ${d.title}\n\n")
                }
                val metaParts = mutableListOf<String>()
                if (d.mood.isNotEmpty()) metaParts.add("心情: ${d.mood}")
                if (d.weather.isNotEmpty()) metaParts.add("天气: ${d.weather}")
                if (entry.tags.isNotEmpty()) {
                    metaParts.add("标签: ${entry.tags.joinToString("、") { it.name }}")
                }
                if (metaParts.isNotEmpty()) {
                    sb.append("> ${metaParts.joinToString("  ")}\n\n")
                }
                sb.append("${d.content}\n\n")
                sb.append("---\n\n\n\n")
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

    fun generateFileName(
        format: ExportFormat,
        diaries: List<DiaryWithTags> = emptyList(),
        fromDate: String? = null,
        toDate: String? = null
    ): String {
        val ext = when (format) {
            ExportFormat.TXT -> "txt"
            // 内容是 HTML 不是 OOXML，只能用 .doc，用 .docx 会被 Word 报格式不匹配
            ExportFormat.WORD -> "doc"
            ExportFormat.PDF -> "pdf"
            ExportFormat.JSON -> "json"
            ExportFormat.MARKDOWN -> "md"
        }
        // 起始日期：优先用传入的，否则取日记中最早的
        val start = fromDate ?: diaries.minByOrNull { it.diary.date }?.diary?.date
        // 截止日期：优先用传入的，否则取日记中最晚的
        val end = toDate ?: diaries.maxByOrNull { it.diary.date }?.diary?.date
        val rangePart = when {
            start != null && end != null -> "${start.replace("-", "")}_${end.replace("-", "")}"
            else -> "空"
        }
        return "我的日记_$rangePart.$ext"
    }
}

enum class ExportFormat {
    TXT,
    WORD,
    PDF,
    JSON,
    MARKDOWN
}
