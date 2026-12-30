package com.example.c001apk.compose.ui

import com.example.c001apk.compose.logic.datastore.UserPreferencesCompat
import com.example.c001apk.compose.logic.smid.withDigitalUnionId
import org.junit.Assert.*
import org.junit.Test

class DigitalUnionIdentityTest {
    @Test
    fun applyingIdMigratesProtocolDefaultsAndPreservesThemeAndAccount() {
        val original =
            UserPreferencesCompat.default()
                .copy(
                    versionName = "13.4.1",
                    versionCode = "2312121",
                    apiVersion = "13",
                    uid = "test-user",
                    token = "test-token",
                    pureBlack = true,
                )
        val updated = original.withDigitalUnionId("test-device-id-123456")
        assertEquals("test-device-id-123456", updated.szlmId)
        assertEquals("16.7.5", updated.versionName)
        assertEquals("2612081", updated.versionCode)
        assertTrue(updated.xAppDevice.isNotBlank())
        assertTrue(updated.userAgent.contains("CoolMarket/16.7.5-2612081"))
        assertEquals(original.uid, updated.uid)
        assertEquals(original.token, updated.token)
        assertTrue(updated.pureBlack)

        val previousDefault =
            UserPreferencesCompat.default()
                .copy(
                    versionName = "16.7.0",
                    versionCode = "2610291",
                    apiVersion = "16",
                    uid = "test-user",
                    token = "test-token",
                    pureBlack = true,
                )
        val upgraded = previousDefault.withDigitalUnionId("test-device-id-123456")
        assertEquals("16.7.5", upgraded.versionName)
        assertEquals("2612081", upgraded.versionCode)
        assertTrue(upgraded.userAgent.contains("CoolMarket/16.7.5-2612081"))
    }
}
