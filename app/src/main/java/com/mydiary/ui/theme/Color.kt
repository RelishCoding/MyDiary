package com.mydiary.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.util.Locale

/**
 * 主题配色选项
 */
enum class ThemeColor(val value: String, val label: String) {
    PURPLE("purple", "紫色"),
    BLUE("blue", "蓝色"),
    GREEN("green", "绿色"),
    ORANGE("orange", "橙色");

    companion object {
        /** 按持久化的 value 还原；未知值退回默认紫色 */
        fun fromValue(value: String): ThemeColor = entries.firstOrNull { it.value == value } ?: PURPLE
    }
}

/**
 * 一套完整配色方案（含亮色和暗色）
 */
data class AppColorScheme(
    val lightColors: ColorScheme,
    val darkColors: ColorScheme,
    val seedColor: Color // 用于设置页预览展示
)

// ── 紫色配色（默认） ──────────────────────────────────────
private val purpleLight = lightColorScheme(
    primary = Color(0xFF6B4EFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE7DEFF),
    onPrimaryContainer = Color(0xFF1E0063),
    secondary = Color(0xFF605C71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE6DFF9),
    onSecondaryContainer = Color(0xFF1C192B),
    tertiary = Color(0xFF7C5264),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD9E2),
    onTertiaryContainer = Color(0xFF31101D),
    background = Color(0xFFFEF7FF),
    onBackground = Color(0xFF1D1B20),
    surface = Color(0xFFFEF7FF),
    onSurface = Color(0xFF1D1B20),
    surfaceVariant = Color(0xFFE7E0EB),
    onSurfaceVariant = Color(0xFF49454E),
    outline = Color(0xFF7A757F)
)

private val purpleDark = darkColorScheme(
    primary = Color(0xFFCFBCFF),
    onPrimary = Color(0xFF37009B),
    primaryContainer = Color(0xFF511DD4),
    onPrimaryContainer = Color(0xFFE7DEFF),
    secondary = Color(0xFFCAC3DC),
    onSecondary = Color(0xFF312D41),
    secondaryContainer = Color(0xFF484459),
    onSecondaryContainer = Color(0xFFE6DFF9),
    tertiary = Color(0xFFEEB8CA),
    onTertiary = Color(0xFF492532),
    tertiaryContainer = Color(0xFF633B49),
    onTertiaryContainer = Color(0xFFFFD9E2),
    background = Color(0xFF141218),
    onBackground = Color(0xFFE5E1E9),
    surface = Color(0xFF141218),
    onSurface = Color(0xFFE5E1E9),
    surfaceVariant = Color(0xFF49454E),
    onSurfaceVariant = Color(0xFFCAC3DC),
    outline = Color(0xFF948F99)
)

// ── 蓝色配色 ──────────────────────────────────────────────
private val blueLight = lightColorScheme(
    primary = Color(0xFF1B6EF3),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD7E3FF),
    onPrimaryContainer = Color(0xFF001B3D),
    secondary = Color(0xFF555F71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9E3F8),
    onSecondaryContainer = Color(0xFF121C2B),
    tertiary = Color(0xFF715573),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFDD8FA),
    onTertiaryContainer = Color(0xFF29132E),
    background = Color(0xFFFDFCFF),
    onBackground = Color(0xFF1A1C1E),
    surface = Color(0xFFFDFCFF),
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFE0E2EC),
    onSurfaceVariant = Color(0xFF43474E),
    outline = Color(0xFF74777F)
)

private val blueDark = darkColorScheme(
    primary = Color(0xFFA9C7FF),
    onPrimary = Color(0xFF002F63),
    primaryContainer = Color(0xFF00468D),
    onPrimaryContainer = Color(0xFFD7E3FF),
    secondary = Color(0xFFBDC7DC),
    onSecondary = Color(0xFF273141),
    secondaryContainer = Color(0xFF3D4759),
    onSecondaryContainer = Color(0xFFD9E3F8),
    tertiary = Color(0xFFDEBCDF),
    onTertiary = Color(0xFF402844),
    tertiaryContainer = Color(0xFF583E5B),
    onTertiaryContainer = Color(0xFFFDD8FA),
    background = Color(0xFF1A1C1E),
    onBackground = Color(0xFFE3E2E6),
    surface = Color(0xFF1A1C1E),
    onSurface = Color(0xFFE3E2E6),
    surfaceVariant = Color(0xFF43474E),
    onSurfaceVariant = Color(0xFFC3C6CF),
    outline = Color(0xFF8D9199)
)

// ── 绿色配色 ──────────────────────────────────────────────
private val greenLight = lightColorScheme(
    primary = Color(0xFF2E7D32),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB7F4B2),
    onPrimaryContainer = Color(0xFF002106),
    secondary = Color(0xFF52634F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD5E8CF),
    onSecondaryContainer = Color(0xFF101F10),
    tertiary = Color(0xFF386569),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBCEBEE),
    onTertiaryContainer = Color(0xFF002022),
    background = Color(0xFFFCFDF6),
    onBackground = Color(0xFF1A1C18),
    surface = Color(0xFFFCFDF6),
    onSurface = Color(0xFF1A1C18),
    surfaceVariant = Color(0xFFDEE5D9),
    onSurfaceVariant = Color(0xFF424940),
    outline = Color(0xFF72796E)
)

