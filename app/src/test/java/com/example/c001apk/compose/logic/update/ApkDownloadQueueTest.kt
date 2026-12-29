package com.example.c001apk.compose.logic.update

import com.example.c001apk.compose.BuildConfig
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkDownloadQueueTest {
    private val app = ApkDownloadTarget("test.app", "42", "Test app", "1.2", "12")
    private val storage = FakeStorage()
    private var lookups = 0

    private fun queue() = ApkDownloadQueue(storage, autoOpen = { true }) {
        "https://example.org/test.apk?request=${++lookups}"
    }

    @Test
    fun selfUpdatesKeepOnlyThePublicAssetPathAndDeduplicateByReleaseVersion() = runBlocking {
        val path = "/${BuildConfig.UPDATE_REPOSITORY}/releases/download/v1.4.0-beta.2/c001apk-arm64.apk"
        val release = ReleaseInfo(
            version = AppVersion(1, 4, 0, 2),
            tag = "v1.4.0-beta.2",
            publishedAt = "",
            notes = "",
            page = "https://github.com/${BuildConfig.UPDATE_REPOSITORY}/releases/tag/v1.4.0-beta.2",
            download = "https://github.com$path?temporary=1#asset",
        )
        val target = checkNotNull(release.downloadTarget())
        assertEquals(path, target.releasePath)
        assertEquals(BuildConfig.APPLICATION_ID, target.packageName)
        assertEquals("1.4.0-beta.2", target.versionName)
        assertEquals(ApkDownloadResult.STARTED, queue().request(target))
        assertFalse("temporary" in storage.saved)
        assertEquals(ApkDownloadResult.ALREADY_DOWNLOADING, queue().request(target.copy(versionCode = "234")))
        assertEquals(1, lookups)
        assertNull(release.copy(download = null).downloadTarget())
        assertNull(release.copy(download = "https://example.org$path").downloadTarget())
        assertNull(release.copy(download = "https://github.com/other/project/releases/download/v1/app.apk").downloadTarget())
    }

    @Test
    fun simultaneousRequestsShareOneLookupAcrossScreensWhileOtherVersionsCanStart() = runBlocking {
        val resolving = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        val queue = ApkDownloadQueue(storage, autoOpen = { false }) { target ->
            if (target == app) {
                resolving.complete(Unit)
                finish.await()
            }
            "https://example.org/test.apk"
        }
        val first = async { queue.request(app) }
        resolving.await()
        assertEquals(ApkDownloadResult.ALREADY_DOWNLOADING, queue.request(app.copy(title = "New title", appId = "33")))
        assertEquals(ApkDownloadResult.ALREADY_DOWNLOADING, queue.request(app.copy(versionCode = "")))
        assertEquals(ApkDownloadResult.STARTED, queue.request(app.copy(versionCode = "13")))
        assertEquals(ApkDownloadResult.STARTED, queue.request(app.copy(packageName = "other.app")))
        finish.complete(Unit)
        assertEquals(ApkDownloadResult.STARTED, first.await())
        assertEquals(3, storage.queued.size)
        assertFalse(storage.autoOpen)
    }

    @Test
    fun missingCompletedFileDoesNotBlockRedownloadOrDeleteAnotherTask() = runBlocking {
        queue().request(app)
        storage.update(ApkDownloadStatus.COMPLETED)
        storage.missingFiles += 1L
        assertEquals(ApkDownloadResult.STARTED, queue().request(app))
        assertEquals(2L, queue().tasks().single().id)
        assertTrue(1L in storage.rows)
    }

    @Test
    fun recreatedQueueUsesSystemStatusAndIgnoresChangedLabelsAndExpiringLinks() = runBlocking {
        assertEquals(ApkDownloadResult.STARTED, queue().request(app))
        for (state in listOf(ApkDownloadStatus.PENDING, ApkDownloadStatus.RUNNING, ApkDownloadStatus.WAITING)) {
            storage.update(state)
            assertEquals(ApkDownloadResult.ALREADY_DOWNLOADING, queue().request(app.copy(title = "Renamed")))
        }
        storage.update(ApkDownloadStatus.COMPLETED)
        assertEquals(ApkDownloadResult.ALREADY_DOWNLOADED, queue().request(app))
        queue().install(queue().tasks().single())
        assertEquals(listOf(1L), storage.installed)
        assertEquals(1, lookups)
        assertTrue(storage.autoOpen)
        assertFalse(storage.saved.contains("example.org"))
        assertFalse(storage.saved.contains("request="))
    }

    @Test
    fun notificationOnlyMatchesActiveRegisteredDownloadsEvenWhenGrouped() = runBlocking {
        assertEquals(ApkDownloadResult.STARTED, queue().request(app))
        val pending = storage.saved
        val ids = longArrayOf(8L, 1L)
        assertFalse(queue().hasActiveDownload(longArrayOf()))
        assertFalse(queue().hasActiveDownload(longArrayOf(8L)))
        val webDownload = ApkDownloadRecord(app, "browser.apk")
        storage.rows[8L] = ApkDownloadTask(webDownload, 8L, ApkDownloadStatus.RUNNING)
        assertFalse(queue().hasActiveDownload(longArrayOf(8L)))
        storage.rows.remove(8L)
        for (state in listOf(ApkDownloadStatus.PENDING, ApkDownloadStatus.RUNNING, ApkDownloadStatus.WAITING)) {
            storage.update(state)
            assertTrue(queue().hasActiveDownload(ids))
        }
        for (state in listOf(ApkDownloadStatus.COMPLETED, ApkDownloadStatus.FAILED)) {
            storage.update(state)
            assertFalse(queue().hasActiveDownload(ids))
        }
        storage.rows.clear()
        assertFalse(queue().hasActiveDownload(ids))
        assertEquals(pending, storage.saved)
    }

    @Test
    fun canceledSystemTaskIsPrunedButQueryFailuresNeverEraseHistory() = runBlocking {
        queue().request(app)
        val pending = storage.saved
        storage.queryError = IOException()
        assertThrows(IOException::class.java) { runBlocking { queue().tasks() } }
        assertEquals(pending, storage.saved)
        storage.queryError = null
        storage.rows.clear()
        assertTrue(queue().tasks().isEmpty())
        assertTrue(storage.read().isEmpty())
        assertEquals(ApkDownloadResult.STARTED, queue().request(app))
        assertEquals(2, storage.queued.size)
    }

    @Test
    fun pauseSurvivesRecreationAndResumeGetsANewLinkAndDestination() = runBlocking {
        queue().request(app)
        storage.update(ApkDownloadStatus.RUNNING)
        val running = queue().tasks().single()
        queue().remove(running, pause = true)
        assertTrue(storage.rows.isEmpty())
        val paused = queue().tasks().single()
        assertEquals(ApkDownloadStatus.PAUSED, paused.status)
        assertNull(paused.id)
        assertEquals(ApkDownloadResult.PAUSED, queue().request(app))
        assertEquals(1, lookups)
        assertEquals(ApkDownloadResult.STARTED, queue().request(app, restart = paused))
        val restarted = queue().tasks().single()
        assertNotEquals(running.record.fileName, restarted.record.fileName)
        assertNotEquals(storage.queued[0], storage.queued[1])
        queue().remove(running)
        queue().remove(paused)
        assertEquals(restarted, queue().tasks().single())
        queue().remove(restarted)
        assertTrue(queue().tasks().isEmpty())
    }

    @Test
    fun staleCancelAndPauseCannotDeleteACompletedDownload() = runBlocking {
        queue().request(app)
        val old = queue().tasks().single()
        storage.update(ApkDownloadStatus.COMPLETED)
        queue().remove(old, pause = true)
        queue().remove(old)
        val complete = queue().tasks().single()
        assertEquals(ApkDownloadStatus.COMPLETED, complete.status)
        queue().remove(complete)
        assertTrue(queue().tasks().isEmpty())
        assertTrue(storage.rows.isEmpty())
    }

    @Test
    fun resumeFailureRestoresPausedRecordAndCancellationDuringRetryWins() = runBlocking {
        queue().request(app)
        queue().remove(queue().tasks().single(), pause = true)
        val paused = queue().tasks().single()
        storage.enqueueError = IOException()
        assertThrows(IOException::class.java) { runBlocking { queue().request(app, restart = paused) } }
        assertEquals(paused, queue().tasks().single())
        storage.enqueueError = null
        val resolving = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        val queue = ApkDownloadQueue(storage, autoOpen = { false }) {
            resolving.complete(Unit)
            finish.await()
            "https://example.org/test.apk"
        }
        val attempt = async { queue.request(app, restart = paused) }
        resolving.await()
        queue.remove(paused)
        finish.complete(Unit)
        assertEquals(ApkDownloadResult.FAILED, attempt.await())
        assertTrue(queue.tasks().isEmpty())
        assertEquals(1, storage.queued.size)
    }

    @Test
    fun missingAndCanceledLinksReleaseReservationsAndFailedTasksCanRetry() = runBlocking {
        val started = CompletableDeferred<Unit>()
        var attempt = 0
        val queue = ApkDownloadQueue(storage, autoOpen = { false }) {
            when (++attempt) {
                1 -> null
                2 -> {
                    started.complete(Unit)
                    kotlinx.coroutines.awaitCancellation()
                }
                else -> "https://example.org/retry.apk"
            }
        }
        assertEquals(ApkDownloadResult.FAILED, queue.request(app))
        val canceled = async { queue.request(app) }
        started.await()
        canceled.cancelAndJoin()
        assertEquals(ApkDownloadResult.STARTED, queue.request(app))
        storage.update(ApkDownloadStatus.FAILED)
        val failed = queue.tasks().single()
        assertEquals(ApkDownloadResult.STARTED, queue.request(app, restart = failed))
        assertEquals(2L, queue.tasks().single().id)
        assertEquals(1, storage.rows.size)
    }

    @Test
    fun unknownSizesStayIndeterminateAndProgressIsBounded() {
        val record = ApkDownloadRecord(app, app.newFileName())
        val task = ApkDownloadTask(record, 1L, ApkDownloadStatus.RUNNING, 512)
        assertNull(task.progress)
        assertNull(task.copy(totalBytes = 0).progress)
        assertEquals(0.5f, task.copy(totalBytes = 1024).progress)
        assertEquals(1f, task.copy(totalBytes = 500).progress)
        assertEquals(0f, task.copy(totalBytes = 500, downloadedBytes = -1L).progress)
    }

    @Test
    fun fileNamesAreUniqueSafeAndFitTheFilesystem() {
        val target = app.copy(title = "../a\\b: *?\n" + "長".repeat(128))
        val name = target.newFileName()
        assertTrue(name.endsWith(".apk"))
        assertFalse(name.startsWith('.'))
        assertFalse(name.any { it in "/\\:*?\n" })
        assertTrue(name.toByteArray().size <= 255)
        assertNotEquals(name, target.newFileName())
    }

    private class FakeStorage : ApkDownloadStorage {
        val rows = mutableMapOf<Long, ApkDownloadTask>()
        val queued = mutableListOf<String>()
        val installed = mutableListOf<Long>()
        val missingFiles = mutableSetOf<Long>()
        var saved = "[]"
        var autoOpen = false
        var queryError: IOException? = null
        var enqueueError: IOException? = null

        override fun read() = Json.decodeFromString<List<ApkDownloadRecord>>(saved)

        override fun save(records: List<ApkDownloadRecord>) {
            saved = Json.encodeToString(records)
        }

        override fun query(records: List<ApkDownloadRecord>, ids: LongArray?): List<ApkDownloadTask> {
            queryError?.let { throw it }
            return rows.values.filter { task ->
                (ids == null || task.id != null && task.id in ids) &&
                    records.any { it.fileName == task.record.fileName }
            }
        }

        override fun enqueue(record: ApkDownloadRecord, url: String, autoOpen: Boolean) {
            check(record in read())
            enqueueError?.let { throw it }
            this.autoOpen = autoOpen
            queued.add(url)
            val id = queued.size.toLong()
            rows[id] = ApkDownloadTask(record, id, ApkDownloadStatus.PENDING)
        }

        override fun remove(id: Long) {
            checkNotNull(rows.remove(id))
        }

        override fun install(id: Long) {
            installed.add(id)
        }

        override fun isReadable(id: Long) = id !in missingFiles

        fun update(status: ApkDownloadStatus) {
            val (id, task) = rows.entries.single()
            rows[id] = task.copy(status = status)
        }
    }
}
