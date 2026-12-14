package com.example.c001apk.compose.logic.update

import android.app.Activity
import android.app.Application
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.settings.AppLanguage
import com.example.c001apk.compose.util.makeToast
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

object ApkDownloadInstaller : Application.ActivityLifecycleCallbacks {
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val queryExecutor = Executors.newSingleThreadExecutor()
    private val pendingDownloadIds = ConcurrentHashMap.newKeySet<Long>()
    private val pendingInstallUris = ArrayDeque<Uri>()
    private val receiverLock = Any()

    private var receiverRegistered = false
    private var resumedActivity: WeakReference<Activity>? = null

    private val downloadCompleteReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
            val downloadId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
            if (downloadId < 0L || !pendingDownloadIds.remove(downloadId)) return
            val appContext = context.applicationContext
            val pendingResult = goAsync()
            queryExecutor.execute {
                try {
                    val apkUri = resolveCompletedApkUri(appContext, downloadId) ?: return@execute
                    mainHandler.post { openOrQueueInstall(apkUri) }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    fun downloadApk(
        context: Context,
        url: String,
        name: String,
        autoOpenOnComplete: Boolean,
    ): Long {
        val appContext = context.applicationContext
        if (autoOpenOnComplete) {
            ensureReceiverRegistered(appContext)
        }
        val safeName = sanitizeFileName(name)
        val downloadManager =
            appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse(url))
            .setMimeType(APK_MIME_TYPE)
            .setTitle(safeName)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName)
        val downloadId = downloadManager.enqueue(request)
        if (autoOpenOnComplete) {
            pendingDownloadIds.add(downloadId)
        }
        return downloadId
    }

    override fun onActivityResumed(activity: Activity) {
        resumedActivity = WeakReference(activity)
        val nextUri = pendingInstallUris.removeFirstOrNull() ?: return
        launchInstaller(activity, nextUri)
    }

    override fun onActivityPaused(activity: Activity) {
        if (resumedActivity?.get() === activity) {
            resumedActivity = null
        }
    }

    override fun onActivityDestroyed(activity: Activity) {
        if (resumedActivity?.get() === activity) {
            resumedActivity = null
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    private fun ensureReceiverRegistered(appContext: Context) {
        synchronized(receiverLock) {
            if (receiverRegistered) return
            ContextCompat.registerReceiver(
                appContext,
                downloadCompleteReceiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                ContextCompat.RECEIVER_EXPORTED,
            )
            receiverRegistered = true
        }
    }

    private fun resolveCompletedApkUri(appContext: Context, downloadId: Long): Uri? {
        val downloadManager =
            appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return null
        val query = DownloadManager.Query().setFilterById(downloadId)
        val succeeded = downloadManager.query(query)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use false
            val statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
            statusIndex >= 0 && cursor.getInt(statusIndex) == DownloadManager.STATUS_SUCCESSFUL
        } == true
        if (!succeeded) return null
        return downloadManager.getUriForDownloadedFile(downloadId)
    }

    private fun openOrQueueInstall(apkUri: Uri) {
        val activity = resumedActivity?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }
        if (activity != null) {
            launchInstaller(activity, apkUri)
        } else {
            pendingInstallUris.addLast(apkUri)
        }
    }

    private fun launchInstaller(activity: Activity, apkUri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            activity.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
            activity.makeToast(AppLanguage.getString(R.string.apk_open_failed))
        }
    }

    private fun sanitizeFileName(rawName: String): String {
        val cleaned = rawName.trim().replace('/', '_').replace('\\', '_')
        return cleaned.ifEmpty { "app.apk" }
    }
}
