package com.mydiary

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.mydiary.ui.navigation.MyDiaryNavigation
import com.mydiary.ui.screen.lock.LockScreen
import com.mydiary.ui.screen.lock.LockViewModel
import com.mydiary.ui.screen.settings.SettingsViewModel
import com.mydiary.ui.theme.MyDiaryTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
            val themeColor by settingsViewModel.themeColor.collectAsStateWithLifecycle()
            val screenSecure by settingsViewModel.screenSecure.collectAsStateWithLifecycle()

            // 防截图、防任务概览图泄露。锁屏 Dialog 默认继承该标记，所以对锁屏同样生效。
            LaunchedEffect(screenSecure) {
                if (screenSecure) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            MyDiaryTheme(themeMode = themeMode, themeColor = themeColor) {
                val lockViewModel: LockViewModel = hiltViewModel()
                val hasPin by lockViewModel.hasPin.collectAsStateWithLifecycle()
                val isUnlocked by lockViewModel.isUnlocked.collectAsStateWithLifecycle()
                val locked = hasPin == true && !isUnlocked

                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current

                // 自动上锁：退后台记时间戳，回前台再判断是否超过宽限期。
                // 用 ON_STOP 而不是 ON_PAUSE：分屏、权限弹窗、分享面板只会触发 ON_PAUSE，
                // 用 ON_PAUSE 会导致点一次分享就上锁。旋转屏幕同样会走 ON_STOP，
                // 但它属于配置变更，不算退后台。
                DisposableEffect(lifecycleOwner, lockViewModel) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_STOP ->
                                if (context is Activity && !context.isChangingConfigurations) {
                                    lockViewModel.onBackgrounded()
                                }

                            Lifecycle.Event.ON_START -> lockViewModel.onForegrounded()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                // 解锁兜底：从锁屏切换到主界面时，LockScreen 被销毁可能让 IME 失去
                // 目标 view 而残留，这里在 Activity/Window 层再强制 hide 一次，
                // 与 LockScreen 内部的 keyboardController.hide() 形成双重保险。
                LaunchedEffect(isUnlocked) {
                    if (isUnlocked) {
                        val imm = context.getSystemService(InputMethodManager::class.java)
                        val token = (context as? Activity)?.window?.decorView?.windowToken
                        if (token != null) {
                            imm.hideSoftInputFromWindow(token, 0)
                        }
                    }
                }

                val navController = rememberNavController()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    // hasPin 为 null 表示 PIN 状态还没读出来，先不渲染内容，
                    // 否则冷启动会在锁屏出现之前闪一下日记
                    if (hasPin != null) {
                        MyDiaryNavigation(navController = navController)
                    }
                    // 锁屏盖在导航之上而不是替换它，理由见 LockScreen 的说明
                    if (locked) {
                        LockScreen(
                            viewModel = lockViewModel,
                            onUnlocked = { lockViewModel.unlock() }
                        )
                    }
                }
            }
        }
    }
}
