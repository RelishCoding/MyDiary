package com.mydiary

import android.app.Application
import com.mydiary.data.repository.TrashCleaner
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class MyDiaryApp : Application() {

    @Inject
    lateinit var trashCleaner: TrashCleaner

    // 清理是一次性后台任务，不跟随任何生命周期；SupervisorJob 保证它出错也不会牵连别的任务
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // 回收站过期清理（P2-3）：冷启动时跑一次，放在后台不阻塞启动。
        // 生成的 Hilt_MyDiaryApp 在 onCreate 里先完成注入再调 super，所以此处 trashCleaner 已可用。
        appScope.launch { trashCleaner.purgeExpired() }
    }
}
