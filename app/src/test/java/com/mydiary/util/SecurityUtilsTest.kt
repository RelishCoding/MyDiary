package com.mydiary.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class SecurityUtilsTest {

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun stored(vararg parts: String): String = parts.joinToString("$")

    @Test
    fun `hashPin 输出五段新格式`() {
        val parts = SecurityUtils.hashPin("1234").split('$')
        assertEquals(5, parts.size)
        assertEquals("pbkdf2", parts[0])
        assertTrue(parts[1] == "sha256" || parts[1] == "sha1")
        assertEquals("120000", parts[2])
        assertEquals(32, parts[3].length)   // 16 字节盐的 hex
        assertEquals(64, parts[4].length)   // 256 位哈希的 hex
    }

    @Test
    fun `每次哈希的盐都不同`() {
        assertNotEquals(SecurityUtils.hashPin("1234"), SecurityUtils.hashPin("1234"))
    }

    @Test
    fun `正确的 PIN 验证通过`() {
        val hash = SecurityUtils.hashPin("1234")
        assertEquals(PinVerifyResult.Success, SecurityUtils.verifyPin("1234", hash))
    }

    @Test
    fun `错误的 PIN 验证失败`() {
        val hash = SecurityUtils.hashPin("1234")
        assertEquals(PinVerifyResult.Failure, SecurityUtils.verifyPin("9999", hash))
        assertEquals(PinVerifyResult.Failure, SecurityUtils.verifyPin("123", hash))
    }

    @Test
    fun `旧版无盐 SHA-256 验证通过并要求升级`() {
        val legacy = MessageDigest.getInstance("SHA-256").digest("1234".toByteArray()).toHex()
        assertEquals(PinVerifyResult.LegacySuccess, SecurityUtils.verifyPin("1234", legacy))
        assertEquals(PinVerifyResult.Failure, SecurityUtils.verifyPin("9999", legacy))
    }

    @Test
    fun `sha1 标记的存储值也能验证`() {
        // 手工构造一个 PBKDF2WithHmacSHA1 的存储值，确认算法标记被正确解析
        val salt = ByteArray(16) { it.toByte() }
        val hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            .generateSecret(PBEKeySpec("1234".toCharArray(), salt, 1000, 256))
            .encoded
        val value = stored("pbkdf2", "sha1", "1000", salt.toHex(), hash.toHex())
        assertEquals(PinVerifyResult.Success, SecurityUtils.verifyPin("1234", value))
        assertEquals(PinVerifyResult.Failure, SecurityUtils.verifyPin("0000", value))
    }

    @Test
    fun `格式损坏时验证失败`() {
        // 段数不对（走旧版兜底，但内容不是合法 hex）
        assertEquals(PinVerifyResult.Failure, SecurityUtils.verifyPin("1234", stored("pbkdf2", "sha256", "120000")))
        // 未知算法标记
        assertEquals(PinVerifyResult.Failure, SecurityUtils.verifyPin("1234", stored("pbkdf2", "md5", "120000", "aa", "bb")))
        // 迭代次数不是数字
        assertEquals(PinVerifyResult.Failure, SecurityUtils.verifyPin("1234", stored("pbkdf2", "sha256", "abc", "aa", "bb")))
        // 盐不是合法 hex
        assertEquals(PinVerifyResult.Failure, SecurityUtils.verifyPin("1234", stored("pbkdf2", "sha256", "120000", "zz", "bb")))
        // 迭代次数为 0
        assertEquals(PinVerifyResult.Failure, SecurityUtils.verifyPin("1234", stored("pbkdf2", "sha256", "0", "aa", "bb")))
    }

    @Test
    fun `空存储值验证失败`() {
        assertEquals(PinVerifyResult.Failure, SecurityUtils.verifyPin("1234", ""))
    }
}
