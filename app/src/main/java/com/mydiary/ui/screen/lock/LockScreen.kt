package com.mydiary.ui.screen.lock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mydiary.data.settings.PinAuthResult
import com.mydiary.util.Constants
import kotlinx.coroutines.delay

@Composable
fun LockScreen(
    onUnlocked: () -> Unit,
    viewModel: LockViewModel = hiltViewModel()
) {
    var pin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var pendingUnlock by remember { mutableStateOf(false) }
    // 哈希计算期间（PBKDF2 约 0.1~0.4 秒）屏蔽输入，避免一次手滑被记成两次失败
    var verifying by remember { mutableStateOf(false) }

    val remainingLockSeconds by viewModel.remainingLockSeconds.collectAsStateWithLifecycle()
    val isLocked = remainingLockSeconds > 0

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    // 解锁流程：先用 Compose 的 keyboardController 异步请求隐藏 IME，
    // 等待足够时间让 IME 完成隐藏动画（通常 200~300ms），再触发组合切换，
    // 避免 OutlinedTextField 被销毁时 IME 还未收起导致键盘残留。
    // MainActivity 侧还有一层 InputMethodManager 兜底 hide。
    LaunchedEffect(pendingUnlock) {
        if (pendingUnlock) {
            keyboardController?.hide()
            delay(250)
            onUnlocked()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "请输入密码",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(24.dp))

            OutlinedTextField(
                value = pin,
                onValueChange = { input ->
                    // 冷却期间直接忽略输入，避免重复提交和无效哈希计算
                    if (!isLocked && !verifying && input.length <= Constants.PIN_LENGTH && input.all { c -> c.isDigit() }) {
                        pin = input
                        errorMessage = null
                        if (input.length == Constants.PIN_LENGTH) {
                            verifying = true
                            viewModel.verifyPin(input) { result ->
                                verifying = false
                                when (result) {
                                    PinAuthResult.Success -> pendingUnlock = true
                                    is PinAuthResult.Failure -> {
                                        errorMessage = if (result.remainingAttempts > 0) {
                                            "密码错误，还剩 ${result.remainingAttempts} 次机会"
                                        } else {
                                            "密码错误，请重试"
                                        }
                                        pin = ""
                                    }
                                    // 锁定提示由倒计时文案接管
                                    is PinAuthResult.Locked -> pin = ""
                                }
                            }
                        }
                    }
                },
                enabled = !isLocked,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                isError = isLocked || errorMessage != null,
                supportingText = when {
                    isLocked -> ({ Text("已锁定，请 $remainingLockSeconds 秒后再试") })
                    errorMessage != null -> ({ Text(errorMessage!!) })
                    else -> null
                },
                singleLine = true,
                modifier = Modifier
                    .size(width = 200.dp, height = 80.dp)
                    .focusRequester(focusRequester)
            )
        }
    }
}
