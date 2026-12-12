package com.mydiary.ui.screen.settings

import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mydiary.data.settings.AutoLockDelay
import com.mydiary.data.settings.PinAuthResult
import com.mydiary.data.settings.ThemeMode
import com.mydiary.util.Constants
import com.mydiary.util.DateUtils
import com.mydiary.util.ExportFormat
import com.mydiary.ui.theme.ThemeColor
import com.mydiary.ui.theme.appColorSchemes
import java.time.Instant
import java.time.ZoneId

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
    val hasPin by viewModel.hasPin.collectAsStateWithLifecycle()
    val diaryCount by viewModel.diaryCount.collectAsStateWithLifecycle()
    val trashCount by viewModel.trashCount.collectAsStateWithLifecycle()
    val remainingLockSeconds by viewModel.remainingLockSeconds.collectAsStateWithLifecycle()
    val autoLockDelay by viewModel.autoLockDelay.collectAsStateWithLifecycle()
    val screenSecure by viewModel.screenSecure.collectAsStateWithLifecycle()
    val exportResult by exportViewModel.exportResult.collectAsStateWithLifecycle()
    val importResult by importViewModel.importResult.collectAsStateWithLifecycle()
    val exportProgress by exportViewModel.progress.collectAsStateWithLifecycle()
    val importProgress by importViewModel.progress.collectAsStateWithLifecycle()
    // 导出/导入进行中：入口全部禁用，避免任务叠加
    val isBusy = exportProgress != null || importProgress != null

    var showSetPinDialog by remember { mutableStateOf(false) }
    var showRemovePinDialog by remember { mutableStateOf(false) }
    var showAutoLockDialog by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var pendingImportFileName by remember { mutableStateOf("") }
    var showImportConfirmDialog by remember { mutableStateOf(false) }

    // 导出日期范围
    val exportFromDate by exportViewModel.fromDate.collectAsStateWithLifecycle()
    val exportToDate by exportViewModel.toDate.collectAsStateWithLifecycle()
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
            // Appearance section
            SectionTitle("外观")
            val currentThemeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            ThemeMode.entries.forEach { mode ->
                val icon = when (mode) {
                    com.mydiary.data.settings.ThemeMode.SYSTEM -> Icons.Default.BrightnessMedium
                    com.mydiary.data.settings.ThemeMode.LIGHT -> Icons.Default.LightMode
                    com.mydiary.data.settings.ThemeMode.DARK -> Icons.Default.DarkMode
                }
                SettingsCard(
                    icon = icon,
                    title = mode.label,
                    subtitle = if (currentThemeMode == mode) "当前" else "",
                    trailing = {
                        androidx.compose.material3.RadioButton(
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
            val currentThemeColor by viewModel.themeColor.collectAsStateWithLifecycle()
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

            Spacer(modifier = Modifier.height(16.dp))

            // About section
            SectionTitle("关于")
            SettingsCard(
                icon = Icons.Default.Info,
                title = "日记统计",
                subtitle = "共 $diaryCount 篇日记",
                onClick = onNavigateToStatistics
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Privacy section
            SectionTitle("隐私")
            SettingsCard(
                icon = if (hasPin) Icons.Default.Lock else Icons.Default.LockOpen,
                title = "应用密码锁",
                subtitle = if (hasPin) "已启用密码保护" else "未启用密码保护",
                trailing = {
                    Switch(
                        checked = hasPin,
                        onCheckedChange = { enabled ->
                            if (enabled) showSetPinDialog = true
                            else showRemovePinDialog = true
                        }
                    )
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 只有启用了密码锁，自动上锁和防截图才有意义
            if (hasPin) {
                SettingsCard(
                    icon = Icons.Default.Timer,
                    title = "自动上锁",
                    subtitle = if (autoLockDelay == AutoLockDelay.NEVER) {
                        "已关闭，退到后台不会重新上锁"
                    } else {
                        "退到后台超过 ${autoLockDelay.label} 后需要重新输入密码"
                    },
                    onClick = { showAutoLockDialog = true }
                )
                Spacer(modifier = Modifier.height(8.dp))
                SettingsCard(
                    icon = Icons.Default.Security,
                    title = "禁止截屏与概览图",
                    subtitle = "开启后无法截图，任务概览图里也不会显示日记内容",
                    trailing = {
                        Switch(
                            checked = screenSecure,
                            onCheckedChange = { viewModel.setScreenSecure(it) }
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Data section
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                    OutlinedButton(onClick = { showFromDatePicker = true }) {
                        Text(exportFromDate?.let { DateUtils.formatShortDisplay(it) } ?: "起")
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    OutlinedButton(onClick = { showToDatePicker = true }) {
                        Text(exportToDate?.let { DateUtils.formatShortDisplay(it) } ?: "止")
                    }
                    if (exportFromDate != null || exportToDate != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(onClick = { exportViewModel.clearDateRange() }) {
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = "清除范围",
                                tint = MaterialTheme.colorScheme.error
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

            Spacer(modifier = Modifier.height(16.dp))

            // About app
            SectionTitle("MyDiary")
            SettingsCard(
                icon = Icons.Default.Code,
                title = "版本",
                subtitle = "1.0.0"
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

    // Set PIN dialog
    if (showSetPinDialog) {
        PinInputDialog(
            title = "设置应用密码",
            onConfirm = { pin ->
                if (pin.length == Constants.PIN_LENGTH) {
                    viewModel.setPin(pin)
                    showSetPinDialog = false
                    Toast.makeText(context, "密码已设置", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showSetPinDialog = false }
        )
    }

    // Remove PIN dialog
    if (showRemovePinDialog) {
        PinInputDialog(
            title = "验证密码后关闭",
            isVerify = true,
            lockedSeconds = remainingLockSeconds,
            onConfirm = { pin ->
                viewModel.verifyPin(pin) { result ->
                    when (result) {
                        PinAuthResult.Success -> {
                            viewModel.removePin()
                            showRemovePinDialog = false
                            Toast.makeText(context, "密码已关闭", Toast.LENGTH_SHORT).show()
                        }

                        is PinAuthResult.Failure -> {
                            val message = if (result.remainingAttempts > 0) {
                                "密码错误，还剩 ${result.remainingAttempts} 次机会"
                            } else {
                                "密码错误"
                            }
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }

                        is PinAuthResult.Locked -> {
                            Toast.makeText(
                                context,
                                "已锁定，请 ${result.remainingSeconds} 秒后再试",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            },
            onDismiss = { showRemovePinDialog = false }
        )
    }

    // 自动上锁延迟选择
    if (showAutoLockDialog) {
        AlertDialog(
            onDismissRequest = { showAutoLockDialog = false },
            title = { Text("自动上锁") },
            text = {
                Column {
                    AutoLockDelay.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setAutoLockDelay(option)
                                    showAutoLockDialog = false
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.RadioButton(
                                selected = autoLockDelay == option,
                                onClick = {
                                    viewModel.setAutoLockDelay(option)
                                    showAutoLockDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = option.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "宽限期内切回应用不需要重新输入密码；设为「立即」则每次退到后台再回来都要输入。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAutoLockDialog = false }) { Text("取消") }
            }
        )
    }

    if (showImportConfirmDialog && pendingImportUri != null) {
        AlertDialog(
            onDismissRequest = {
                showImportConfirmDialog = false
                pendingImportUri = null
                pendingImportFileName = ""
            },
            title = { Text("确认恢复备份") },
            text = {
                Column {
                    Text(
                        text = "所选 JSON 备份将恢复到当前本地数据库。",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "文件名：${pendingImportFileName.ifBlank { "未知文件" }}",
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
                TextButton(
                    onClick = {
                        pendingImportUri?.let { importViewModel.importBackup(it) }
                        showImportConfirmDialog = false
                        pendingImportUri = null
                        pendingImportFileName = ""
                    }
                ) { Text("开始恢复") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showImportConfirmDialog = false
                        pendingImportUri = null
                        pendingImportFileName = ""
                    }
                ) { Text("取消") }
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
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showFromDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                        exportViewModel.setFromDate(DateUtils.formatDate(date))
                    }
                    showFromDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showFromDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // 导出截止日期选择
    if (showToDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showToDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                        exportViewModel.setToDate(DateUtils.formatDate(date))
                    }
                    showToDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showToDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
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

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 8.dp)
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

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    trailing: @Composable (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        onClick = onClick ?: {},
        enabled = enabled
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

@Composable
private fun PinInputDialog(
    title: String,
    isVerify: Boolean = false,
    lockedSeconds: Int = 0,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val isLocked = lockedSeconds > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Text(
                    text = when {
                        isLocked -> "已锁定，请 $lockedSeconds 秒后再试"
                        isVerify -> "请输入当前密码"
                        else -> "请输入 ${Constants.PIN_LENGTH} 位数字密码"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { input ->
                        if (!isLocked && input.length <= Constants.PIN_LENGTH && input.all { c -> c.isDigit() }) {
                            pin = input
                            error = ""
                        }
                    },
                    enabled = !isLocked,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword
                    ),
                    isError = error.isNotEmpty(),
                    supportingText = if (error.isNotEmpty()) ({ Text(error) }) else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isLocked,
                onClick = {
                    if (pin.length == Constants.PIN_LENGTH) {
                        onConfirm(pin)
                        pin = ""
                    } else {
                        error = "请输入 ${Constants.PIN_LENGTH} 位数字"
                    }
                }
            ) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
