package com.example.c001apk.compose.logic.cache

import android.content.Context
import android.util.Log
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.example.c001apk.compose.logic.repository.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Singleton
class StartupImageCacheCleaner @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val preferences: UserPreferencesRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // 每个进程只在首次进入主界面时清理，任务不随 Activity 重建或销毁而取消。
    private val cleanup = scope.async(
        start = CoroutineStart.LAZY,
    ) {
        try {
            if (preferences.data.first().autoClearImageCache) clearImageCaches()
        } catch (e: IOException) {
            Log.w("StartupImageCache", "自动清理图片缓存失败", e)
        }
    }

    suspend fun awaitCleanup() = cleanup.await()

    @OptIn(ExperimentalCoilApi::class)
    private fun clearImageCaches() {
        val loader = Coil.imageLoader(context)
        loader.memoryCache?.clear()
        loader.diskCache?.clear()

        val directories = buildList {
            listOf("mojito", "motion-photo", "live-photo-video", "live-photo-export").forEach { name ->
                add(File(context.cacheDir, name))
            }
            context.externalCacheDirs.filterNotNull().forEach { root ->
                add(File(root, "imageShare"))
            }
            // 清理旧版看图器留下的主进程 Sketch 缓存及数字后缀目录。
            (listOf(context.cacheDir) + context.externalCacheDirs.filterNotNull()).forEach { root ->
                for (index in 0..10) {
                    add(File(root, "sketch" + if (index == 0) "" else index.toString()))
                }
            }
        }
        // 仅对成功原子重命名隔离的目录走后台异步删除；重命名失败时同步清理，避免与新下载竞争。
        val stamp = System.nanoTime()
        val deferredDeletes = ArrayList<File>()
        var syncFailed = false
        directories.forEachIndexed { index, directory ->
            if (!directory.exists()) return@forEachIndexed
            val trash = File(directory.parentFile, ".c001-trash-$stamp-$index")
            if (directory.renameTo(trash)) {
                deferredDeletes.add(trash)
            } else if (!directory.deleteRecursively()) {
                syncFailed = true
            }
        }
        // 同步回收上次异常中断遗留的临时清理目录。
        (listOf(context.cacheDir) + context.externalCacheDirs.filterNotNull()).forEach { root ->
            root.listFiles { file -> file.name.startsWith(".c001-trash-") }?.forEach { stale ->
                if (stale !in deferredDeletes) deferredDeletes.add(stale)
            }
        }
        if (deferredDeletes.isNotEmpty()) {
            scope.launch {
                deferredDeletes.forEach { target ->
                    if (!target.deleteRecursively()) {
                        Log.w("StartupImageCache", "部分图片缓存未能清理：${target.name}")
                    }
                }
            }
        }
        if (syncFailed) throw IOException("部分图片缓存未能清理")
    }
}
