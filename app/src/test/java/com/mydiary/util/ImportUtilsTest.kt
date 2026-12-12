package com.mydiary.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportUtilsTest {

    @Test
    fun `空内容会被拒绝`() {
        val e = assertThrows(IllegalArgumentException::class.java) {
            ImportUtils.parseBackup("   \n ")
        }
        assertTrue(e.message.orEmpty().contains("为空"))
    }

    @Test
    fun `不是 JSON 开头会被拒绝`() {
        val e = assertThrows(IllegalArgumentException::class.java) {
            ImportUtils.parseBackup("hello world")
        }
        assertTrue(e.message.orEmpty().contains("不是有效的 JSON 备份"))
    }

    @Test
    fun `损坏的 JSON 会被拒绝`() {
        val e = assertThrows(IllegalArgumentException::class.java) {
            ImportUtils.parseBackup("""[{"title":""")
        }
        assertTrue(e.message.orEmpty().contains("格式有误"))
    }

    @Test
    fun `旧版纯数组备份可以解析`() {
        val drafts = ImportUtils.parseBackup(
            """
            [{"title":"标题","content":"正文","date":"2026-01-02","mood":"😊","weather":"☀️",
              "createdAt":100,"updatedAt":200,"tags":[{"name":"日常","color":"#FF0000"}]}]
            """.trimIndent()
        )
        assertEquals(1, drafts.size)
        val draft = drafts.first()
        assertEquals("标题", draft.diary.title)
        assertEquals("正文", draft.diary.content)
        assertEquals("2026-01-02", draft.diary.date)
        assertEquals("😊", draft.diary.mood)
        assertEquals("☀️", draft.diary.weather)
        assertEquals(100L, draft.diary.createdAt)
        assertEquals(200L, draft.diary.updatedAt)
        assertEquals(listOf("日常"), draft.tags.map { it.name })
        assertEquals("#FF0000", draft.tags.first().color)
    }

    @Test
    fun `新版带版本信息的备份可以解析`() {
        val drafts = ImportUtils.parseBackup(
            """{"schemaVersion":1,"appVersion":"1.0","exportedAt":1,"diaries":[{"title":"A","content":"B","date":"2026-01-02"}]}"""
        )
        assertEquals(1, drafts.size)
        assertEquals("A", drafts.first().diary.title)
    }

    @Test
    fun `缺少版本信息会被拒绝`() {
        val e = assertThrows(IllegalArgumentException::class.java) {
            ImportUtils.parseBackup("""{"appVersion":"1.0","diaries":[]}""")
        }
        assertTrue(e.message.orEmpty().contains("schemaVersion"))
    }

    @Test
    fun `版本为 0 会被拒绝`() {
        assertThrows(IllegalArgumentException::class.java) {
            ImportUtils.parseBackup("""{"schemaVersion":0,"diaries":[]}""")
        }
    }

    @Test
    fun `高版本备份会被拒绝并提示升级`() {
        val e = assertThrows(IllegalArgumentException::class.java) {
            ImportUtils.parseBackup("""{"schemaVersion":${Constants.BACKUP_SCHEMA_VERSION + 1},"diaries":[]}""")
        }
        assertTrue(e.message.orEmpty().contains("更高版本"))
    }

    @Test
    fun `缺少 diaries 字段会被拒绝`() {
        val e = assertThrows(IllegalArgumentException::class.java) {
            ImportUtils.parseBackup("""{"schemaVersion":1}""")
        }
        assertTrue(e.message.orEmpty().contains("diaries"))
    }

    @Test
    fun `没有任何可恢复的日记会被拒绝`() {
        val e = assertThrows(IllegalArgumentException::class.java) {
            ImportUtils.parseBackup("""{"schemaVersion":1,"diaries":[]}""")
        }
        assertTrue(e.message.orEmpty().contains("没有可恢复的日记"))
    }

    @Test
    fun `标题与正文都空的条目会被跳过`() {
        val drafts = ImportUtils.parseBackup(
            """[{"title":"","content":"  ","date":"2026-01-02"},{"title":"有标题","content":"","date":"2026-01-03"}]"""
        )
        assertEquals(1, drafts.size)
        assertEquals("有标题", drafts.first().diary.title)
    }

    @Test
    fun `BOM 与首尾空白不影响解析`() {
        val drafts = ImportUtils.parseBackup(
            "\uFEFF [{\"title\":\"A\",\"content\":\"B\",\"date\":\"2026-01-02\"}] "
        )
        assertEquals(1, drafts.size)
    }

    @Test
    fun `非法日期回落到今天`() {
        val drafts = ImportUtils.parseBackup("""[{"title":"A","content":"B","date":"2026/01/02"}]""")
        assertEquals(DateUtils.today(), drafts.first().diary.date)
    }

    @Test
    fun `缺失日期回落到今天`() {
        val drafts = ImportUtils.parseBackup("""[{"title":"A","content":"B"}]""")
        assertEquals(DateUtils.today(), drafts.first().diary.date)
    }

    @Test
    fun `心情与天气会被 trim`() {
        val drafts = ImportUtils.parseBackup(
            """[{"title":"A","content":"B","date":"2026-01-02","mood":" 😊 ","weather":"  "}]"""
        )
        assertEquals("😊", drafts.first().diary.mood)
        assertEquals("", drafts.first().diary.weather)
    }

    @Test
    fun `标签空名跳过且颜色缺省为默认值`() {
        val drafts = ImportUtils.parseBackup(
            """[{"title":"A","content":"B","date":"2026-01-02","tags":[{"name":"  "},{"name":"日常"},{"name":"旅行","color":"#FF0000"}]}]"""
        )
        val tags = drafts.first().tags
        assertEquals(2, tags.size)
        assertEquals("日常", tags[0].name)
        assertEquals("#8E6CFF", tags[0].color)
        assertEquals("#FF0000", tags[1].color)
    }

    @Test
    fun `时间戳缺省时用当前时间`() {
        val before = System.currentTimeMillis()
        val drafts = ImportUtils.parseBackup("""[{"title":"A","content":"B","date":"2026-01-02"}]""")
        val after = System.currentTimeMillis()
        val diary = drafts.first().diary
        assertTrue(diary.createdAt in before..after)
        assertEquals(diary.createdAt, diary.updatedAt)
    }

    @Test
    fun `导入的草稿不携带原 id`() {
        val drafts = ImportUtils.parseBackup("""[{"id":42,"title":"A","content":"B","date":"2026-01-02"}]""")
        assertEquals(0L, drafts.first().diary.id)
    }
}
