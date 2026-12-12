package com.mydiary.ui.screen.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mydiary.data.settings.AutoLockDelay
import com.mydiary.data.settings.PinAuthResult
import com.mydiary.util.Constants

/**
 * 「隐私」分组：应用密码锁、自动上锁、禁止截屏（P4-5 从 SettingsScreen.kt 拆出）。
 *
 * 三个弹窗（设置密码、验证后关闭密码、选择自动上锁延迟）的开关状态都收在这里，
 * 外部不需要知道它们何时弹出。
 */
@Composable
fun PrivacySection(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val hasPin by viewModel.hasPin.collectAsStateWithLifecycle()
    val autoLockDelay by viewModel.autoLockDelay.collectAsStateWithLifecycle()
    val screenSecure by viewModel.screenSecure.collectAsStateWithLifecycle()
    val remainingLockSeconds by viewModel.remainingLockSeconds.collectAsStateWithLifecycle()

    var showSetPinDialog by remember { mutableStateOf(false) }
    var showRemovePinDialog by remember { mutableStateOf(false) }
    var showAutoLockDialog by remember { mutableStateOf(false) }

    Column {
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

        // 只有启用了密码锁，自动上锁和防截图才有意义
        if (hasPin) {
            Spacer(modifier = Modifier.height(16.dp))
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
        AutoLockDelayDialog(
            current = autoLockDelay,
            onSelect = { option ->
                viewModel.setAutoLockDelay(option)
                showAutoLockDialog = false
            },
            onDismiss = { showAutoLockDialog = false }
        )
    }
}

/** 自动上锁延迟单选弹窗；点整行或点单选圈都是选中并关闭 */
@Composable
private fun AutoLockDelayDialog(
    current: AutoLockDelay,
    onSelect: (AutoLockDelay) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("自动上锁") },
        text = {
            Column {
                AutoLockDelay.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = current == option,
                            onClick = { onSelect(option) }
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
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

/**
 * 密码输入弹窗。
 *
 * @param isVerify 验证已有密码（关闭密码锁时用），否则是设置新密码
 * @param lockedSeconds 大于 0 表示处于失败冷却中，输入框与确定按钮都不可用
 */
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
                    keyboardOptions = KeyboardOptions(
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
