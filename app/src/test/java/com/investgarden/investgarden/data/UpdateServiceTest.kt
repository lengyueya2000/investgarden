package com.investgarden.investgarden.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 评审 B4：更新校验逻辑的 JVM 单元测试（无网络、无 Android 运行时依赖）。
 */
class UpdateServiceTest {
    private val service = UpdateService("2.0.6", "lengyueya2000", "investgarden")

    @Test
    fun `v prefix remote version is newer`() {
        assertTrue(service.isNewer("v2.0.7"))
    }

    @Test
    fun `double digit minor version is newer`() {
        assertTrue(service.isNewer("2.10.0"))
    }

    @Test
    fun `equal version is not newer`() {
        assertFalse(service.isNewer("2.0.6"))
        assertFalse(service.isNewer("v2.0.6"))
    }

    @Test
    fun `older version is not newer`() {
        assertFalse(service.isNewer("2.0.5"))
        assertFalse(service.isNewer("1.9.9"))
    }

    @Test
    fun `uppercase V prefix is handled`() {
        assertTrue(service.isNewer("V2.0.7"))
        assertFalse(service.isNewer("V2.0.6"))
    }

    @Test
    fun `prerelease suffix is ignored numeric prefix only`() {
        assertTrue(service.isNewer("2.0.7-beta"))
        assertTrue(service.isNewer("v2.0.8-rc.1"))
        // 后缀不会制造虚假的新版本：同数字版本 + 后缀仍视为相等
        assertFalse(service.isNewer("2.0.6-beta"))
    }

    @Test
    fun `four component version compares all components`() {
        assertTrue(service.isNewer("2.0.6.1"))
        assertFalse(service.isNewer("2.0.6.0"))
        assertFalse(service.isNewer("2.0"))
    }

    @Test
    fun `safe segment accepts owner repo shapes`() {
        assertTrue(service.safeSegment("lengyueya2000"))
        assertTrue(service.safeSegment("investgarden"))
        assertTrue(service.safeSegment("a.b-c_d"))
    }

    @Test
    fun `safe segment rejects injection shapes`() {
        assertFalse(service.safeSegment(""))
        assertFalse(service.safeSegment("a/b"))
        assertFalse(service.safeSegment("a b"))
        assertFalse(service.safeSegment("a?b"))
        assertFalse(service.safeSegment("../evil"))
    }

    @Test
    fun `browser url must be https`() {
        assertTrue(service.isHttpsUrl("https://release-assets.githubusercontent.com/app.apk"))
        assertTrue(service.isHttpsUrl("HTTPS://api.github.com/x"))
        assertFalse(service.isHttpsUrl("http://example.com/app.apk"))
        assertFalse(service.isHttpsUrl("file:///sdcard/app.apk"))
        assertFalse(service.isHttpsUrl(""))
    }
}
