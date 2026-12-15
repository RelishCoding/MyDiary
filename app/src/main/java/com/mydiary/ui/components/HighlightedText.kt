package com.mydiary.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle

/**
 * 在搜索结果中展示关键词周围的上下文片段，并将所有匹配的关键词高亮。
 *
 * @param fullText 日记完整正文
 * @param keyword  搜索关键词（大小写不敏感）
 * @param contextChars 关键词前后各截取的字符数，默认 30
 */
@Composable
fun HighlightedText(
    fullText: String,
    keyword: String,
    modifier: Modifier = Modifier,
    contextChars: Int = 30,
    maxLines: Int = 3
) {
    val snippet = extractSnippet(fullText, keyword, contextChars)
    val annotated = buildHighlightedString(
        text = snippet.text,
        keyword = keyword,
        prefixEllipsis = snippet.prefixEllipsis,
        suffixEllipsis = snippet.suffixEllipsis
    )

    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * 从完整文本中截取第一个匹配关键词周围的片段。
 * 返回的 [Snippet] 包含片段文本以及是否需要前/后省略号。
 */
internal data class Snippet(
    val text: String,
    val prefixEllipsis: Boolean,
    val suffixEllipsis: Boolean
)

internal fun extractSnippet(
    fullText: String,
    keyword: String,
    contextChars: Int
): Snippet {
    if (keyword.isBlank()) {
        return Snippet(fullText, false, false)
    }

    val matchIndex = fullText.indexOf(keyword, ignoreCase = true)
    if (matchIndex < 0) {
        // 理论上不应发生（搜索能命中），兜底返回原文开头
        return Snippet(fullText.take(contextChars * 2 + keyword.length), false, fullText.length > contextChars * 2 + keyword.length)
    }

    val start = (matchIndex - contextChars).coerceAtLeast(0)
    val end = (matchIndex + keyword.length + contextChars).coerceAtMost(fullText.length)

    val snippetText = fullText.substring(start, end)

    return Snippet(
        text = snippetText,
        prefixEllipsis = start > 0,
        suffixEllipsis = end < fullText.length
    )
}

/**
 * 把整段文本中所有匹配的关键词用高亮 SpanStyle 标注，返回 [AnnotatedString]。
 * 不做片段截取，适合标题这类不宜截断的短文本；正文片段请用 [HighlightedText]。
 *
 * @param activeMatchIndex 需要强调的那一处匹配在全部匹配中的序号（从 0 开始），
 * 传 -1（默认）表示所有匹配用同一种样式。阅读页用它标出当前定位到的那一处。
 */
@Composable
fun highlightKeyword(
    text: String,
    keyword: String,
    activeMatchIndex: Int = -1
): AnnotatedString =
    buildHighlightedString(
        text = text,
        keyword = keyword,
        prefixEllipsis = false,
        suffixEllipsis = false,
        activeMatchIndex = activeMatchIndex
    )

/**
 * 找出 [text] 中所有匹配 [keyword] 的字符区间，按出现顺序返回，大小写不敏感。
 *
 * 匹配不重叠：上一次匹配结束后才继续找下一处，所以「aaa」里找「aa」只会得到一处。
 * 关键词为空或没有匹配时返回空列表。纯函数，阅读页用它算出可跳转的匹配位置。
 */
internal fun findKeywordMatches(text: String, keyword: String): List<IntRange> {
    if (keyword.isBlank()) return emptyList()

    val matches = mutableListOf<IntRange>()
    var cursor = 0
    while (cursor <= text.length - keyword.length) {
        val match = text.indexOf(keyword, startIndex = cursor, ignoreCase = true)
        if (match < 0) break
        matches.add(match until (match + keyword.length))
        cursor = match + keyword.length
    }
    return matches
}

/**
 * 将文本中所有匹配的关键词用高亮 SpanStyle 标注，返回 [AnnotatedString]。
 * 前后省略号以较暗颜色显示。
 *
 * @param activeMatchIndex 需要用强调样式标出的那一处匹配的序号，-1 表示不区分。
 */
@Composable
private fun buildHighlightedString(
    text: String,
    keyword: String,
    prefixEllipsis: Boolean,
    suffixEllipsis: Boolean,
    activeMatchIndex: Int = -1
): AnnotatedString {
    val highlightColor = MaterialTheme.colorScheme.primary
    val activeContentColor = MaterialTheme.colorScheme.onPrimary
    val ellipsisColor = MaterialTheme.colorScheme.outline

    return buildAnnotatedString {
        if (prefixEllipsis) {
            withStyle(SpanStyle(color = ellipsisColor)) {
                append("…")
            }
        }

        if (keyword.isBlank()) {
            append(text)
        } else {
            var cursor = 0
            findKeywordMatches(text, keyword).forEachIndexed { index, range ->
                // 普通部分
                append(text.substring(cursor, range.first))
                // 高亮部分：当前定位到的那一处用实心底色，其余用淡底色
                if (index == activeMatchIndex) {
                    withStyle(
                        SpanStyle(
                            color = activeContentColor,
                            fontWeight = FontWeight.Bold,
                            background = highlightColor
                        )
                    ) {
                        append(text.substring(range.first, range.last + 1))
                    }
                } else {
                    withStyle(
                        SpanStyle(
                            color = highlightColor,
                            fontWeight = FontWeight.Bold,
                            background = highlightColor.copy(alpha = 0.15f)
                        )
                    ) {
                        append(text.substring(range.first, range.last + 1))
                    }
                }
                cursor = range.last + 1
            }
            append(text.substring(cursor))
        }

        if (suffixEllipsis) {
            withStyle(SpanStyle(color = ellipsisColor)) {
                append("…")
            }
        }
    }
}
