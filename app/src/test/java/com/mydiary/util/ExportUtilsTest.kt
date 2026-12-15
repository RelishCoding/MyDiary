package com.mydiary.util

import com.mydiary.BuildConfig
import com.mydiary.data.db.DiaryEntity
import com.mydiary.data.db.DiaryWithTags
import com.mydiary.data.db.TagEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.StringWriter

class ExportUtilsTest {

    private fun entry(
        id: Long = 1L,
        date: String = "2026-01-02",
        title: String = "标题",
        content: String = "正文",
        mood: String = "",
        weather: String = "",
        tags: List<TagEntity> = emptyList()
    ) = DiaryWithTags(
        diary = DiaryEntity(
            id = id,
            title = title,
            content = content,
            date = date,
            mood = mood,
            weather = weather,
            createdAt = 10L,
            updatedAt = 20L
        ),
        tags = tags
    )

    private fun renderTxt(
        diaries: List<DiaryWithTags>,
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): String {
        val writer = StringWriter()
        runBlocking { ExportUtils.writeTxt(writer, diaries, onProgress) }
        return writer.toString()
    }

    private fun renderWord(diaries: List<DiaryWithTags>): String {
        val writer = StringWriter()
        runBlocking { ExportUtils.writeWord(writer, diaries) { _, _ -> } }
        return writer.toString()
    }

    private fun renderMarkdown(diaries: List<DiaryWithTags>): String {
        val writer = StringWriter()
        runBlocking { ExportUtils.writeMarkdown(writer, diaries) { _, _ -> } }
        return writer.toString()
    }

    private fun renderJson(diaries: List<DiaryWithTags>): String {
        val writer = StringWriter()
        runBlocking { ExportUtils.writeJson(writer, diaries) { _, _ -> } }
        return writer.toString()
    }

    // ── 文件名 ──────────────────────────────────────────────

    @Test
    fun `generateFileName 用日记日期范围并带正确扩展名`() {
        val diaries = listOf(entry(id = 1, date = "2026-01-03"), entry(id = 2, date = "2026-01-02"))
        assertEquals("我的日记_20260102_20260103.txt", ExportUtils.generateFileName(ExportFormat.TXT, diaries))
        assertEquals("我的日记_20260102_20260103.doc", ExportUtils.generateFileName(ExportFormat.WORD, diaries))
        assertEquals("我的日记_20260102_20260103.pdf", ExportUtils.generateFileName(ExportFormat.PDF, diaries))
        assertEquals("我的日记_20260102_20260103.json", ExportUtils.generateFileName(ExportFormat.JSON, diaries))
        assertEquals("我的日记_20260102_20260103.md", ExportUtils.generateFileName(ExportFormat.MARKDOWN, diaries))
    }

    @Test
    fun `generateFileName 优先用传入的日期范围`() {
        val diaries = listOf(entry(date = "2026-01-03"))
        assertEquals(
            "我的日记_20251201_20251231.txt",
            ExportUtils.generateFileName(ExportFormat.TXT, diaries, fromDate = "2025-12-01", toDate = "2025-12-31")
        )
    }

    @Test
    fun `generateFileName 没有日期时用空`() {
        assertEquals("我的日记_空.txt", ExportUtils.generateFileName(ExportFormat.TXT))
    }

    // ── 纯逻辑 ──────────────────────────────────────────────

    @Test
    fun `getDocTitle 带上最早与最晚日期`() {
        assertEquals("我的日记", ExportUtils.getDocTitle(emptyList()))
        assertEquals(
            "我的日记（2026年01月02日 ~ 2026年01月03日）",
            ExportUtils.getDocTitle(listOf(entry(id = 1, date = "2026-01-03"), entry(id = 2, date = "2026-01-02")))
        )
    }

    @Test
    fun `buildMetaLine 按心情天气标签顺序拼接`() {
        assertEquals("", ExportUtils.buildMetaLine(entry().diary, emptyList()))
        assertEquals("心情: 😊", ExportUtils.buildMetaLine(entry(mood = "😊").diary, emptyList()))
        assertEquals(
            "心情: 😊  天气: ☀️  标签: 日常、旅行",
            ExportUtils.buildMetaLine(
                entry(mood = "😊", weather = "☀️").diary,
                listOf(TagEntity(1, "日常"), TagEntity(2, "旅行"))
            )
        )
    }

