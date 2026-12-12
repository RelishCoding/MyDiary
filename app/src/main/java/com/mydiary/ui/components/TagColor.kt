package com.mydiary.ui.components

import androidx.compose.ui.graphics.Color

/**
 * 标签颜色字符串（`#RRGGBB` / `#AARRGGBB`）转 [Color]。
 *
 * 颜色来自用户输入或导入的备份，可能不是合法颜色值，解析失败时退回 [fallback]。
 * 标签管理、日记卡片、阅读页、编辑器、统计页的标签颜色都走这里（P4-4 统一），
 * 新增展示标签颜色的地方也直接用它，不要再就地 `try-catch` 解析。
 */
fun tagColor(hex: String, fallback: Color): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    fallback
}
