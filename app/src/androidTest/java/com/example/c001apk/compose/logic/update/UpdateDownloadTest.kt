package com.example.c001apk.compose.logic.update

import android.app.DownloadManager
import android.content.ContextWrapper
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.content.pm.PackageInfoCompat
import androidx.test.platform.app.InstrumentationRegistry
import com.example.c001apk.compose.BuildConfig
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateDownloadTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
    private val directory = File(app.cacheDir, "update-test-${UUID.randomUUID()}").apply { mkdirs() }
    private val context = object : ContextWrapper(app) {
        override fun getNoBackupFilesDir(): File = directory
        override fun getFilesDir(): File = directory
        override fun getExternalFilesDir(type: String?): File =
            File(app.getExternalFilesDir(null), directory.name).apply { mkdirs() }
    }
    private val manager = app.getSystemService(DownloadManager::class.java)
    private lateinit var serverUrl: String
    private val downloads = UpdateDownload(context) { DownloadManager.Request(Uri.parse(serverUrl)) }
    private val repository = "https://github.com/${BuildConfig.UPDATE_REPOSITORY}/releases"
    private val release = release(AppVersion(999, 1, 0))
    private val registry = File(directory, "app-update.json")
    private val apk = File(directory, "updates/update-1-${"0".repeat(64)}.apk")

    private fun release(version: AppVersion): ReleaseInfo {
        val url = "$repository/download/v$version/c001apk-v$version-android-arm64.apk"
        return ReleaseInfo(version, "v$version", "", "$repository/tag/v$version", UpdateAsset(1, 3, "0".repeat(64), url))
    }

    private fun seed(state: UpdateState) {
        registry.writeText(Json.encodeToString(state))
        apk.parentFile!!.mkdirs()
        apk.writeText("bad")
    }

    @After
    fun cleanUp() {
        runBlocking { downloads.cancel(downloads.state.value.downloadId) }
        context.getExternalFilesDir("updates").deleteRecursively()
        directory.deleteRecursively()
    }

    @Test
    fun completionIsProtectedAndCancelReceiverIsPrivate() {
        val intent = Intent(DownloadManager.ACTION_DOWNLOAD_COMPLETE).setPackage(app.packageName)
        val receiver = app.packageManager.queryBroadcastReceivers(intent, 0).single().activityInfo
        assertEquals("android.permission.SEND_DOWNLOAD_COMPLETED_INTENTS", receiver.permission)
        val cancel = Intent(app, CancelUpdateReceiver::class.java)
        assertFalse(app.packageManager.getReceiverInfo(requireNotNull(cancel.component), 0).exported)
        val authority = "${app.packageName}.updatefileprovider"
        val provider = requireNotNull(app.packageManager.resolveContentProvider(authority, 0))
        assertFalse(provider.exported)
        assertTrue(provider.grantUriPermissions)
        val file = File(app.filesDir, "updates/example.apk")
        assertEquals(authority, FileProvider.getUriForFile(app, authority, file).authority)
        assertTrue(runCatching { FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file) }.isFailure)
    }

    @Test
    fun notificationPromptIsIndependentOfRestoredUpdatePreferences() {
        val settings = "${directory.name}-settings"
        val permission = "${directory.name}-permission"
        val isolated = object : ContextWrapper(context) {
            override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences =
                app.getSharedPreferences(if (name == "app_update_notification_permission") permission else settings, mode)
        }
        try {
            app.getSharedPreferences(settings, 0).edit().putBoolean("askedForNotifications", true).apply()
            val updates = AppUpdates(isolated, downloads)
            assertFalse(updates.preferences.value.automatic)
            assertTrue(updates.shouldAskForNotifications())
            updates.setAutomatic(true)
            updates.setIncludeBeta(true)
            val restored = AppUpdates(isolated, downloads)
            assertTrue(restored.preferences.value.automatic)
            assertTrue(restored.preferences.value.includeBeta)
            assertFalse(restored.shouldAskForNotifications())
        } finally {
            // 等待 apply 的异步写入完成，避免删除后重新生成测试文件。
            for (name in listOf(settings, permission)) {
                app.getSharedPreferences(name, 0).edit(commit = true) { clear() }
                app.deleteSharedPreferences(name)
            }
        }
    }

    @Test
    fun rejectsInvalidAssetBeforeEnqueuing() = runBlocking {
        val asset = requireNotNull(release.asset)
        downloads.start(release.copy(asset = asset.copy(url = "https://github.com/other.apk")), null)
        assertEquals(UpdateFailure.INCOMPATIBLE, downloads.state.value.failure)
        downloads.refresh(clearFailure = true)
        assertEquals(UpdateStatus.IDLE, downloads.state.value.status)
    }

    @Test
    fun onlyTheCurrentTaskCanBeCancelledAndIgnoreDoesNotStopIt() = runBlocking {
        ServerSocket(0, 4, InetAddress.getByName("127.0.0.1")).use { server ->
            serverUrl = "http://127.0.0.1:${server.localPort}/test.apk"
            val info = release.copy(asset = requireNotNull(release.asset).copy(sizeBytes = 100))
            val ids = List(4) {
                async(Dispatchers.IO) {
                    downloads.start(info, null)
                    downloads.state.value.downloadId
                }
            }.awaitAll().distinct()
            val first = ids.single()
            assertTrue(first > 0)
            downloads.setInstallRequest(info, false)
            assertFalse(downloads.state.value.requestInstall)
            assertTrue(downloads.state.value.busy)
            downloads.cancel(first)
            assertEquals(UpdateStatus.IDLE, downloads.state.value.status)
            downloads.start(info, null)
            val second = downloads.state.value.downloadId
            assertNotEquals(first, second)
            downloads.cancel(first)
            assertEquals(second, downloads.state.value.downloadId)
            manager.remove(second)
            downloads.refresh()
            assertEquals(UpdateFailure.DOWNLOAD, downloads.state.value.failure)
            downloads.refresh(clearFailure = true)
            assertEquals(UpdateStatus.IDLE, downloads.state.value.status)
        }
    }

    @Test
    fun restoredPackageIsReverifiedBeforeInstallation() = runBlocking {
        val state = UpdateState(release, UpdateStatus.READY, requestInstall = true, installationVersionCode = Long.MAX_VALUE)
        seed(state)
        registry.writeText(registry.readText().replaceFirst("{", "{\"futureFlag\":true,"))
        downloads.refresh()
        assertTrue(downloads.state.value.ready)
        val verifying = async(Dispatchers.Unconfined) { downloads.state.first { it.status == UpdateStatus.VERIFYING } }
        assertEquals(null, downloads.prepareInstallation(release))
        assertEquals(Long.MAX_VALUE, withTimeout(2_000) { verifying.await() }.installationVersionCode)
        assertEquals(UpdateFailure.VERIFICATION, downloads.state.value.failure)
        assertFalse(apk.exists())
    }

    @Test
    fun installedVersionClearsPersistedPackageOnRefresh() = runBlocking {
        val info = release(requireNotNull(AppVersion.parse(BuildConfig.APP_VERSION)))
        val installed = PackageInfoCompat.getLongVersionCode(app.packageManager.getPackageInfo(app.packageName, 0))
        seed(UpdateState(info, UpdateStatus.READY, installationVersionCode = installed))
        downloads.refresh()
        assertEquals(UpdateStatus.IDLE, downloads.state.value.status)
        assertFalse(apk.exists())
    }

    @Test
    fun sameNameWithHigherCodeIsRetainedAndNewerInstalledCodeWins() = runBlocking {
        val installed = PackageInfoCompat.getLongVersionCode(app.packageManager.getPackageInfo(app.packageName, 0))
        val info = release(requireNotNull(AppVersion.parse(BuildConfig.APP_VERSION)))
        seed(UpdateState(info, UpdateStatus.READY, installationVersionCode = installed + 1))
        downloads.refresh()
        assertTrue(downloads.state.value.ready)
        seed(UpdateState(release, UpdateStatus.READY, installationVersionCode = installed - 1))
        val restored = UpdateDownload(context)
        restored.refresh()
        assertEquals(UpdateStatus.IDLE, restored.state.value.status)
        assertFalse(apk.exists())
    }

    @Test
    fun corruptRegistryRemovesOnlyOwnedOrphans() = runBlocking {
        registry.writeText("{broken")
        val dir = apk.parentFile!!.apply { mkdirs() }
        val orphan = File(context.getExternalFilesDir("updates"), "update-${UUID.randomUUID()}.download")
        val other = File(dir, "other.apk")
        val files = listOf(apk, File(dir, "update.part"), File(dir, "update-42.apk"), orphan)
        (files + other).forEach { it.writeText("orphan") }
        downloads.refresh()
        assertEquals(UpdateStatus.IDLE, downloads.state.value.status)
        assertEquals("{}", registry.readText())
        assertTrue(files.none { it.exists() })
        assertTrue(other.isFile)
    }

    @Test
    fun legacyPackageIsReverifiedDuringMigration() = runBlocking {
        seed(UpdateState(release, UpdateStatus.READY))
        assertTrue(apk.renameTo(File(apk.parentFile, "update-1.apk")))
        downloads.refresh()
        assertEquals(UpdateFailure.VERIFICATION, downloads.state.value.failure)
        assertFalse(apk.exists())
    }

    @Test
    fun corruptDownloadIsNeverPublishedAndCanBeRetried() = runBlocking {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            server.soTimeout = 15_000
            val response = async(Dispatchers.IO) {
                server.accept().use { client ->
                    client.soTimeout = 10_000
                    val input = client.getInputStream().bufferedReader()
                    while (!input.readLine().isNullOrEmpty()) Unit
                    client.getOutputStream().write(
                        "HTTP/1.1 200 OK\r\nContent-Length: 3\r\nConnection: close\r\n\r\nbad".toByteArray(),
                    )
                }
            }
            serverUrl = "http://127.0.0.1:${server.localPort}/test.apk"
            val asset = requireNotNull(release.asset)
            downloads.start(release, null)
            response.await()
            withTimeout(15_000) { while (downloads.state.value.busy) delay(100) }
            assertEquals(UpdateFailure.VERIFICATION, downloads.state.value.failure)
            assertFalse(apk.exists())
            assertFalse(File(directory, "updates/update.part").exists())
            downloads.start(release.copy(asset = asset.copy(sizeBytes = Long.MAX_VALUE)), null)
            assertEquals(UpdateFailure.STORAGE, downloads.state.value.failure)
        }
    }
}
