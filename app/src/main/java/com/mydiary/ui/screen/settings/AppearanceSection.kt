package com.mydiary.ui.screen.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mydiary.data.settings.ThemeMode
import com.mydiary.ui.theme.ThemeColor
import com.mydiary.ui.theme.appColorSchemes

/**
 * 「外观」分组：主题模式（跟随系统 / 浅色 / 深色）与主题颜色（P4-5 从 SettingsScreen.kt 拆出）。
 */
@Composable
fun AppearanceSection(viewModel: SettingsViewModel) {
    val currentThemeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val currentThemeColor by viewModel.themeColor.collectAsStateWithLifecycle()

    Column {
        SectionTitle("外观")
        ThemeMode.entries.forEach { mode ->
            val icon = when (mode) {
                ThemeMode.SYSTEM -> Icons.Default.BrightnessMedium
                ThemeMode.LIGHT -> Icons.Default.LightMode
                ThemeMode.DARK -> Icons.Default.DarkMode
            }
            SettingsCard(
                icon = icon,
                title = mode.label,
                subtitle = if (currentThemeMode == mode) "当前" else "",
                trailing = {
                    RadioButton(
                        selected = currentThemeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) }
                    )
                }
            )
            if (mode != ThemeMode.entries.last()) {
                Spacer(modifier = Modifier.height(4.dp))
            }
        }

        // 配色选择
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "主题颜色",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ThemeColor.entries.forEach { color ->
                val scheme = appColorSchemes[color]!!
                val isSelected = currentThemeColor == color
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(scheme.seedColor)
                            .clickable { viewModel.setThemeColor(color) }
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "已选",
                                tint = Color.White,
                                modifier = Modifier
                                    .size(20.dp)
                                    .align(Alignment.Center)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = color.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
