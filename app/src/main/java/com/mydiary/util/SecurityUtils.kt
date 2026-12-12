package com.mydiary.util

import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * PIN 码哈希与验证。
 *
 * 存储格式：`pbkdf2$<算法标记>$<迭代次数>$<盐 hex>$<哈希 hex>`，
 * 例如 `pbkdf2$sha256$120000$0f1e…$9a8b…`。
 *
 * 算法与迭代次数都写在存储值里，以后调参不需要迁移数据。
 * 旧版本存的是「无盐 SHA-256 单次哈希」，这里仍然能验证，
 * 验证通过后由调用方（PinAuthenticator）立即用新算法重写。
 */
object SecurityUtils {

    private const val PREFIX = "pbkdf2"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_LENGTH_BYTES = 16

    private const val TAG_SHA256 = "sha256"
    private const val TAG_SHA1 = "sha1"
    private const val ALGORITHM_SHA256 = "PBKDF2WithHmacSHA256"
    private const val ALGORITHM_SHA1 = "PBKDF2WithHmacSHA1"

    private val secureRandom = SecureRandom()

    /** 生成新格式哈希（含随机盐），用于设置 / 修改密码 */
    fun hashPin(pin: String): String {
        val salt = ByteArray(SALT_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
        val algorithm = preferredAlgorithm()
        val hash = pbkdf2(pin, salt, ITERATIONS, algorithm)
        return listOf(
            PREFIX,
            tagOf(algorithm),
            ITERATIONS.toString(),
            salt.toHex(),
            hash.toHex()
        ).joinToString("$")
    }

    /**
     * 校验 PIN。计算量较大（12 万次迭代），务必在非主线程调用。
     */
    fun verifyPin(pin: String, stored: String): PinVerifyResult {
        val parts = stored.split('$')
        if (parts.size != 5 || parts[0] != PREFIX) {
            // 不符合新格式：按旧版无盐 SHA-256 十六进制串尝试
            return if (isLegacyMatch(pin, stored)) PinVerifyResult.LegacySuccess else PinVerifyResult.Failure
        }

        val algorithm = when (parts[1]) {
            TAG_SHA256 -> ALGORITHM_SHA256
            TAG_SHA1 -> ALGORITHM_SHA1
            else -> return PinVerifyResult.Failure
        }
        val iterations = parts[2].toIntOrNull()?.takeIf { it > 0 } ?: return PinVerifyResult.Failure
        val salt = parts[3].hexToBytesOrNull() ?: return PinVerifyResult.Failure
        val expected = parts[4].hexToBytesOrNull() ?: return PinVerifyResult.Failure

        val actual = try {
            pbkdf2(pin, salt, iterations, algorithm)
        } catch (_: NoSuchAlgorithmException) {
            return PinVerifyResult.Failure
        }

        return if (MessageDigest.isEqual(actual, expected)) {
            PinVerifyResult.Success
        } else {
            PinVerifyResult.Failure
        }
    }

    private fun preferredAlgorithm(): String = try {
        SecretKeyFactory.getInstance(ALGORITHM_SHA256)
        ALGORITHM_SHA256
    } catch (_: NoSuchAlgorithmException) {
        // 极少数 ROM 缺少 SHA256 变体时退回 SHA1；算法标记会写进存储值，验证时按标记走
        ALGORITHM_SHA1
    }

    private fun tagOf(algorithm: String): String =
        if (algorithm == ALGORITHM_SHA256) TAG_SHA256 else TAG_SHA1

    private fun pbkdf2(pin: String, salt: ByteArray, iterations: Int, algorithm: String): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(algorithm).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun isLegacyMatch(pin: String, stored: String): Boolean {
        val storedBytes = stored.hexToBytesOrNull() ?: return false
        val legacy = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray())
        return MessageDigest.isEqual(legacy, storedBytes)
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytesOrNull(): ByteArray? {
        if (isEmpty() || length % 2 != 0) return null
        val bytes = ByteArray(length / 2)
        for (i in bytes.indices) {
            val high = Character.digit(this[i * 2], 16)
            val low = Character.digit(this[i * 2 + 1], 16)
            if (high < 0 || low < 0) return null
            bytes[i] = ((high shl 4) or low).toByte()
        }
        return bytes
    }
}

/** [SecurityUtils.verifyPin] 的结果 */
sealed interface PinVerifyResult {
    /** 验证通过，存储值已是新格式 */
    data object Success : PinVerifyResult

    /** 验证通过，但存储的是旧版无盐哈希，调用方应立即用新算法重写 */
    data object LegacySuccess : PinVerifyResult

    data object Failure : PinVerifyResult
}
