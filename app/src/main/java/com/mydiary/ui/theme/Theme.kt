package com.mydiary.ui.theme

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import com.mydiary.data.settings.ThemeMode

@Composable
fun MyDiaryTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themeColor: ThemeColor = ThemeColor.PURPLE,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val scheme = appColorSchemes[themeColor] ?: appColorSchemes[ThemeColor.PURPLE]!!
    val colorScheme = if (darkTheme) scheme.darkColors else scheme.lightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            // 状态栏样式跟着主题走。
            //
            // 之前是直接写 window.statusBarColor，但 API 35 起它已废弃且被系统忽略（Android 15
            // 状态栏强制透明），所以改用 enableEdgeToEdge + SystemBarStyle（P4-7）。scrim 仍给主题
            // 背景色：API 34 及以下表现为不透明状态栏，与改动前一致；API 35 及以上 scrim 不生效，
            // 状态栏保持透明。图标明暗按应用的主题模式决定，而不是系统深色模式，所以不用
            // SystemBarStyle.auto（它跟随系统），而是显式选 light / dark。
            val activity = view.context as? ComponentActivity
            if (activity != null) {
                val background = colorScheme.background.toArgb()
                activity.enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(background)
                    } else {
                        // 第二个参数是设备处于深色模式时的遮罩，应用强制浅色时仍用背景色
                        SystemBarStyle.light(background, background)
                    }
                )
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
