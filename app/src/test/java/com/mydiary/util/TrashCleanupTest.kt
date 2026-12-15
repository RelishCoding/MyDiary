package com.mydiary.util

import com.mydiary.data.settings.TrashRetention
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 回收站过期清理的时间换算（P2-3）。
 *
 * 真正的删除在 DAO 里，纯 JVM 测不到；这里只保证阈值与剩余天数的算法正确，
 * 以及「已到期」与「会被 SQL 删掉」两个判断不矛盾。
 */
class TrashCleanupTest {

    private val now = 1_767_225_600_000L // 2026-01-01 00:00:00 UTC，固定值避免测试随时间漂移
    private val day = TrashCleanup.MILLIS_PER_DAY

    @Test
    fun `阈值是当前时刻往前推保留天数`() {
        assertEquals(now - 30 * day, TrashCleanup.cutoffMillis(30, now))
        assertEquals(now - 7 * day, TrashCleanup.cutoffMillis(7, now))
    }

    @Test
    fun `刚删除的日记剩余天数等于保留天数`() {
        assertEquals(30, TrashCleanup.daysRemaining(now, 30, now))
    }

    @Test
    fun `剩余时间不足一天时向上取整为一天`() {
        // 还剩 3 小时：不能显示成「还剩 0 天」，那和已到期混淆
        val deletedAt = now - 30 * day + 3 * 60 * 60 * 1000L
        assertEquals(1, TrashCleanup.daysRemaining(deletedAt, 30, now))
    }

    @Test
    fun `到期当天剩余为零`() {
        assertEquals(0, TrashCleanup.daysRemaining(now - 30 * day, 30, now))
        assertEquals(0, TrashCleanup.daysRemaining(now - 100 * day, 30, now))
    }

    @Test
    fun `已过期的日记必然早于阈值，两处判断一致`() {
        val deletedAt = now - 31 * day
        val cutoff = TrashCleanup.cutoffMillis(30, now)
        assertEquals(true, deletedAt < cutoff)
        assertEquals(0, TrashCleanup.daysRemaining(deletedAt, 30, now))
    }

    @Test
    fun `保留期内的日记不早于阈值`() {
        val deletedAt = now - 29 * day
        assertEquals(false, deletedAt < TrashCleanup.cutoffMillis(30, now))
        assertEquals(1, TrashCleanup.daysRemaining(deletedAt, 30, now))
    }

    @Test
    fun `从不自动清理时不返回剩余天数`() {
        assertNull(TrashCleanup.daysRemaining(now - 100 * day, 0, now))
        assertNull(TrashCleanup.daysRemaining(now, -1, now))
    }

    @Test
    fun `保留时长按天数还原，未知值回落到 30 天`() {
        assertEquals(TrashRetention.SEVEN, TrashRetention.fromDays(7))
        assertEquals(TrashRetention.THIRTY, TrashRetention.fromDays(30))
        assertEquals(TrashRetention.NINETY, TrashRetention.fromDays(90))
        assertEquals(TrashRetention.NEVER, TrashRetention.fromDays(0))
        assertEquals(TrashRetention.THIRTY, TrashRetention.fromDays(45))
    }
}
