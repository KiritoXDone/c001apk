package com.example.c001apk.compose.logic.update

import org.junit.Assert.*
import org.junit.Test

class ReleaseInfoTest {
    @Test
    fun comparesSemanticVersionAndIgnoresBuildIdentifiers() {
        val beta = requireNotNull(AppVersion.parse("v1.10.0-beta.10+build.12"))
        assertTrue(beta > requireNotNull(AppVersion.parse("1.9.9")))
        assertTrue(beta > requireNotNull(AppVersion.parse("1.10.0-beta.9")))
        assertTrue(beta < requireNotNull(AppVersion.parse("1.10.0")))
        assertEquals("1.10.0-beta.10", beta.toString())
        assertEquals(beta, AppVersion.parse("1.10.0-beta.10+build.13"))
        assertEquals(AppVersion(1, 3, 5), AppVersion.parse("v1.3.5+build2"))
    }

    @Test
    fun rejectsLegacySuffixesAndInvalidVersionNumbers() {
        val invalidVersions = listOf(
            "1.4.0-beta1", "1.4.0-release", "1.4.0-miuix+abcdef", "hash-miuix",
            "1.4.0-beta", "1.4.0-beta.0", "1.4.0-beta.01", "1.4.0-beta.1.2",
            "01.4.0", "1.04.0", "1.4.00", "1.4.0+build..2", "1.4.0+.",
            "999999999999999999999999.2.3", "1.4.0-beta.999999999999999999999999",
        )
        for (value in invalidVersions) {
            assertNull(value, AppVersion.parse(value))
        }
    }

    private fun release(prerelease: Boolean = false, assets: String = "", tag: String = "v1.4.0") =
        """{
      "draft":false,"prerelease":$prerelease,"tag_name":"$tag","body":"# Notes\nFull notes",
      "published_at":"2026-10-24T00:00:00Z","html_url":"https://github.com/owner/miuix/releases/tag/$tag",
      "assets":[$assets]
    }"""

    private fun asset(name: String, path: String = "owner/miuix") =
        """{"name":"$name","id":42,"size":123,"digest":"sha256:${"a".repeat(64)}",
            "browser_download_url":"https://github.com/$path/releases/download/v1.4.0/$name"}"""

    @Test
    fun matchesAbiAndPreservesFullNotes() {
        val info =
            ReleaseInfo.parse(
                release(
                    assets =
                        listOf(
                                asset("app-x86_64.apk"),
                                asset("app-arm64-v8a.apk"),
                                asset("app-universal.apk"),
                            )
                            .joinToString(","),
                ),
                "owner/miuix",
                listOf("arm64-v8a"),
            )
        assertTrue(info.asset!!.url.endsWith("app-arm64-v8a.apk"))
        assertEquals("# Notes\nFull notes", info.notes)
    }

    @Test
    fun fallsBackToPageForWrongAbiOrForeignRepository() {
        val info =
            ReleaseInfo.parse(
                release(
                    assets =
                        listOf(asset("app-x86_64.apk"), asset("app-arm64-v8a.apk", "other/project"))
                            .joinToString(","),
                ),
                "owner/miuix",
                listOf("arm64-v8a"),
            )
        assertNull(info.asset)
    }

    @Test
    fun skipsMalformedAssetsAndDoesNotConfuseX86WithX86_64() {
        val assets = listOf(
            asset("app-x86_64.apk"),
            asset("app-x86.apk").replace("\"app-x86.apk\"", "null"),
            asset("app-universal.apk"),
        )
        val info = ReleaseInfo.parse(release(assets = assets.joinToString(",")), "owner/miuix", listOf("x86"))
        assertTrue(requireNotNull(info.asset).url.endsWith("app-universal.apk"))
    }

    @Test
    fun requiresVerifiableAssetForThisRelease() {
        val apk = asset("app-arm64.apk")
        fun parse(item: String) = ReleaseInfo.parse(release(assets = item), "owner/miuix", listOf("arm64-v8a"))
        assertNull(parse(apk.replace("sha256:", "")).asset)
        assertNull(parse(apk.replace("123", "0")).asset)
        assertNull(parse(apk.replace("v1.4.0", "v1.4.1")).asset)
        assertNull(parse(apk.replace("42", "null")).asset)
        val info = parse(apk.replace("/app-arm64.apk", "/app-arm64.apk?temporary=1#asset"))
        val asset = requireNotNull(info.asset)
        assertFalse("temporary" in asset.url)
        val ready = UpdateState(info, UpdateStatus.READY)
        assertTrue(ready.matches(info.copy(notes = "Revised")))
        assertFalse(ready.matches(info.copy(asset = asset.copy(id = 43))))
        assertFalse(ready.matches(info.copy(asset = asset.copy(sha256 = "b".repeat(64)))))
        assertFalse(ready.matches(info.copy(version = AppVersion(1, 4, 1))))
    }

    @Test
    fun updateFeedSelectsTheNewestValidRelease() {
        val entries = listOf(
            release(prerelease = true, tag = "v1.5.0-beta.9"),
            release(prerelease = true, tag = "v2.0.0-beta12"),
            release(prerelease = true, tag = "v1.5.0-beta.10"),
            release(tag = "v2.0.0-beta.1"),
            release(prerelease = true, tag = "v2.0.0"),
            release(),
        )
        fun latest(items: List<String>) = ReleaseInfo.latestOnPage(
            items.joinToString(prefix = "[", postfix = "]"), "owner/miuix", listOf("arm64-v8a"),
        )?.tag
        assertEquals("v1.5.0-beta.10", latest(entries))
        assertEquals("v1.5.0", latest(entries + release(tag = "v1.5.0")))
    }

    @Test
    fun rejectsPrereleases() {
        assertTrue(
            runCatching {
                ReleaseInfo.parse(
                    release(prerelease = true, tag = "v1.4.0-beta.1"),
                    "owner/miuix",
                    listOf("arm64-v8a"),
                )
            }
                .isFailure,
        )
    }
}
