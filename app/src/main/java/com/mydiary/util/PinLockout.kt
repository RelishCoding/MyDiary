package com.mydiary.util

/**
 * PIN 连续错误后的冷却策略（纯函数，锁屏与设置页共用）。
 *
 * 连续错误达到 [MAX_ATTEMPTS] 次后进入冷却，冷却时长随错误次数翻倍：
 * 30 秒 → 60 秒 → 120 秒 → 240 秒 → 封顶 5 分钟。验证成功后计数清零。
 * 计数与冷却截止时间都持久化在 DataStore，杀进程重开不会重置。
 */
object PinLockout {

    const val MAX_ATTEMPTS = 5
    const val BASE_LOCK_SECONDS = 30L
    const val MAX_LOCK_SECONDS = 300L

    /** 累计失败 [attempts] 次后应冷却多少秒；未达到阈值返回 0 */
    fun lockSecondsFor(attempts: Int): Long {
        if (attempts < MAX_ATTEMPTS) return 0L
        val shift = (attempts - MAX_ATTEMPTS).coerceIn(0, 8)
        return (BASE_LOCK_SECONDS shl shift).coerceAtMost(MAX_LOCK_SECONDS)
    }
}
