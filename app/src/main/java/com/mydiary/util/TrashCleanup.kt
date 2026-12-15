package com.mydiary.util

/**
 * 回收站过期清理的时间换算（P2-3）。
 *
 * 纯函数、不依赖 Android，所以能进纯 JVM 单测；真正的删除在 DAO 里按时间戳比对。
 *
 * 保留期按「24 小时 × 天数」换算，不按自然日对齐：实现简单，也不会因为夏令时
 * （某些时区的一天是 23 或 25 小时）让同一天内的两次判断结果不一致。
 */
object TrashCleanup {

    /** 一天的毫秒数，固定按 24 小时算 */
    const val MILLIS_PER_DAY: Long = 24L * 60 * 60 * 1000

    /**
     * 清理阈值：移入回收站的时间早于这个时间戳的日记会被彻底删除。
     *
     * [retentionDays] <= 0 表示「从不自动清理」，调用方应直接跳过清理，
     * 不要把这个值传进 SQL（否则会算出未来的阈值，把整个回收站清空）。
     */
    fun cutoffMillis(retentionDays: Int, now: Long): Long =
        now - retentionDays * MILLIS_PER_DAY

    /**
     * 距离自动清理还剩几天，向上取整（剩 3 小时算 1 天）；已到期返回 0。
     *
     * [retentionDays] <= 0（从不自动清理）时返回 null，表示界面上不显示剩余时间。
     */
    fun daysRemaining(deletedAt: Long, retentionDays: Int, now: Long): Int? {
        if (retentionDays <= 0) return null
        val remaining = deletedAt + retentionDays * MILLIS_PER_DAY - now
        if (remaining <= 0L) return 0
        // 向上取整，避免「还剩 3 小时」被显示成「还剩 0 天」
        return ((remaining + MILLIS_PER_DAY - 1) / MILLIS_PER_DAY).toInt()
    }
}
