package com.mydiary.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.TextPaint
import com.mydiary.BuildConfig
import com.mydiary.data.db.DiaryEntity
import com.mydiary.data.db.DiaryWithTags
import com.mydiary.data.db.TagEntity
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.io.Writer

object ExportUtils {

    /**
     * Word 日期标题的默认强调色，即默认紫色主题的 primary。
     * 调用方（[exportToUri]）通常会传入当前主题的强调色，这里只是未指定时的兜底。
     */
    internal const val DEFAULT_ACCENT_HEX = "#6B4EFF"

    // 与 Android 无关的纯逻辑（标题、元信息行、HTML 转义、各文本格式的写出）用 internal 而不是 private，
    // 这样 app/src/test 里的纯 JVM 单测可以直接覆盖它们。

    /**
     * 生成带日期范围的文档标题，如 "我的日记（2026年06月01日 ~ 2026年07月08日）"
     */
    internal fun getDocTitle(diaries: List<DiaryWithTags>): String {
        val start = diaries.minByOrNull { it.diary.date }?.diary?.date
        val end = diaries.maxByOrNull { it.diary.date }?.diary?.date
        return if (start != null && end != null) {
            "我的日记（${DateUtils.formatDisplay(start)} ~ ${DateUtils.formatDisplay(end)}）"
        } else {
            "我的日记"
        }
    }

    /** 心情 / 天气 / 标签元信息行，三者都没有时返回空串 */
    internal fun buildMetaLine(diary: DiaryEntity, tags: List<TagEntity>): String {
        val parts = mutableListOf<String>()
        if (diary.mood.isNotEmpty()) parts.add("心情: ${diary.mood}")
        if (diary.weather.isNotEmpty()) parts.add("天气: ${diary.weather}")
        if (tags.isNotEmpty()) parts.add("标签: ${tags.joinToString("、") { it.name }}")
        return parts.joinToString("  ")
    }

    // ── 统一入口 ────────────────────────────────────────────

