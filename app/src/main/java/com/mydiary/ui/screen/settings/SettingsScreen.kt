package com.mydiary.ui.screen.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * 设置页入口：只负责顶栏、分组顺序与导出/导入结果的 Toast。
 *
 * 五个分组各自独立成文件（P4-5）：
 * [AppearanceSection] 外观、[DiaryStatsSection] 关于、[PrivacySection] 隐私、
 * [DataSection] 数据、[AppInfoSection] MyDiary；共用的标题与卡片在 [SettingsComponents.kt]。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateToStatistics: () -> Unit,
    onNavigateToTrash: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    exportViewModel: ExportViewModel = hiltViewModel(),
    importViewModel: ImportViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val exportResult by exportViewModel.exportResult.collectAsStateWithLifecycle()
    val importResult by importViewModel.importResult.collectAsStateWithLifecycle()

    // Show export result as Toast
    LaunchedEffect(exportResult) {
        when (exportResult) {
            is ExportResult.Success -> {
                Toast.makeText(context, (exportResult as ExportResult.Success).message, Toast.LENGTH_SHORT).show()
                exportViewModel.clearResult()
            }
            is ExportResult.Error -> {
                Toast.makeText(context, (exportResult as ExportResult.Error).message, Toast.LENGTH_LONG).show()
                exportViewModel.clearResult()
            }
            is ExportResult.Cancelled -> {
                Toast.makeText(context, "已取消导出", Toast.LENGTH_SHORT).show()
                exportViewModel.clearResult()
            }
            else -> {}
        }
    }

    LaunchedEffect(importResult) {
        when (importResult) {
            is ImportResult.Success -> {
                Toast.makeText(context, (importResult as ImportResult.Success).message, Toast.LENGTH_SHORT).show()
                viewModel.refreshCount()
                exportViewModel.refreshDiaries()
                importViewModel.clearResult()
            }
            is ImportResult.Error -> {
                Toast.makeText(context, (importResult as ImportResult.Error).message, Toast.LENGTH_LONG).show()
                importViewModel.clearResult()
            }
            is ImportResult.Cancelled -> {
                // 取消发生在写库事务内，已整体回滚
                Toast.makeText(context, "已取消导入，未写入任何日记", Toast.LENGTH_SHORT).show()
                importViewModel.clearResult()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            AppearanceSection(viewModel)
            Spacer(modifier = Modifier.height(16.dp))

            DiaryStatsSection(viewModel, onNavigateToStatistics)
            Spacer(modifier = Modifier.height(16.dp))

            PrivacySection(viewModel)
            Spacer(modifier = Modifier.height(16.dp))

            DataSection(viewModel, exportViewModel, importViewModel, onNavigateToTrash)
            Spacer(modifier = Modifier.height(16.dp))

            AppInfoSection()
        }
    }
}
