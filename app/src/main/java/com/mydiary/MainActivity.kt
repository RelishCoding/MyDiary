package com.mydiary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.mydiary.ui.navigation.MyDiaryNavigation
import com.mydiary.ui.screen.lock.LockScreen
import com.mydiary.ui.screen.lock.LockViewModel
import com.mydiary.ui.theme.MyDiaryTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyDiaryTheme {
                val lockViewModel: LockViewModel = hiltViewModel()
                val isUnlocked by lockViewModel.isUnlocked.collectAsStateWithLifecycle()
                val hasPin by lockViewModel.hasPin.collectAsStateWithLifecycle()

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
