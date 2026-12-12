package com.mydiary.ui.components

import androidx.compose.ui.graphics.Color

/**
 * 标签颜色字符串（`#RRGGBB` / `#AARRGGBB`）转 [Color]。
 *
 * 颜色来自用户输入或导入的备份，可能不是合法颜色值，解析失败时退回 [fallback]。
 * 项目里此前有多处各自 `try-catch` 解析同一段逻辑，后续可逐步统一到这里。
 */
fun tagColor(hex: String, fallback: Color): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    fallback
}
