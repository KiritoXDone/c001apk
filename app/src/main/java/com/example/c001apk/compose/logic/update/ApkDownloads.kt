package com.example.c001apk.compose.logic.update

import android.content.Context
import com.example.c001apk.compose.logic.repository.NetworkRepo
import com.example.c001apk.compose.logic.repository.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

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
            // 兼容旧版下载管理中保留的自更新记录。
            if (target.releasePath != null) {
                "https://github.com${target.releasePath}"
            } else {
                networkRepo.getAppDownloadLink(target.packageName, target.appId, target.versionCode)
                    .first().getOrThrow()
            }
        },
    )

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
