package com.example.c001apk.compose.logic.update

import android.app.DownloadManager
import android.content.Context
import android.util.AtomicFile
import androidx.core.util.readText
import androidx.core.util.writeText
import java.io.File
import java.io.FileNotFoundException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal class SystemApkDownloads(private val context: Context) : ApkDownloadStorage {
    private val manager get() = checkNotNull(context.getSystemService(DownloadManager::class.java))
    private val registry by lazy { AtomicFile(File(context.noBackupFilesDir, "apk-downloads.json")) }
    private var records: List<ApkDownloadRecord>? = null

    override fun read(): List<ApkDownloadRecord> {
        records?.let { return it }
        val saved = try {
            Json.decodeFromString<List<ApkDownloadRecord>>(registry.readText())
        } catch (_: FileNotFoundException) {
            emptyList()
        }
        records = saved
        return saved
    }

    override fun save(records: List<ApkDownloadRecord>) {
        registry.writeText(Json.encodeToString(records))
        this.records = records
    }

    override fun query(records: List<ApkDownloadRecord>, ids: LongArray?): List<ApkDownloadTask> {
        val byName = records.associateBy { it.fileName }
        val tasks = mutableListOf<ApkDownloadTask>()
        val query = DownloadManager.Query()
        if (ids != null) query.setFilterById(*ids)
        checkNotNull(manager.query(query)).use { cursor ->
            val title = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE)
            val description = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_DESCRIPTION)
            val id = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)
            val status = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
            val downloaded = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            val total = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            while (cursor.moveToNext()) {
                // 同一应用的网页下载也在系统队列中，只匹配登记过的文件名和包名。
                val record = byName[cursor.getString(title)] ?: continue
                if (record.target.packageName != cursor.getString(description)) continue
                val state = when (cursor.getInt(status)) {
                    DownloadManager.STATUS_PENDING -> ApkDownloadStatus.PENDING
                    DownloadManager.STATUS_RUNNING -> ApkDownloadStatus.RUNNING
                    DownloadManager.STATUS_PAUSED -> ApkDownloadStatus.WAITING
                    DownloadManager.STATUS_SUCCESSFUL -> ApkDownloadStatus.COMPLETED
                    DownloadManager.STATUS_FAILED -> ApkDownloadStatus.FAILED
                    else -> error("Unknown download status")
                }
                tasks += ApkDownloadTask(
                    record = record,
                    id = cursor.getLong(id),
                    status = state,
                    downloadedBytes = cursor.getLong(downloaded).coerceAtLeast(0),
                    totalBytes = cursor.getLong(total),
                )
            }
        }
        return tasks
    }

    override fun enqueue(record: ApkDownloadRecord, url: String, autoOpen: Boolean) {
        ApkDownloadInstaller.enqueue(context, url, record, autoOpen)
    }

    override fun isReadable(id: Long): Boolean = try {
        manager.openDownloadedFile(id)?.use { true } == true
    } catch (_: FileNotFoundException) {
        false
    }

    override fun remove(id: Long) {
        check(manager.remove(id) > 0)
        ApkDownloadInstaller.forget(id)
    }

    override fun install(id: Long) {
        ApkDownloadInstaller.install(context, id)
    }
}
