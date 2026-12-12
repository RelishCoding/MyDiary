package com.mydiary.ui.screen.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mydiary.BuildConfig

/**
 * 「关于」分组：日记统计入口（P4-5 从 SettingsScreen.kt 拆出）。
 *
 * 日记篇数走 ViewModel 的流，导入备份后 [SettingsViewModel.refreshCount] 刷新时会跟着更新。
 */
@Composable
fun DiaryStatsSection(
    viewModel: SettingsViewModel,
    onNavigateToStatistics: () -> Unit
) {
    val diaryCount by viewModel.diaryCount.collectAsStateWithLifecycle()

    Column {
        SectionTitle("关于")
        SettingsCard(
            icon = Icons.Default.Info,
            title = "日记统计",
            subtitle = "共 $diaryCount 篇日记",
            onClick = onNavigateToStatistics
        )
    }
}

/** 「MyDiary」分组：版本、说明、备份提醒（P4-5 从 SettingsScreen.kt 拆出） */
@Composable
fun AppInfoSection() {
    Column {
        SectionTitle("MyDiary")
        SettingsCard(
            icon = Icons.Default.Code,
            title = "版本",
            // 与 JSON 备份里写入的 appVersion 同源，改版本号只需动 build.gradle.kts（P4-6）
            subtitle = BuildConfig.VERSION_NAME
        )
        SettingsCard(
            icon = Icons.Default.Info,
            title = "说明",
            subtitle = "所有数据仅存储在本地，不会上传到任何服务器"
        )
        SettingsCard(
            icon = Icons.Default.Description,
            title = "备份提醒",
            subtitle = "导入恢复目前只支持 JSON 备份；如需后续导回本 APP，请务必导出一份 JSON，其他格式可按你的需要自行选择"
        )
    }
}
