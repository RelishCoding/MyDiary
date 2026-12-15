package com.mydiary.data.repository

import com.mydiary.data.settings.SettingsDataStore
import com.mydiary.util.TrashCleanup
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 回收站过期清理（P2-3）。
 *
 * 触发时机只有两个：App 冷启动（[com.mydiary.MyDiaryApp]）与进入回收站页面
 * （[com.mydiary.ui.screen.trash.TrashViewModel]）。没有用 WorkManager 定期执行——
 * 用户不打开 App 时，过期的日记会继续留在回收站里，但它们本来就不参与任何查询、
 * 统计与导出，多留几天没有实际影响，也就不值得为它引入新依赖。
 */
@Singleton
class TrashCleaner @Inject constructor(
    private val repository: DiaryRepository,
    private val settingsDataStore: SettingsDataStore
) {

    /**
     * 彻底删除已过保留期的回收站日记，返回删除的篇数。
     * 保留期设为「从不自动清理」时什么都不做，返回 0。
     */
    suspend fun purgeExpired(now: Long = System.currentTimeMillis()): Int {
        val retentionDays = settingsDataStore.getTrashRetentionDays()
        if (retentionDays <= 0) return 0
        return repository.purgeTrashBefore(TrashCleanup.cutoffMillis(retentionDays, now))
    }
}