    @Test
    fun `escapeHtml 转义四个特殊字符`() {
        assertEquals("&amp;&lt;&gt;&quot;", ExportUtils.escapeHtml("&<>\""))
        // 原文里已有的实体也会被再转义一次，这是当前行为
        assertEquals("a &amp;amp; b", ExportUtils.escapeHtml("a &amp; b"))
    }

    // ── TXT ────────────────────────────────────────────────

    @Test
    fun `writeTxt 同一天只输出一次日期表头`() {
        val diaries = listOf(
            entry(id = 1, date = "2026-01-02", title = "A", content = "甲"),
            entry(id = 2, date = "2026-01-02", title = "B", content = "乙"),
            entry(id = 3, date = "2026-01-03", title = "C", content = "丙")
        )
        val out = renderTxt(diaries)
        assertEquals(2, out.split("【").size - 1)
        assertTrue(out.contains("【2026年01月02日  星期五】"))
        assertTrue(out.contains("【2026年01月03日  星期六】"))
        assertTrue(out.contains("A\n\n甲"))
        assertEquals(3, out.split("———————————————").size - 1)
    }

    @Test
    fun `writeTxt 没有标题与元信息时不留空行`() {
        val out = renderTxt(listOf(entry(title = "  ", content = "正文")))
        assertTrue(out.contains("【2026年01月02日  星期五】\n\n正文\n\n"))
    }

    @Test
    fun `进度回调按篇递增且总数正确`() {
        val progress = mutableListOf<Pair<Int, Int>>()
        renderTxt(listOf(entry(id = 1), entry(id = 2))) { done, total -> progress.add(done to total) }
        assertEquals(listOf(1 to 2, 2 to 2), progress)
    }

    // ── Word ───────────────────────────────────────────────

    @Test
    fun `writeWord 每篇都带日期标题且正文转义换行`() {
        val diaries = listOf(
            entry(id = 1, title = "A<B", content = "第一行\n第二行 & 结尾", mood = "😊"),
            entry(id = 2, title = "B", content = "乙")
        )
        val out = renderWord(diaries)
        assertTrue(out.startsWith("<html"))
        assertTrue(out.endsWith("</body></html>"))
        assertEquals(2, out.split("<h2>").size - 1)
        assertTrue(out.contains("<h3>A&lt;B</h3>"))
        assertTrue(out.contains("<p class=\"meta\">心情: 😊</p>"))
        assertTrue(out.contains("第一行<br>第二行 &amp; 结尾"))
    }

    @Test
    fun `writeWord 日期标题色用传入的强调色`() {
        val writer = StringWriter()
        runBlocking { ExportUtils.writeWord(writer, listOf(entry()), "#1B6EF3") { _, _ -> } }
        val out = writer.toString()
        assertTrue(out.contains("h2 { font-size: 14pt; color: #1B6EF3; }"))
        assertTrue(!out.contains("#6B4EFF"))
    }

    @Test
    fun `writeWord 不传强调色时用默认紫色`() {
        val out = renderWord(listOf(entry()))
        assertTrue(out.contains("h2 { font-size: 14pt; color: ${ExportUtils.DEFAULT_ACCENT_HEX}; }"))
    }

    // ── Markdown ───────────────────────────────────────────

    @Test
    fun `writeMarkdown 每篇都带日期标题与元信息引用`() {
        val out = renderMarkdown(listOf(entry(mood = "😊", weather = "☀️")))
        assertTrue(out.startsWith("# 我的日记（2026年01月02日 ~ 2026年01月02日）"))
        assertTrue(out.contains("## 2026年01月02日 星期五"))
        assertTrue(out.contains("### 标题"))
        assertTrue(out.contains("> 心情: 😊  天气: ☀️"))
    }

    // ── JSON ───────────────────────────────────────────────

