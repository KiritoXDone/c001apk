package com.example.c001apk.compose.logic.update

import android.app.DownloadManager
import android.content.ContextWrapper
import android.content.Intent
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemApkDownloadsTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
    private val target = ApkDownloadTarget("test.apk.${UUID.randomUUID()}", "42", "Fixture", "1.0", "1")
    private val directory = File(app.cacheDir, target.packageName)
    private val context = object : ContextWrapper(app) {
        override fun getNoBackupFilesDir(): File = directory
    }
    private val manager = checkNotNull(app.getSystemService(DownloadManager::class.java))

    private fun ids(): List<Long> = buildList {
        checkNotNull(manager.query(DownloadManager.Query())).use { cursor ->
            val description = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_DESCRIPTION)
            val id = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)
            while (cursor.moveToNext()) {
                if (cursor.getString(description) == target.packageName) add(cursor.getLong(id))
            }
        }
    }

    @After
    fun cleanUp() {
        ids().forEach { manager.remove(it) }
        directory.deleteRecursively()
    }

    private fun queue(url: String) = ApkDownloadQueue(SystemApkDownloads(context), autoOpen = { false }) { url }

    @Test
    fun notificationClickReceiverRequiresTheSystemDownloadPermission() {
        val click = Intent(DownloadManager.ACTION_NOTIFICATION_CLICKED).setPackage(app.packageName)
        val receiver = app.packageManager.queryBroadcastReceivers(click, 0).single().activityInfo
        assertTrue(receiver.exported)
        assertEquals("android.permission.SEND_DOWNLOAD_COMPLETED_INTENTS", receiver.permission)
    }

    @Test
    fun concurrentRequestsRestorePauseRestartAndCancelOneSystemTask() = runBlocking {
        // 只监听环回地址，不发送响应，让系统任务保持在可取消状态。
        ServerSocket(0, 8, InetAddress.getByName("127.0.0.1")).use { server ->
            val url = "http://127.0.0.1:${server.localPort}/fixture.apk"
            val started = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            val count = AtomicInteger()
            val initialQueue = ApkDownloadQueue(SystemApkDownloads(context), autoOpen = { false }) {
                count.incrementAndGet()
                started.complete(Unit)
                release.await()
                url
            }
            val first = async(Dispatchers.IO) { initialQueue.request(target) }
            withTimeout(10_000) {
                started.await()
                val duplicates = List(8) { async(Dispatchers.IO) { initialQueue.request(target) } }
                assertTrue(duplicates.awaitAll().all { it == ApkDownloadResult.ALREADY_DOWNLOADING })
                release.complete(Unit)
                assertEquals(ApkDownloadResult.STARTED, first.await())
            }
            assertEquals(1, count.get())
            val restored = queue(url).tasks().single()
            assertTrue(restored.status.isActive)
            assertEquals(listOf(restored.id), ids())
            val id = checkNotNull(restored.id)
            assertTrue(queue(url).hasActiveDownload(longArrayOf(id + 1, id)))
            assertFalse(queue(url).hasActiveDownload(longArrayOf(id + 1)))
            assertEquals(ApkDownloadResult.ALREADY_DOWNLOADING, queue(url).request(target))
            queue(url).remove(restored, pause = true)
            assertTrue(ids().isEmpty())
            val paused = queue(url).tasks().single()
            assertEquals(ApkDownloadStatus.PAUSED, paused.status)
            assertFalse(queue(url).hasActiveDownload(longArrayOf(id)))
            assertEquals(ApkDownloadResult.STARTED, queue(url).request(target, restart = paused))
            val resumed = queue(url).tasks().single()
            assertNotEquals(restored.id, resumed.id)
            assertEquals(listOf(resumed.id), ids())
            queue(url).remove(resumed)
            assertTrue(ids().isEmpty())
            assertTrue(queue(url).tasks().isEmpty())
        }
    }

    @Test
    fun completedSystemTaskRestoresReadableFileAndExplicitDeletionRemovesIt() = runBlocking {
        // 仅下载测试字节，不自动打开或尝试安装。
        val contents = ByteArray(16_384) { it.toByte() }
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            val url = "http://127.0.0.1:${server.localPort}/fixture.apk"
            server.soTimeout = 20_000
            val response = async(Dispatchers.IO) {
                server.accept().use { client ->
                    client.soTimeout = 10_000
                    val input = client.getInputStream().bufferedReader()
                    while (!input.readLine().isNullOrEmpty()) Unit
                    val header = "HTTP/1.1 200 OK\r\nContent-Type: application/vnd.android.package-archive\r\n" +
                        "Content-Length: ${contents.size}\r\nConnection: close\r\n\r\n"
                    client.getOutputStream().apply {
                        write(header.toByteArray())
                        write(contents)
                        flush()
                    }
                }
            }
            assertEquals(ApkDownloadResult.STARTED, queue(url).request(target))
            response.await()
            val completed = withTimeout(20_000) {
                var task = queue(url).tasks().single()
                while (task.status.isActive) {
                    delay(100)
                    task = queue(url).tasks().single()
                }
                task
            }
            assertEquals(ApkDownloadStatus.COMPLETED, completed.status)
            assertEquals(contents.size.toLong(), completed.downloadedBytes)
            assertEquals(contents.size.toLong(), completed.totalBytes)
            val id = checkNotNull(completed.id)
            assertFalse(queue(url).hasActiveDownload(longArrayOf(id)))
            assertNotNull(manager.getUriForDownloadedFile(id))
            ParcelFileDescriptor.AutoCloseInputStream(checkNotNull(manager.openDownloadedFile(id))).use {
                assertArrayEquals(contents, it.readBytes())
            }
            assertEquals(ApkDownloadResult.ALREADY_DOWNLOADED, queue(url).request(target))
            assertEquals(listOf(id), ids())
            queue(url).remove(completed)
            assertTrue(queue(url).tasks().isEmpty())
            assertTrue(ids().isEmpty())
        }
    }
}
