package com.mydiary

import android.app.Activity
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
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

            MyDiaryTheme(themeMode = themeMode, themeColor = themeColor) {
                val lockViewModel: LockViewModel = hiltViewModel()
                val isUnlocked by lockViewModel.isUnlocked.collectAsStateWithLifecycle()
                val hasPin by lockViewModel.hasPin.collectAsStateWithLifecycle()

                // 解锁兜底：从锁屏切换到主界面时，LockScreen 被销毁可能让 IME 失去
                // 目标 view 而残留，这里在 Activity/Window 层再强制 hide 一次，
                // 与 LockScreen 内部的 keyboardController.hide() 形成双重保险。
                val context = LocalContext.current
                LaunchedEffect(isUnlocked) {
                    if (isUnlocked) {
                        val imm = context.getSystemService(InputMethodManager::class.java)
                        val token = (context as? Activity)?.window?.decorView?.windowToken
                        if (token != null) {
                            imm.hideSoftInputFromWindow(token, 0)
                        }
                    }
                }

                if (hasPin && !isUnlocked) {
                    LockScreen(
                        onUnlocked = { lockViewModel.unlock() }
                    )
                } else {
                    val navController = rememberNavController()
                    MyDiaryNavigation(navController = navController)
                }
            }
        }
    }
}
