package com.example.c001apk.compose.logic.update

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import android.util.Log
import androidx.core.util.readText
import androidx.core.util.writeText
import com.example.c001apk.compose.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal enum class UpdateStatus { IDLE, DOWNLOADING, VERIFYING, READY, FAILED }

@Serializable
internal data class UpdateState(
    val release: ReleaseInfo? = null,
    val status: UpdateStatus = UpdateStatus.IDLE,
    val downloadId: Long = -1,
    val stagingName: String = "",
    val percent: Int = 0,
    val requestInstall: Boolean = false,
    val failure: UpdateFailure? = null,
) {
    val busy get() = status == UpdateStatus.DOWNLOADING || status == UpdateStatus.VERIFYING
    val ready get() = status == UpdateStatus.READY

    fun matches(candidate: ReleaseInfo) = release?.version == candidate.version &&
        release.asset?.id == candidate.asset?.id && release.asset?.sha256 == candidate.asset?.sha256
}

@Singleton
class UpdateDownload @Inject constructor(@ApplicationContext private val context: Context) {
    private val manager get() = context.getSystemService(DownloadManager::class.java)
    private val registry by lazy { AtomicFile(File(context.noBackupFilesDir, "app-update.json")) }
    private val directory by lazy { File(context.filesDir, "updates") }
    private val mutex = Mutex()
    private var loaded = false
    private val mutableState = MutableStateFlow(UpdateState())
    internal val state = mutableState.asStateFlow()
    private val current get() = state.value

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            state.map { if (it.status == UpdateStatus.DOWNLOADING) it.stagingName else null }
                .distinctUntilChanged()
                .collectLatest { name ->
                    if (name == null) return@collectLatest
                    while (true) {
                        delay(750)
                        refresh()
                    }
                }
        }
    }

    internal suspend fun refresh(clearFailure: Boolean = false) = locked {
        val release = current.release ?: return@locked
        if (release.version <= requireNotNull(AppVersion.parse(BuildConfig.APP_VERSION))) {
            clear()
            return@locked
        }
        when (current.status) {
            UpdateStatus.IDLE -> Unit
            UpdateStatus.DOWNLOADING -> queryDownload()
            UpdateStatus.VERIFYING -> finishDownload(release)
            UpdateStatus.READY -> {
                if (!apk(release).isFile) throw UpdateException(UpdateFailure.VERIFICATION, "Missing update APK")
                if (current.downloadId >= 0) cleanupVerifiedDownload()
            }
            UpdateStatus.FAILED -> if (clearFailure) clear()
        }
    }

    internal suspend fun start(release: ReleaseInfo, replace: ReleaseInfo?) = locked(release) {
        if (current.busy || current.ready && (current.matches(release) || current.release != replace)) return@locked
        val asset = release.asset ?: return@locked
        val external = context.getExternalFilesDir(DOWNLOADS) ?: throw IOException("No download storage")
        if (external.usableSpace < asset.sizeBytes) throw IOException("Insufficient download space")
        clear()
        val name = "update-${UUID.randomUUID()}.download"
        val request = DownloadManager.Request(Uri.parse(asset.url))
            .setTitle("c001apk ${release.version}")
            .setMimeType("application/octet-stream")
            .setAllowedOverRoaming(false)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_HIDDEN)
            .setDestinationInExternalFilesDir(context, DOWNLOADS, name)
        // 先记下唯一目标，进程在系统入队与写回 ID 之间退出时也能找回下载。
        save(UpdateState(release, UpdateStatus.DOWNLOADING, stagingName = name, requestInstall = true))
        val id = manager.enqueue(request)
        if (id < 0) throw UpdateException(UpdateFailure.DOWNLOAD, "Cannot enqueue update")
        mutableState.value = current.copy(downloadId = id)
        save(current)
    }

    internal suspend fun cancel(id: Long) = locked {
        if (id >= 0 && current.status == UpdateStatus.DOWNLOADING && id == current.downloadId) clear()
    }

    internal suspend fun setInstallRequest(release: ReleaseInfo, requested: Boolean) = locked {
        if (current.matches(release) && (current.ready || current.busy)) {
            save(current.copy(requestInstall = requested))
        }
    }

    internal suspend fun prepareInstallation(release: ReleaseInfo): File? {
        var result: File? = null
        locked {
            if (!current.ready || !current.matches(release) || !current.requestInstall) return@locked
            val file = apk(release)
            verifyUpdate(context, file, release)
            result = file
        }
        return result
    }

    private suspend fun locked(candidate: ReleaseInfo? = null, action: () -> Unit) = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                if (!loaded) {
                    loaded = true
                    mutableState.value = try {
                        Json.decodeFromString<UpdateState>(registry.readText())
                    } catch (_: FileNotFoundException) {
                        UpdateState()
                    }
                }
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w(TAG, "Failed to process update", error)
                val failure = (error as? UpdateException)?.failure ?: UpdateFailure.STORAGE
                val failed = UpdateState(candidate ?: current.release, UpdateStatus.FAILED, failure = failure)
                try {
                    clear()
                    save(failed)
                } catch (cleanup: Exception) {
                    Log.w(TAG, "Failed to clean up update", cleanup)
                    mutableState.value = failed
                }
            }
        }
    }

    private fun queryDownload() {
        val release = requireNotNull(current.release)
        val asset = requireNotNull(release.asset)
        val query = DownloadManager.Query()
        if (current.downloadId >= 0) query.setFilterById(current.downloadId)
        val cursor = manager.query(query) ?: throw UpdateException(UpdateFailure.DOWNLOAD, "Download query failed")
        cursor.use {
            while (it.moveToNext()) {
                if (current.downloadId < 0) {
                    val target = Uri.fromFile(staging()).toString()
                    if (it.getString(it.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI)) != target ||
                        it.getString(it.getColumnIndexOrThrow(DownloadManager.COLUMN_URI)) != asset.url
                    ) continue
                    save(current.copy(downloadId = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_ID))))
                }
                when (it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))) {
                    DownloadManager.STATUS_SUCCESSFUL -> finishDownload(release)
                    DownloadManager.STATUS_PENDING, DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PAUSED -> {
                        val bytes = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                        val percent = (bytes.toDouble() / asset.sizeBytes * 100).toInt().coerceIn(0, 100)
                        mutableState.value = current.copy(percent = percent)
                    }
                    else -> {
                        val reason = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                        val failure = if (reason == DownloadManager.ERROR_INSUFFICIENT_SPACE) UpdateFailure.STORAGE else UpdateFailure.DOWNLOAD
                        throw UpdateException(failure, "Download failed: $reason")
                    }
                }
                return
            }
        }
        throw UpdateException(UpdateFailure.DOWNLOAD, "Missing download")
    }

    private fun finishDownload(release: ReleaseInfo) {
        save(current.copy(status = UpdateStatus.VERIFYING, percent = 100))
        val file = apk(release)
        if (!file.isFile) {
            val source = staging()
            val size = requireNotNull(release.asset).sizeBytes
            if (source.length() != size) throw UpdateException(UpdateFailure.VERIFICATION, "Invalid download size")
            if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Missing update directory")
            if (directory.usableSpace < size) throw IOException("Insufficient installation space")
            val part = File(directory, "update.part")
            source.copyTo(part, overwrite = true)
            verifyUpdate(context, part, release)
            if (!part.renameTo(file)) throw IOException("Cannot publish verified APK")
        } else {
            verifyUpdate(context, file, release)
        }
        // 安装只读私有目录中的已校验副本。先持久化再移除系统任务，避免重启丢失结果。
        save(current.copy(status = UpdateStatus.READY))
        cleanupVerifiedDownload()
    }

    private fun cleanupVerifiedDownload() {
        // 暂存区暂时不可用时保留已校验的私有副本，下次刷新重试清理。
        try {
            removeStaging()
            save(current.copy(downloadId = -1, stagingName = ""))
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            Log.w(TAG, "Failed to remove update staging file", error)
        }
    }

    private fun apk(release: ReleaseInfo) = File(directory, "update-${requireNotNull(release.asset).id}.apk")

    private fun staging(): File {
        val dir = context.getExternalFilesDir(DOWNLOADS) ?: throw IOException("No download storage")
        require(current.stagingName.matches(Regex("update-[a-f0-9-]+[.]download")))
        return File(dir, current.stagingName)
    }

    private fun removeStaging() {
        if (current.downloadId >= 0) manager.remove(current.downloadId)
        if (current.stagingName.isNotEmpty()) deleteFile(staging())
    }

    private fun clear() {
        removeStaging()
        current.release?.takeIf { it.asset != null }?.let { deleteFile(apk(it)) }
        deleteFile(File(directory, "update.part"))
        save(UpdateState())
    }

    private fun deleteFile(file: File) {
        if (file.exists() && !file.delete()) throw IOException("Cannot remove ${file.name}")
    }

    private fun save(state: UpdateState) {
        registry.writeText(Json.encodeToString(state))
        mutableState.value = state
    }

    private companion object {
        const val DOWNLOADS = "updates"
        const val TAG = "UpdateDownload"
    }
}
