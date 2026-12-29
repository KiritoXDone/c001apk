package com.example.c001apk.compose.logic.update

import androidx.annotation.StringRes
import com.example.c001apk.compose.R
import java.util.UUID
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable

enum class ApkDownloadResult(@get:StringRes val message: Int) {
    STARTED(R.string.apk_download_started),
    ALREADY_DOWNLOADING(R.string.apk_download_in_progress),
    ALREADY_DOWNLOADED(R.string.apk_download_exists),
    PAUSED(R.string.apk_download_paused_hint),
    FAILED(R.string.download_failed),
}

@Serializable
internal data class ApkDownloadTarget(
    val packageName: String,
    val appId: String,
    val title: String,
    val versionName: String,
    val versionCode: String,
    val releasePath: String? = null,
) {
    val key: String get() = "$packageName:${versionCode.ifBlank { versionName }}"
    val displayName: String get() = title.ifBlank { packageName }

    fun matches(other: ApkDownloadTarget): Boolean {
        if (packageName != other.packageName) return false
        if (versionCode.isNotBlank() && other.versionCode.isNotBlank()) return versionCode == other.versionCode
        return versionName.isNotBlank() && versionName == other.versionName
    }

    fun newFileName(): String {
        // 每次入队使用新文件，防止覆盖同名安装包，或被上次异步取消误删。
        val name = listOf(displayName, versionName, versionCode).filter(String::isNotBlank)
            .joinToString("-").replace(Regex("""[\\/:*?"<>|\p{Cntrl}]"""), "_")
            .trim().trimStart('.').take(72).trimEnd(Char::isHighSurrogate).ifEmpty { "app" }
        return "$name-${UUID.randomUUID().toString().take(8)}.apk"
    }
}

@Serializable
internal data class ApkDownloadRecord(
    val target: ApkDownloadTarget,
    val fileName: String,
    val paused: Boolean = false,
)

internal enum class ApkDownloadStatus(val isActive: Boolean) {
    PENDING(true), RUNNING(true), WAITING(true), PAUSED(false), COMPLETED(false), FAILED(false),
}

internal data class ApkDownloadTask(
    val record: ApkDownloadRecord,
    val id: Long?,
    val status: ApkDownloadStatus,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
) {
    val progress: Float?
        get() = if (totalBytes > 0) (downloadedBytes.toDouble() / totalBytes).coerceIn(0.0, 1.0).toFloat()
        else null
}

internal interface ApkDownloadStorage {
    fun read(): List<ApkDownloadRecord>
    fun save(records: List<ApkDownloadRecord>)
    fun query(records: List<ApkDownloadRecord>, ids: LongArray? = null): List<ApkDownloadTask>
    fun isReadable(id: Long): Boolean
    fun enqueue(record: ApkDownloadRecord, url: String, autoOpen: Boolean)
    fun remove(id: Long)
    fun install(id: Long)
}

internal class ApkDownloadQueue(
    private val storage: ApkDownloadStorage,
    private val autoOpen: suspend () -> Boolean,
    private val resolveLink: suspend (ApkDownloadTarget) -> String?,
) {
    private val mutex = Mutex()
    private val resolving = mutableSetOf<ApkDownloadTarget>()

    suspend fun tasks(verifiedFiles: Set<Long> = emptySet()): List<ApkDownloadTask> =
        mutex.withLock { currentTasks(verifiedFiles) }

    suspend fun hasActiveDownload(ids: LongArray): Boolean = mutex.withLock {
        if (ids.isEmpty()) return@withLock false
        val records = storage.read()
        records.isNotEmpty() && storage.query(records, ids).any { it.status.isActive }
    }

    private fun currentTasks(verifiedFiles: Set<Long> = emptySet()): List<ApkDownloadTask> {
        val records = storage.read()
        if (records.isEmpty()) return emptyList()
        val system = storage.query(records).associateBy { it.record.fileName }
        val tasks = records.mapNotNull { record ->
            val task = system[record.fileName]
            when {
                // 文件管理器删除了安装包时，系统下载记录可能仍显示成功。
                task?.status == ApkDownloadStatus.COMPLETED &&
                    task.id !in verifiedFiles && !storage.isReadable(checkNotNull(task.id)) -> null
                task != null -> task.copy(record = record.copy(paused = false))
                record.paused -> ApkDownloadTask(record, null, ApkDownloadStatus.PAUSED)
                else -> null
            }
        }
        // 系统取消或删除后不保留失效记录。查询失败不能当作空列表。
        val retained = tasks.map { it.record }
        if (retained != records) storage.save(retained)
        return tasks
    }

    suspend fun request(
        target: ApkDownloadTarget,
        restart: ApkDownloadTask? = null,
    ): ApkDownloadResult {
        if (target.packageName.isBlank() || (target.versionCode.isBlank() && target.versionName.isBlank())) {
            return ApkDownloadResult.FAILED
        }
        synchronized(resolving) {
            if (resolving.any(target::matches)) return ApkDownloadResult.ALREADY_DOWNLOADING
            resolving.add(target)
        }
        try {
            val previous = tasks().find { target.matches(it.record.target) }
            when (previous?.status) {
                ApkDownloadStatus.PENDING, ApkDownloadStatus.RUNNING, ApkDownloadStatus.WAITING ->
                    return ApkDownloadResult.ALREADY_DOWNLOADING
                ApkDownloadStatus.COMPLETED -> return ApkDownloadResult.ALREADY_DOWNLOADED
                ApkDownloadStatus.PAUSED -> if (restart == null) return ApkDownloadResult.PAUSED
                ApkDownloadStatus.FAILED, null -> Unit
            }
            if (restart != null && previous?.record != restart.record) return ApkDownloadResult.FAILED

            // 网络取链接期间允许其他应用入队，也允许取消正在重试的任务。
            val url = resolveLink(target)?.takeIf { it.isNotBlank() } ?: return ApkDownloadResult.FAILED
            val open = autoOpen()
            return mutex.withLock {
                val records = storage.read()
                if (previous != null && previous.record !in records) return@withLock ApkDownloadResult.FAILED
                val record = ApkDownloadRecord(target, target.newFileName())
                // 先保存唯一文件名，即使系统入队后进程立即退出，仍能匹配原任务。
                storage.save(listOf(record) + records.filterNot { it == previous?.record })
                try {
                    storage.enqueue(record, url, open)
                } catch (failure: Exception) {
                    storage.save(records)
                    throw failure
                }
                previous?.id?.let(storage::remove)
                ApkDownloadResult.STARTED
            }
        } finally {
            synchronized(resolving) { resolving.remove(target) }
        }
    }

    suspend fun remove(task: ApkDownloadTask, pause: Boolean = false) = mutex.withLock {
        val current = currentTasks().find { it.record == task.record && it.id == task.id } ?: return@withLock
        // 过期的取消或暂停操作不能删除刚完成的安装包。
        if (current.status != task.status && !(current.status.isActive && task.status.isActive)) return@withLock
        val records = storage.read()
        if (pause) {
            if (!current.status.isActive) return@withLock
            // DownloadManager 无公开暂停接口，记录保留，继续时重新获取链接并入队。
            storage.save(records.map { if (it == current.record) it.copy(paused = true) else it })
        }
        current.id?.let(storage::remove)
        if (!pause) storage.save(records - current.record)
    }

    suspend fun install(task: ApkDownloadTask) = mutex.withLock {
        val current = currentTasks().first { it.record == task.record && it.id == task.id }
        check(current.status == ApkDownloadStatus.COMPLETED)
        storage.install(checkNotNull(current.id))
    }
}
