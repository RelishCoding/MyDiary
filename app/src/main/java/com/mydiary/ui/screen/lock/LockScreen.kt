package com.mydiary.ui.screen.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mydiary.data.settings.PinAuthResult
import com.mydiary.util.Constants
import kotlinx.coroutines.delay

/**
 * 锁屏。
 *
 * 必须以全屏 Dialog 的形式盖在导航内容之上，不能替换导航：替换会让 NavHost 重新
 * setGraph，返回栈和编辑页 ViewModel 会被一起清掉，正在写的日记就丢了。
 * 用 Dialog 还能盖住已经打开的对话框，并且默认继承宿主窗口的 FLAG_SECURE
 * （SecureFlagPolicy.Inherit），防截图设置对锁屏同样生效。
 */
@Composable
fun LockScreen(
    onUnlocked: () -> Unit,
    viewModel: LockViewModel = hiltViewModel()
) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            // 返回键必须被吞掉，否则会穿透到底下的导航栈
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        LockScreenContent(onUnlocked = onUnlocked, viewModel = viewModel)
    }
}

@Composable
private fun LockScreenContent(
    onUnlocked: () -> Unit,
    viewModel: LockViewModel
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
        modifier = Modifier
            .fillMaxSize()
            // Dialog 窗口背景是透明的，必须自己铺一层不透明底色，否则会透出下面的日记
            .background(MaterialTheme.colorScheme.background)
            // 键盘弹出时把整块内容顶到键盘上方：居中布局下输入框正好落在键盘区域里，
            // 会被完全挡住，而 Dialog 窗口本身不会随 IME 调整大小
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // 屏幕很矮或系统字体放大时内容会超出可视区，留一层滚动兜底
                .verticalScroll(rememberScrollState()),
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
                style = MaterialTheme.typography.titleLarge,
                // Dialog 的内容不经过 Surface，LocalContentColor 仍是默认黑色，深色主题下看不清
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(16.dp))

            LockMessage(
                message = when {
                    isLocked -> "已锁定，请 $remainingLockSeconds 秒后再试"
                    else -> errorMessage
                }
            )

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
                singleLine = true,
                modifier = Modifier
                    .width(200.dp)
                    .focusRequester(focusRequester)
            )
        }
    }
}

/**
 * 错误与锁定提示。
 *
 * 放在输入框上方，而不是 OutlinedTextField 的 supportingText：supportingText 紧贴输入框
 * 底部，键盘弹出后正好被 IME 挡住，用户只能看到输入框变红。宽度固定、最小高度固定，
 * 倒计时秒数变化时提示块不会抖，输入框也不会上下跳。
 */
@Composable
private fun LockMessage(message: String?) {
    Box(
        modifier = Modifier.heightIn(min = 64.dp),
        contentAlignment = Alignment.Center
    ) {
        if (message != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .width(280.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}
