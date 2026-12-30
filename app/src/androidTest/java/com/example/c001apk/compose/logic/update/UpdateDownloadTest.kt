package com.example.c001apk.compose.logic.update

import android.app.DownloadManager
import android.content.ContextWrapper
import android.content.Intent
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
    }
    private val manager = app.getSystemService(DownloadManager::class.java)
    private val downloads = UpdateDownload(context)
    private val release = ReleaseInfo(
        version = AppVersion(999, 1, 0),
        tag = "v999.1.0",
        page = "https://github.com/owner/repo/releases/tag/v999.1.0",
        notes = "",
        asset = null,
    )

    @After
    fun cleanUp() {
        runBlocking { downloads.cancel(downloads.state.value.downloadId) }
        directory.deleteRecursively()
    }

    @Test
    fun completionIsProtectedAndCancelReceiverIsPrivate() {
        val intent = Intent(DownloadManager.ACTION_DOWNLOAD_COMPLETE).setPackage(app.packageName)
        val receiver = app.packageManager.queryBroadcastReceivers(intent, 0).single().activityInfo
        assertEquals("android.permission.SEND_DOWNLOAD_COMPLETED_INTENTS", receiver.permission)
        val cancel = Intent(app, CancelUpdateReceiver::class.java)
        assertFalse(app.packageManager.getReceiverInfo(requireNotNull(cancel.component), 0).exported)
    }

    @Test
    fun onlyTheCurrentTaskCanBeCancelledAndIgnoreDoesNotStopIt() = runBlocking {
        ServerSocket(0, 4, InetAddress.getByName("127.0.0.1")).use { server ->
            val asset = UpdateAsset(1, 100, "0".repeat(64), "http://127.0.0.1:${server.localPort}/test.apk")
            val info = release.copy(asset = asset)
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
        val info = release.copy(asset = UpdateAsset(1, 3, "0".repeat(64), "https://github.com/test.apk"))
        val state = UpdateState(info, UpdateStatus.READY, requestInstall = true)
        File(directory, "app-update.json").writeText(Json.encodeToString(state))
        val apk = File(directory, "updates/update-1.apk")
        apk.parentFile!!.mkdirs()
        apk.writeText("bad")
        downloads.refresh()
        assertTrue(downloads.state.value.ready)
        assertEquals(null, downloads.prepareInstallation(info))
        assertEquals(UpdateFailure.VERIFICATION, downloads.state.value.failure)
        assertFalse(apk.exists())
    }

    @Test
    fun installedVersionClearsPersistedPackageOnRefresh() = runBlocking {
        val info = release.copy(
            version = requireNotNull(AppVersion.parse(BuildConfig.APP_VERSION)),
            asset = UpdateAsset(1, 3, "0".repeat(64), "https://github.com/test.apk"),
        )
        File(directory, "app-update.json").writeText(Json.encodeToString(UpdateState(info, UpdateStatus.READY)))
        val apk = File(directory, "updates/update-1.apk")
        apk.parentFile!!.mkdirs()
        apk.writeText("old")
        downloads.refresh()
        assertEquals(UpdateStatus.IDLE, downloads.state.value.status)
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
            val asset = UpdateAsset(1, 3, "0".repeat(64), "http://127.0.0.1:${server.localPort}/test.apk")
            downloads.start(release.copy(asset = asset), null)
            response.await()
            withTimeout(15_000) { while (downloads.state.value.busy) delay(100) }
            assertEquals(UpdateFailure.VERIFICATION, downloads.state.value.failure)
            assertFalse(File(directory, "updates/update-1.apk").exists())
            assertFalse(File(directory, "updates/update.part").exists())
            downloads.start(release.copy(asset = asset.copy(sizeBytes = Long.MAX_VALUE)), null)
            assertEquals(UpdateFailure.STORAGE, downloads.state.value.failure)
        }
    }
}
