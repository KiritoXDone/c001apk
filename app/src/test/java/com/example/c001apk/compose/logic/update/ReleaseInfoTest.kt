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

    private val official = "c001apk-v1.4.0-android-arm64.apk"

    private fun asset(name: String = official, path: String = "owner/miuix") =
        """{"name":"$name","state":"uploaded","id":42,"size":123,"digest":"sha256:${"a".repeat(64)}",
            "browser_download_url":"https://github.com/$path/releases/download/v1.4.0/$name"}"""

    @Test
    fun matchesAbiAndPreservesFullNotes() {
        val info =
            ReleaseInfo.parse(
                release(
                    assets =
                        listOf(
                                asset("helper-arm64.apk"),
                                asset("app-universal.apk"),
                                asset(),
                            )
                            .joinToString(","),
                ),
                "owner/miuix",
                listOf("arm64-v8a"),
            )
        assertTrue(info.asset!!.url.endsWith(official))
        assertEquals("# Notes\nFull notes", info.notes)
    }

    @Test
    fun fallsBackToPageForWrongAbiOrForeignRepository() {
        val info =
            ReleaseInfo.parse(
                release(
                    assets =
                        listOf(asset("app-x86_64.apk"), asset(official, "other/project"))
                            .joinToString(","),
                ),
                "owner/miuix",
                listOf("arm64-v8a"),
            )
        assertNull(info.asset)
    }

    @Test
    fun skipsMalformedAndUnpublishedAssetsAndRequiresArm64() {
        val invalid = listOf("null", "42", "{}", asset("demo-riscv64.apk"), asset("app-universal.apk"),
            asset("other-arm64.apk"), asset().replace("uploaded", "starter"))
        fun parse(items: List<String>, abi: String) =
            ReleaseInfo.parse(release(assets = items.joinToString(",")), "owner/miuix", listOf(abi))
        assertNull(parse(invalid, "arm64-v8a").asset)
        assertNull(parse(invalid + asset(), "x86").asset)
        val info = parse(invalid + asset(), "arm64-v8a")
        assertTrue(requireNotNull(info.asset).url.endsWith(official))
        assertFalse(info.copy(tag = "v1.4.1").canDownload("owner/miuix", listOf("arm64-v8a")))
        assertFalse(info.canDownload("other/repo", listOf("arm64-v8a")))
        val beta = release(true, asset(), "v1.4.0").replace("v1.4.0", "v1.4.0-beta.1")
        assertNotNull(ReleaseInfo.latestOnPage("[null,$beta]", "owner/miuix", listOf("arm64-v8a"))?.asset)
    }

    @Test
    fun requiresVerifiableAssetForThisRelease() {
        val apk = asset()
        fun parse(item: String) = ReleaseInfo.parse(release(assets = item), "owner/miuix", listOf("arm64-v8a"))
        assertNull(parse(apk.replace("sha256:", "")).asset)
        assertNull(parse(apk.replace("123", "0")).asset)
        assertNull(parse(apk.replace("v1.4.0", "v1.4.1")).asset)
        assertNull(parse(apk.replace("42", "null")).asset)
        val info = parse(apk.replace("/$official", "/$official?temporary=1#asset"))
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