private val greenDark = darkColorScheme(
    primary = Color(0xFF9CD68D),
    onPrimary = Color(0xFF00390F),
    primaryContainer = Color(0xFF0E521A),
    onPrimaryContainer = Color(0xFFB7F4B2),
    secondary = Color(0xFFBACCB4),
    onSecondary = Color(0xFF253424),
    secondaryContainer = Color(0xFF3B4B39),
    onSecondaryContainer = Color(0xFFD5E8CF),
    tertiary = Color(0xFFA0CFD2),
    onTertiary = Color(0xFF003739),
    tertiaryContainer = Color(0xFF1E4D50),
    onTertiaryContainer = Color(0xFFBCEBEE),
    background = Color(0xFF1A1C18),
    onBackground = Color(0xFFE2E3DD),
    surface = Color(0xFF1A1C18),
    onSurface = Color(0xFFE2E3DD),
    surfaceVariant = Color(0xFF424940),
    onSurfaceVariant = Color(0xFFC2C9BD),
    outline = Color(0xFF8C9387)
)

// ── 橙色配色 ──────────────────────────────────────────────
private val orangeLight = lightColorScheme(
    primary = Color(0xFFE65100),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBCF),
    onPrimaryContainer = Color(0xFF3A0B00),
    secondary = Color(0xFF77574B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBCF),
    onSecondaryContainer = Color(0xFF2C150D),
    tertiary = Color(0xFF6C5D7A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF2DAFF),
    onTertiaryContainer = Color(0xFF251A32),
    background = Color(0xFFFFF8F5),
    onBackground = Color(0xFF221A16),
    surface = Color(0xFFFFF8F5),
    onSurface = Color(0xFF221A16),
    surfaceVariant = Color(0xFFF4DED4),
    onSurfaceVariant = Color(0xFF52443C),
    outline = Color(0xFF85746B)
)

private val orangeDark = darkColorScheme(
    primary = Color(0xFFFFB59B),
    onPrimary = Color(0xFF5D1900),
    primaryContainer = Color(0xFF832C00),
    onPrimaryContainer = Color(0xFFFFDBCF),
    secondary = Color(0xFFE7BDA8),
    onSecondary = Color(0xFF442A1D),
    secondaryContainer = Color(0xFF5D4032),
    onSecondaryContainer = Color(0xFFFFDBCF),
    tertiary = Color(0xFFD7BEE4),
    onTertiary = Color(0xFF3A2947),
    tertiaryContainer = Color(0xFF52405F),
    onTertiaryContainer = Color(0xFFF2DAFF),
    background = Color(0xFF1A120C),
    onBackground = Color(0xFFEFE0D8),
    surface = Color(0xFF1A120C),
    onSurface = Color(0xFFEFE0D8),
    surfaceVariant = Color(0xFF52443C),
    onSurfaceVariant = Color(0xFFD8C3B8),
    outline = Color(0xFFA09188)
)

// ── 配色方案注册表 ────────────────────────────────────────
val appColorSchemes: Map<ThemeColor, AppColorScheme> = mapOf(
    ThemeColor.PURPLE to AppColorScheme(purpleLight, purpleDark, Color(0xFF6B4EFF)),
    ThemeColor.BLUE to AppColorScheme(blueLight, blueDark, Color(0xFF1B6EF3)),
    ThemeColor.GREEN to AppColorScheme(greenLight, greenDark, Color(0xFF2E7D32)),
    ThemeColor.ORANGE to AppColorScheme(orangeLight, orangeDark, Color(0xFFE65100))
)

// Mood colors
val moodColors = mapOf(
    "😊" to Color(0xFFFFD54F),
    "😢" to Color(0xFF90CAF9),
    "😡" to Color(0xFFEF9A9A),
    "😰" to Color(0xFFCE93D8),
    "😌" to Color(0xFFA5D6A7),
    "🥳" to Color(0xFFFFAB91),
    "🤔" to Color(0xFFB0BEC5),
    "😴" to Color(0xFFB39DDB)
)

// Tag default colors
val tagColors = listOf(
    Color(0xFF8E6CFF),
    Color(0xFF4CAF50),
    Color(0xFFFF7043),
    Color(0xFF29B6F6),
    Color(0xFFEC407A),
    Color(0xFFFFCA28),
    Color(0xFF7E57C2),
    Color(0xFF26A69A)
)

/**
 * 导出文档里日期标题用的强调色，格式 `#RRGGBB`。
 *
 * 文档是白底，所以固定取亮色方案的 primary，暗色模式下导出的文档也保持可读。
 * 默认紫色主题的值与此前写死的 `#6B4EFF` 一致。
 */
fun exportAccentHex(themeColor: ThemeColor): String {
    val scheme = appColorSchemes[themeColor] ?: appColorSchemes[ThemeColor.PURPLE]!!
    val rgb = scheme.lightColors.primary.toArgb() and 0xFFFFFF
    // 用 Locale.ROOT，避免个别 locale 把十六进制数字本地化成非 ASCII 数字
    return String.format(Locale.ROOT, "#%06X", rgb)
}