    /**
     * 把日记按 [format] 写入 [uri]，每处理完一篇回调一次进度。
     *
     * 必须在 IO 上下文调用（调用方用 `withContext(Dispatchers.IO)` 包住）。
     * TXT / Word / Markdown 逐篇流式写出，不在内存里拼出整份字符串；
     * JSON 为了保证转义正确仍整体生成后一次写出；PDF 受 `PdfDocument` 限制只能整份写出。
     * 循环内会检查协程是否已取消，取消时抛出 [kotlinx.coroutines.CancellationException]。
     */
    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        format: ExportFormat,
        diaries: List<DiaryWithTags>,
        accentColor: String = DEFAULT_ACCENT_HEX,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ) {
        when (format) {
            ExportFormat.PDF -> writePdf(context, uri, diaries, onProgress)
            ExportFormat.JSON -> writeTextToUri(context, uri) { writeJson(it, diaries, onProgress) }
            ExportFormat.TXT -> writeTextToUri(context, uri) { writeTxt(it, diaries, onProgress) }
            ExportFormat.WORD -> writeTextToUri(context, uri) { writeWord(it, diaries, accentColor, onProgress) }
            ExportFormat.MARKDOWN -> writeTextToUri(context, uri) { writeMarkdown(it, diaries, onProgress) }
        }
    }

    /** 打开 [uri] 的输出流并包一层带缓冲的 UTF-8 Writer，中途失败由调用方捕获 */
    private suspend fun writeTextToUri(
        context: Context,
        uri: Uri,
        block: suspend (Writer) -> Unit
    ) {
        val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("无法写入所选文件，请重新选择保存位置")
        stream.use { out ->
            BufferedWriter(OutputStreamWriter(out, Charsets.UTF_8)).use { writer ->
                block(writer)
                writer.flush()
            }
        }
    }

    // ── 纯文本 TXT ──────────────────────────────────────────

    internal suspend fun writeTxt(
        writer: Writer,
        diaries: List<DiaryWithTags>,
        onProgress: (Int, Int) -> Unit
    ) {
        writer.write("${getDocTitle(diaries)}\n\n")

        var done = 0
        for ((date, entries) in diaries.groupBy { it.diary.date }) {
            writer.write("【${DateUtils.formatDisplay(date)}  ${DateUtils.getWeekDay(date)}】\n\n")
            for (entry in entries) {
                val d = entry.diary
                if (d.title.isNotBlank()) {
                    writer.write("${d.title}\n\n")
                }
                val meta = buildMetaLine(d, entry.tags)
                if (meta.isNotEmpty()) {
                    writer.write("$meta\n\n")
                }
                writer.write("${d.content}\n\n")
                writer.write("———————————————\n\n\n\n")

                done++
                currentCoroutineContext().ensureActive()
                onProgress(done, diaries.size)
            }
        }
    }

    // ── Word（HTML 包装的 .doc） ───────────────────────────────

    /**
     * 生成 Word 能直接打开的 HTML 文档。
     *
     * 内容是 HTML 而非 OOXML，所以必须存成 .doc：Word 打开 .doc 时会按「Word HTML」识别，
     * 而 .docx 是 OOXML 容器，内容对不上会弹「文件格式与扩展名不匹配」。
     *
     * [accentColor] 是日期标题（h2）的颜色，由调用方从当前主题配色换算成 `#RRGGBB` 传入；
     * 调用方保证格式合法，这里不再校验。
     */
    internal suspend fun writeWord(
        writer: Writer,
        diaries: List<DiaryWithTags>,
        accentColor: String = DEFAULT_ACCENT_HEX,
        onProgress: (Int, Int) -> Unit
    ) {
        writer.write("<html xmlns:o=\"urn:schemas-microsoft-com:office:office\" ")
        writer.write("xmlns:w=\"urn:schemas-microsoft-com:office:word\" ")
        writer.write("xmlns=\"http://www.w3.org/TR/REC-html40\">")
        writer.write("<head><meta charset=\"UTF-8\"><style>")
        writer.write("body { font-family: '宋体', SimSun, serif; font-size: 12pt; line-height: 1.6; }")
        writer.write("h1 { text-align: center; font-size: 22pt; }")
        writer.write("h2 { font-size: 14pt; color: $accentColor; }")
        writer.write("h3 { font-size: 13pt; }")
        writer.write(".meta { color: #666; font-size: 10pt; margin: 4px 0; }")
        writer.write(".content { margin: 8px 0; }")
        writer.write("hr { border: none; border-top: 1px dashed #ccc; margin: 12px 0 24px 0; }")
        writer.write("</style></head><body>")

        // 文档标题（含日期范围）
        writer.write("<h1>${escapeHtml(getDocTitle(diaries))}</h1>")

        var done = 0
        for ((date, entries) in diaries.groupBy { it.diary.date }) {
            for (entry in entries) {
                val d = entry.diary
                // 第一行：日期 + 星期几
                writer.write("<h2>${DateUtils.formatDisplay(date)} ${DateUtils.getWeekDay(date)}</h2>")
                // 第二行：标题
                if (d.title.isNotBlank()) {
                    writer.write("<h3>${escapeHtml(d.title)}</h3>")
                }
                // 第三行：心情、天气、标签
                val meta = buildMetaLine(d, entry.tags)
                if (meta.isNotEmpty()) {
                    writer.write("<p class=\"meta\">$meta</p>")
                }
                // 正文
                val content = escapeHtml(d.content).replace("\n", "<br>")
                writer.write("<p class=\"content\">$content</p>")
                // 横线 + 空行
                writer.write("<hr><br>")

                done++
                currentCoroutineContext().ensureActive()
                onProgress(done, diaries.size)
            }
        }

        writer.write("</body></html>")
    }

    internal fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }

    // ── PDF（android.graphics.pdf.PdfDocument） ───────────────

    private suspend fun writePdf(
        context: Context,
        uri: Uri,
        diaries: List<DiaryWithTags>,
        onProgress: (Int, Int) -> Unit
    ) {
        val document = PdfDocument()
        try {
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

            var done = 0
            for ((date, entries) in diaries.groupBy { it.diary.date }) {
                // 日期标题
                ensureSpace(40f)
                val dateText = "${DateUtils.formatDisplay(date)} ${DateUtils.getWeekDay(date)}"
                canvas.drawText(dateText, margin, y + 14, datePaint)
                y += 24f

                for (entry in entries) {
                    val d = entry.diary
                    // 日记标题
                    if (d.title.isNotBlank()) {
                        ensureSpace(24f)
                        canvas.drawText(d.title, margin, y + 12, headingPaint)
                        y += 20f
                    }
                    // 心情/天气/标签
                    val meta = buildMetaLine(d, entry.tags)
                    if (meta.isNotEmpty()) {
                        ensureSpace(18f)
                        canvas.drawText(meta, margin, y + 10, metaPaint)
                        y += 16f
                    }
                    // 正文（支持换行）
                    if (d.content.isNotBlank()) {
                        val lines = d.content.split("\n")
                        for (line in lines) {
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

                    done++
                    currentCoroutineContext().ensureActive()
                    onProgress(done, diaries.size)
                }
            }

            document.finishPage(page)

            val stream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("无法写入所选文件，请重新选择保存位置")
            stream.use { out ->
                document.writeTo(out)
                out.flush()
            }
        } finally {
            // 中途取消或失败也要关掉文档，避免原生对象泄漏
            document.close()
        }
    }

    // ── JSON ─────────────────────────────────────────────────

    /**
     * 外层结构为 { schemaVersion, appVersion, exportedAt, diaries }，导入端据此判断格式版本。
     * diaries 里每篇日记的字段与旧版纯数组格式完全一致，所以旧备份仍可被解析。
     *
     * 仍然整体生成后一次写出：手写外层拼接容易在转义上出错，而备份是恢复路径，不值得为省内存冒这个险。
     */
    internal suspend fun writeJson(
        writer: Writer,
        diaries: List<DiaryWithTags>,
        onProgress: (Int, Int) -> Unit
    ) {
        val jsonArray = JSONArray()
        var done = 0
        for (diaryWithTags in diaries) {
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

            done++
            currentCoroutineContext().ensureActive()
            onProgress(done, diaries.size)
        }

        val root = JSONObject().apply {
            put("schemaVersion", Constants.BACKUP_SCHEMA_VERSION)
            put("appVersion", BuildConfig.VERSION_NAME)
            put("exportedAt", System.currentTimeMillis())
            put("diaries", jsonArray)
        }
        writer.write(root.toString(2))
    }

    // ── Markdown ─────────────────────────────────────────────

    internal suspend fun writeMarkdown(
        writer: Writer,
        diaries: List<DiaryWithTags>,
        onProgress: (Int, Int) -> Unit
    ) {
        writer.write("# ${getDocTitle(diaries)}\n\n")

        var done = 0
        for ((date, entries) in diaries.groupBy { it.diary.date }) {
            for (entry in entries) {
                val d = entry.diary
                writer.write("## ${DateUtils.formatDisplay(date)} ${DateUtils.getWeekDay(date)}\n\n")
                if (d.title.isNotBlank()) {
                    writer.write("### ${d.title}\n\n")
                }
                val meta = buildMetaLine(d, entry.tags)
                if (meta.isNotEmpty()) {
                    writer.write("> $meta\n\n")
                }
                writer.write("${d.content}\n\n")
                writer.write("---\n\n\n\n")

                done++
                currentCoroutineContext().ensureActive()
                onProgress(done, diaries.size)
            }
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
