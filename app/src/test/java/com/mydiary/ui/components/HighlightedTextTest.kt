package com.mydiary.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HighlightedTextTest {

    @Test
    fun `关键词为空时返回全文且没有省略号`() {
        val snippet = extractSnippet("完整正文", "", contextChars = 5)
        assertEquals("完整正文", snippet.text)
        assertFalse(snippet.prefixEllipsis)
        assertFalse(snippet.suffixEllipsis)
    }

    @Test
    fun `关键词未命中时兜底截取开头`() {
        val short = extractSnippet("hello world", "zzz", contextChars = 5)
        assertEquals("hello world", short.text)
        assertFalse(short.prefixEllipsis)
        assertFalse(short.suffixEllipsis)

        val long = extractSnippet("x".repeat(100), "zzz", contextChars = 5)
        assertEquals("x".repeat(13), long.text)
        assertFalse(long.prefixEllipsis)
        assertTrue(long.suffixEllipsis)
    }

    @Test
    fun `命中居中时前后都带省略号`() {
        val snippet = extractSnippet("a".repeat(50) + "KEY" + "b".repeat(50), "KEY", contextChars = 10)
        assertEquals("a".repeat(10) + "KEY" + "b".repeat(10), snippet.text)
        assertTrue(snippet.prefixEllipsis)
        assertTrue(snippet.suffixEllipsis)
    }

    @Test
    fun `命中在开头时没有前缀省略号`() {
        val snippet = extractSnippet("KEY" + "b".repeat(50), "KEY", contextChars = 10)
        assertEquals("KEY" + "b".repeat(10), snippet.text)
        assertFalse(snippet.prefixEllipsis)
        assertTrue(snippet.suffixEllipsis)
    }

    @Test
    fun `命中在结尾时没有后缀省略号`() {
        val snippet = extractSnippet("a".repeat(50) + "KEY", "KEY", contextChars = 10)
        assertEquals("a".repeat(10) + "KEY", snippet.text)
        assertTrue(snippet.prefixEllipsis)
        assertFalse(snippet.suffixEllipsis)
    }

    @Test
    fun `匹配忽略大小写`() {
        // "Hello KEY hello" 中 KEY 在下标 6，上下文各取 3 个字符
        val snippet = extractSnippet("Hello KEY hello", "key", contextChars = 3)
        assertEquals("lo KEY he", snippet.text)
        assertTrue(snippet.prefixEllipsis)
        assertTrue(snippet.suffixEllipsis)
    }

    @Test
    fun `只截取第一个匹配位置`() {
        val snippet = extractSnippet("KEY 中间 KEY", "KEY", contextChars = 2)
        assertEquals("KEY 中", snippet.text)
        assertFalse(snippet.prefixEllipsis)
        assertTrue(snippet.suffixEllipsis)
    }

    @Test
    fun `全文都很短时没有任何省略号`() {
        val snippet = extractSnippet("含 KEY 的短句", "KEY", contextChars = 30)
        assertEquals("含 KEY 的短句", snippet.text)
        assertFalse(snippet.prefixEllipsis)
        assertFalse(snippet.suffixEllipsis)
    }

    @Test
    fun `关键词为空时没有匹配`() {
        assertTrue(findKeywordMatches("完整正文", "").isEmpty())
        assertTrue(findKeywordMatches("完整正文", "   ").isEmpty())
    }

    @Test
    fun `没有匹配或关键词比文本长时返回空列表`() {
        assertTrue(findKeywordMatches("hello world", "zzz").isEmpty())
        assertTrue(findKeywordMatches("ab", "abc").isEmpty())
    }

    @Test
    fun `单处匹配返回对应区间`() {
        assertEquals(listOf(2 until 4), findKeywordMatches("今天天气很好", "天气"))
    }

    @Test
    fun `多处匹配按出现顺序全部返回`() {
        // "KEY 中间 KEY 结尾 KEY"：三处分别从下标 0、7、14 开始
        val matches = findKeywordMatches("KEY 中间 KEY 结尾 KEY", "KEY")
        assertEquals(listOf(0 until 3, 7 until 10, 14 until 17), matches)
    }

    @Test
    fun `匹配区间忽略大小写`() {
        assertEquals(listOf(6 until 9), findKeywordMatches("Hello KEY hello", "key"))
    }

    @Test
    fun `相邻匹配不重叠`() {
        assertEquals(listOf(0 until 3, 3 until 6), findKeywordMatches("KEYKEY", "KEY"))
        // 「aaa」里找「aa」只算一处：上一处匹配结束后才继续找
        assertEquals(listOf(0 until 2), findKeywordMatches("aaa", "aa"))
    }

    @Test
    fun `匹配可以落在文本结尾`() {
        assertEquals(listOf(3 until 6), findKeywordMatches("abcKEY", "KEY"))
    }
}
