package com.example.c001apk.compose.logic.update

import android.content.Context
import com.example.c001apk.compose.BuildConfig
import com.example.c001apk.compose.logic.repository.NetworkRepo
import com.example.c001apk.compose.logic.repository.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Singleton
class ApkDownloads @Inject constructor(
    @ApplicationContext context: Context,
    networkRepo: NetworkRepo,
    preferences: UserPreferencesRepository,
) {
    private val revision = MutableStateFlow(0L)
    internal val changes = revision.asStateFlow()

    internal fun refresh() = revision.update { it + 1 }

    private val queue = ApkDownloadQueue(
        storage = SystemApkDownloads(context),
        autoOpen = { preferences.data.first().autoOpenDownloadedApk },
        resolveLink = { target ->
            if (target.releasePath != null) {
                "https://github.com${target.releasePath}"
            } else {
                networkRepo.getAppDownloadLink(target.packageName, target.appId, target.versionCode)
                    .first().getOrThrow()
            }
        },
    )

    suspend fun requestSelfUpdate(release: ReleaseInfo): ApkDownloadResult {
        val target = release.downloadTarget() ?: return ApkDownloadResult.FAILED
        return try {
            request(target)
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            ApkDownloadResult.FAILED
        }
    }

    internal suspend fun request(target: ApkDownloadTarget, restart: ApkDownloadTask? = null) =
        withContext(Dispatchers.IO) {
            queue.request(target, restart).also { if (it == ApkDownloadResult.STARTED) refresh() }
        }

    internal suspend fun tasks(verifiedFiles: Set<Long>) = withContext(Dispatchers.IO) { queue.tasks(verifiedFiles) }

    internal suspend fun hasActiveDownload(ids: LongArray) =
        withContext(Dispatchers.IO) { queue.hasActiveDownload(ids) }

    internal suspend fun remove(task: ApkDownloadTask, pause: Boolean) = withContext(Dispatchers.IO) {
        queue.remove(task, pause)
        refresh()
    }

    internal suspend fun install(task: ApkDownloadTask) =
        withContext(Dispatchers.IO) { queue.install(task) }
}

// 重试自更新只需仓库中的公开资源路径，临时查询参数不进入下载记录。
internal fun ReleaseInfo.downloadTarget(): ApkDownloadTarget? {
    val url = download?.toHttpUrlOrNull() ?: return null
    if (!url.isHttps || url.host != "github.com" ||
        !url.encodedPath.startsWith("/${BuildConfig.UPDATE_REPOSITORY}/releases/download/", ignoreCase = true)
    ) return null
    return ApkDownloadTarget(
        packageName = BuildConfig.APPLICATION_ID,
        appId = "",
        title = "c001apk",
        versionName = version.toString(),
        versionCode = "",
        releasePath = url.encodedPath,
    )
}
