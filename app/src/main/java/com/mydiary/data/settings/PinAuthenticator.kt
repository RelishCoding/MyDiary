package com.mydiary.data.settings

import com.mydiary.util.PinLockout
import com.mydiary.util.PinVerifyResult
import com.mydiary.util.SecurityUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** PIN 校验结果（锁屏与设置页共用同一套语义） */
sealed interface PinAuthResult {
    data object Success : PinAuthResult

    /** 密码错误，还剩 [remainingAttempts] 次机会 */
    data class Failure(val remainingAttempts: Int) : PinAuthResult

    /** 处于冷却中，还需等待 [remainingSeconds] 秒 */
    data class Locked(val remainingSeconds: Int) : PinAuthResult
}

/**
 * PIN 校验的唯一入口：负责冷却拦截、失败计数、旧版哈希升级。
 *
 * 锁屏（LockViewModel）和设置页关闭密码（SettingsViewModel）都走这里，
 * 避免两处各写一套计数逻辑导致冷却被绕过。
 */
@Singleton
class PinAuthenticator @Inject constructor(
    private val settingsDataStore: SettingsDataStore
) {

    /** 剩余冷却秒数，0 表示未锁定；锁定期间每秒递减，冷却结束后自动归零 */
    @OptIn(ExperimentalCoroutinesApi::class)
    val remainingLockSeconds: Flow<Int> = settingsDataStore.pinLockedUntil.flatMapLatest { until ->
        if (until <= System.currentTimeMillis()) {
            flowOf(0)
        } else {
            flow {
                while (true) {
                    val remaining = remainingSeconds(until)
                    emit(remaining)
                    if (remaining == 0) break
                    delay(1000)
                }
            }
        }
    }

    /**
     * 校验 PIN。PBKDF2 迭代开销较大，整体切到 Default 调度器，避免卡主线程。
     * 冷却期间直接返回 [PinAuthResult.Locked]，不做哈希计算。
     */
    suspend fun verify(pin: String): PinAuthResult = withContext(Dispatchers.Default) {
        val now = System.currentTimeMillis()
        val lockedUntil = settingsDataStore.getPinLockedUntil()
        if (lockedUntil > now) {
            return@withContext PinAuthResult.Locked(remainingSeconds(lockedUntil))
        }

        val stored = settingsDataStore.getPinHash()
            ?: return@withContext PinAuthResult.Failure(0)

        when (SecurityUtils.verifyPin(pin, stored)) {
            PinVerifyResult.Success -> {
                ignoreFailure { settingsDataStore.resetPinFailures() }
                PinAuthResult.Success
            }

            PinVerifyResult.LegacySuccess -> {
                // 旧版无盐哈希验证通过：立刻用新算法重写，避免继续裸奔
                ignoreFailure { settingsDataStore.setPinHash(SecurityUtils.hashPin(pin)) }
                ignoreFailure { settingsDataStore.resetPinFailures() }
                PinAuthResult.Success
            }

            PinVerifyResult.Failure -> recordFailure(now)
        }
    }

    /** 设置 / 修改 / 关闭密码后调用，给新密码一个干净的计数 */
    suspend fun resetLockout() {
        settingsDataStore.resetPinFailures()
    }

    private suspend fun recordFailure(now: Long): PinAuthResult {
        // 计数写入失败时宁可少记一次，也不能把人关在门外
        val attempts = ignoreFailure { settingsDataStore.recordPinFailure() }
            ?: return PinAuthResult.Failure(0)
        val lockSeconds = PinLockout.lockSecondsFor(attempts)
        if (lockSeconds <= 0) {
            return PinAuthResult.Failure(PinLockout.MAX_ATTEMPTS - attempts)
        }
        ignoreFailure { settingsDataStore.setPinLockedUntil(now + lockSeconds * 1000) }
        return PinAuthResult.Locked(lockSeconds.toInt())
    }

    /**
     * 执行一次持久化写入，失败时返回 null 而不是抛异常：
     * 解锁路径上的写盘问题不应该把人关在门外。
     * 协程取消必须继续向上抛，否则会破坏结构化并发。
     */
    private suspend fun <T> ignoreFailure(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    /** 向上取整，避免还差几十毫秒时显示「0 秒」却仍被拦截 */
    private fun remainingSeconds(until: Long): Int {
        val millis = until - System.currentTimeMillis()
        if (millis <= 0) return 0
        return ((millis + 999) / 1000).toInt()
    }
}
