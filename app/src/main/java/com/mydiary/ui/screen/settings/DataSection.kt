package com.mydiary.ui.screen.settings

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mydiary.ui.components.DatePickerSheet
import com.mydiary.util.DateUtils
import com.mydiary.util.ExportFormat

/**
 * 「数据」分组：回收站、JSON 备份恢复、导出日期范围与五种导出格式（P4-5 从 SettingsScreen.kt 拆出）。
 *
 * 导出/导入的 SAF launcher、导入确认弹窗与进度弹窗都收在这里；导出/导入完成后的 Toast
 * 仍由 [SettingsScreen] 统一消费——导入成功要同时刷新三个 ViewModel，放在顶层更好串。
 */
@Composable
fun DataSection(
    viewModel: SettingsViewModel,
    exportViewModel: ExportViewModel,
    importViewModel: ImportViewModel,
    onNavigateToTrash: () -> Unit
) {
    val context = LocalContext.current
    val trashCount by viewModel.trashCount.collectAsStateWithLifecycle()
    val exportFromDate by exportViewModel.fromDate.collectAsStateWithLifecycle()
    val exportToDate by exportViewModel.toDate.collectAsStateWithLifecycle()
    val exportProgress by exportViewModel.progress.collectAsStateWithLifecycle()
    val importProgress by importViewModel.progress.collectAsStateWithLifecycle()
    // 导出/导入进行中：入口全部禁用，避免任务叠加
    val isBusy = exportProgress != null || importProgress != null

    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var pendingImportFileName by remember { mutableStateOf("") }
    var showImportConfirmDialog by remember { mutableStateOf(false) }
    var showFromDatePicker by remember { mutableStateOf(false) }
    var showToDatePicker by remember { mutableStateOf(false) }

    // Export launchers
    val txtExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            exportViewModel.export(uri, ExportFormat.TXT)
        }
    }

    val wordExportLauncher = rememberLauncherForActivityResult(
        // 导出内容是 HTML 包装的 Word 文档，必须用 .doc 的 MIME，用 .docx 的会在 Word 里报格式不匹配
        contract = ActivityResultContracts.CreateDocument("application/msword")
    ) { uri ->
        if (uri != null) {
            exportViewModel.export(uri, ExportFormat.WORD)
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            exportViewModel.export(uri, ExportFormat.PDF)
        }
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            exportViewModel.export(uri, ExportFormat.JSON)
        }
    }

    val markdownExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            exportViewModel.export(uri, ExportFormat.MARKDOWN)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
            pendingImportFileName = context.getDisplayName(uri)
            showImportConfirmDialog = true
        }
    }

    Column {
        SectionTitle("数据")

        SettingsCard(
            icon = Icons.Default.DeleteSweep,
            title = "回收站",
            subtitle = if (trashCount > 0) "$trashCount 篇已删除的日记，可恢复" else "回收站是空的",
            onClick = onNavigateToTrash
        )
        Spacer(modifier = Modifier.height(8.dp))

        SettingsCard(
            icon = Icons.Default.Info,
            title = "备份导入说明",
            subtitle = "目前仅支持恢复本 APP 之前导出的 JSON 备份，导入后会写入当前本地数据库"
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingsCard(
            icon = Icons.Default.Code,
            title = "从 JSON 备份恢复日记",
            subtitle = "选择本 APP 导出的 JSON 备份文件，恢复到当前设备",
            enabled = !isBusy,
            onClick = {
                importBackupLauncher.launch(
                    arrayOf("application/json", "text/plain")
                )
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 日期范围选择
        val rangeLabel = when {
            exportFromDate != null && exportToDate != null ->
                "${DateUtils.formatDisplay(exportFromDate!!)} ~ ${DateUtils.formatDisplay(exportToDate!!)}"
            exportFromDate != null -> "${DateUtils.formatDisplay(exportFromDate!!)} 之后"
            exportToDate != null -> "${DateUtils.formatDisplay(exportToDate!!)} 之前"
            else -> "全部日记"
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // 第一行：标题 + 当前范围文案。范围文案独占整行宽度，
                // 两个日期都选中后不会被右侧按钮挤成竖排
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "导出范围",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = rangeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                    if (exportFromDate != null || exportToDate != null) {
                        IconButton(onClick = { exportViewModel.clearDateRange() }) {
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = "清除范围",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                // 第二行：起止日期按钮平分宽度，左右对齐到卡片边缘
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showFromDatePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = exportFromDate?.let { DateUtils.formatShortDisplay(it) }
                                ?: "起始日期"
                        )
                    }
                    OutlinedButton(
                        onClick = { showToDatePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = exportToDate?.let { DateUtils.formatShortDisplay(it) }
                                ?: "截止日期"
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        SettingsCard(
            icon = Icons.Default.Description,
            title = "导出为 TXT",
            subtitle = "纯文本格式，通用性强",
            enabled = !isBusy,
            onClick = {
                txtExportLauncher.launch(
                    exportViewModel.generateFileName(ExportFormat.TXT)
                )
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingsCard(
            icon = Icons.Default.Description,
            title = "导出为 Word",
            subtitle = "可编辑，适合二次排版（.doc）",
            enabled = !isBusy,
            onClick = {
                wordExportLauncher.launch(
                    exportViewModel.generateFileName(ExportFormat.WORD)
                )
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingsCard(
            icon = Icons.Default.Description,
            title = "导出为 PDF",
            subtitle = "排版固定，适合分享和打印",
            enabled = !isBusy,
            onClick = {
                pdfExportLauncher.launch(
                    exportViewModel.generateFileName(ExportFormat.PDF)
                )
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingsCard(
            icon = Icons.Default.Code,
            title = "导出为 JSON",
            subtitle = "保留所有结构和标签信息",
            enabled = !isBusy,
            onClick = {
                jsonExportLauncher.launch(
                    exportViewModel.generateFileName(ExportFormat.JSON)
                )
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        SettingsCard(
            icon = Icons.Default.Code,
            title = "导出为 Markdown",
            subtitle = "适合开发者和技术写作",
            enabled = !isBusy,
            onClick = {
                markdownExportLauncher.launch(
                    exportViewModel.generateFileName(ExportFormat.MARKDOWN)
                )
            }
        )
    }

    if (showImportConfirmDialog && pendingImportUri != null) {
        ImportConfirmDialog(
            fileName = pendingImportFileName,
            onConfirm = {
                pendingImportUri?.let { importViewModel.importBackup(it) }
                pendingImportUri = null
                pendingImportFileName = ""
                showImportConfirmDialog = false
            },
            onDismiss = {
                pendingImportUri = null
                pendingImportFileName = ""
                showImportConfirmDialog = false
            }
        )
    }

    // 导出/导入进度弹窗：不能点外部或返回键关掉，只能显式取消，避免误以为任务已停
    exportProgress?.let { progress ->
        ProgressDialog(
            title = "正在导出",
            stage = progress.stage,
            done = progress.done,
            total = progress.total,
            onCancel = { exportViewModel.cancelExport() }
        )
    }
    importProgress?.let { progress ->
        ProgressDialog(
            title = "正在导入",
            stage = progress.stage,
            done = progress.done,
            total = progress.total,
            onCancel = { importViewModel.cancelImport() }
        )
    }

    // 导出起始日期选择
    if (showFromDatePicker) {
        DatePickerSheet(
            onConfirm = { exportViewModel.setFromDate(it) },
            onDismiss = { showFromDatePicker = false }
        )
    }

    // 导出截止日期选择
    if (showToDatePicker) {
        DatePickerSheet(
            onConfirm = { exportViewModel.setToDate(it) },
            onDismiss = { showToDatePicker = false }
        )
    }
}

/** 恢复备份前的二次确认，说明会写入当前设备 */
@Composable
private fun ImportConfirmDialog(
    fileName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("确认恢复备份") },
        text = {
            Column {
                Text(
                    text = "所选 JSON 备份将恢复到当前本地数据库。",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "文件名：${fileName.ifBlank { "未知文件" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "已存在的完全重复日记会自动跳过，其他内容会直接写入当前设备。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("开始恢复") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun ProgressDialog(
    title: String,
    stage: String,
    done: Int,
    total: Int,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { /* 只能通过「取消」按钮结束，防止误触后以为任务停了 */ },
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = stage, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(12.dp))
                if (total > 0) {
                    LinearProgressIndicator(
                        progress = { done.toFloat() / total },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "$done / $total",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    // 读取/解析阶段还不知道总量，用不确定进度条
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCancel) { Text("取消") }
        }
    )
}

private fun android.content.Context.getDisplayName(uri: android.net.Uri): String {
    val projection = arrayOf(OpenableColumns.DISPLAY_NAME)
    return contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (nameIndex >= 0 && cursor.moveToFirst()) {
            cursor.getString(nameIndex).orEmpty()
        } else {
            ""
        }
    }.orEmpty()
}