    @Test
    fun `writeJson 输出带版本信息的结构`() {
        val diaries = listOf(entry(mood = "😊", tags = listOf(TagEntity(1, "日常", "#FF0000"))))
        val root = JSONObject(renderJson(diaries))
        assertEquals(Constants.BACKUP_SCHEMA_VERSION, root.getInt("schemaVersion"))
        assertEquals(BuildConfig.VERSION_NAME, root.getString("appVersion"))
        assertTrue(root.getLong("exportedAt") > 0)

        val diariesArray = root.getJSONArray("diaries")
        assertEquals(1, diariesArray.length())
        val item = diariesArray.getJSONObject(0)
        assertEquals(1L, item.getLong("id"))
        assertEquals("标题", item.getString("title"))
        assertEquals("正文", item.getString("content"))
        assertEquals("2026-01-02", item.getString("date"))
        assertEquals("😊", item.getString("mood"))
        assertEquals(10L, item.getLong("createdAt"))
        assertEquals(20L, item.getLong("updatedAt"))

        val tags = item.getJSONArray("tags")
        assertEquals(1, tags.length())
        assertEquals("日常", tags.getJSONObject(0).getString("name"))
        assertEquals("#FF0000", tags.getJSONObject(0).getString("color"))
    }

    @Test
    fun `导出的 JSON 能被导入端解析回来`() {
        val diaries = listOf(entry(mood = "😊", tags = listOf(TagEntity(1, "日常"))))
        val drafts = ImportUtils.parseBackup(renderJson(diaries))
        assertEquals(1, drafts.size)
        assertEquals("标题", drafts.first().diary.title)
        assertEquals("正文", drafts.first().diary.content)
        assertEquals("2026-01-02", drafts.first().diary.date)
        assertEquals("😊", drafts.first().diary.mood)
        assertEquals(listOf("日常"), drafts.first().tags.map { it.name })
    }

    @Test
    fun `writeJson 多篇日记用逗号分隔且顺序不变`() {
        val diaries = listOf(entry(id = 1, title = "甲"), entry(id = 2, title = "乙"), entry(id = 3, title = "丙"))
        val array = JSONObject(renderJson(diaries)).getJSONArray("diaries")
        assertEquals(3, array.length())
        assertEquals(listOf(1L, 2L, 3L), (0 until array.length()).map { array.getJSONObject(it).getLong("id") })
        assertEquals(listOf("甲", "乙", "丙"), (0 until array.length()).map { array.getJSONObject(it).getString("title") })
    }

    @Test
    fun `writeJson 没有日记时输出空数组`() {
        val root = JSONObject(renderJson(emptyList()))
        assertEquals(0, root.getJSONArray("diaries").length())
    }

    @Test
    fun `writeJson 正文里的换行与引号转义后能读回原值`() {
        val content = "第一行\n第二行 \"引号\" 与 \\反斜杠"
        val root = JSONObject(renderJson(listOf(entry(content = content))))
        assertEquals(content, root.getJSONArray("diaries").getJSONObject(0).getString("content"))
    }

    @Test
    fun `writeJson 逐篇落笔而不是循环结束后一次性写出`() {
        val writer = StringWriter()
        val lengths = mutableListOf<Int>()
        runBlocking {
            ExportUtils.writeJson(writer, listOf(entry(id = 1), entry(id = 2), entry(id = 3))) { _, _ ->
                lengths.add(writer.toString().length)
            }
        }
        // 每处理完一篇，writer 里就已经有那一篇的内容；长度严格递增说明不是最后才一次性写出
        assertEquals(3, lengths.size)
        assertTrue(lengths[0] > 0)
        assertTrue(lengths[0] < lengths[1])
        assertTrue(lengths[1] < lengths[2])
        assertTrue(writer.toString().contains("\"id\": 1"))
    }

    // ── 取消 ───────────────────────────────────────────────

    @Test
    fun `协程已取消时不会写出内容`() {
        val writer = StringWriter()
        val job = Job()
        job.cancel()
        val scope = CoroutineScope(job)
        val result = runCatching {
            runBlocking {
                scope.async { ExportUtils.writeTxt(writer, listOf(entry())) { _, _ -> } }.await()
            }
        }
        assertTrue(result.exceptionOrNull() is CancellationException)
        assertEquals("", writer.toString())
    }
}
