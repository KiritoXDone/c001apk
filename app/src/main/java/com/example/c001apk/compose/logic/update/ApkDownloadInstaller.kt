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
import com.example.c001apk.compose.util.GalleryPermission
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
            if (downloadId < 0L || downloadId !in pendingDownloadIds) return
            val appContext = context.applicationContext
            val pendingResult = goAsync()
            queryExecutor.execute {
                try {
                    openIfCompleted(appContext, downloadId)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    internal fun enqueue(
        context: Context,
        url: String,
        record: ApkDownloadRecord,
        autoOpenOnComplete: Boolean,
    ) {
        val appContext = context.applicationContext
        if (autoOpenOnComplete) {
            ensureReceiverRegistered(appContext)
        }
        val downloadManager =
            appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse(url))
            .setMimeType(APK_MIME_TYPE)
            .setTitle(record.fileName)
            .setDescription(record.target.packageName)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        if (GalleryPermission.granted(appContext)) {
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, record.fileName)
        } else {
            request.setDestinationInExternalFilesDir(appContext, Environment.DIRECTORY_DOWNLOADS, record.fileName)
        }
        val downloadId = downloadManager.enqueue(request)
        check(downloadId > 0L)
        if (autoOpenOnComplete) {
            pendingDownloadIds.add(downloadId)
            // 极小文件可能在登记 ID 之前就已收到完成广播。
            queryExecutor.execute { openIfCompleted(appContext, downloadId) }
        }
    }

    internal fun forget(downloadId: Long) {
        pendingDownloadIds.remove(downloadId)
    }

    internal fun install(context: Context, downloadId: Long) {
        val uri = checkNotNull(context.getSystemService(DownloadManager::class.java)?.getUriForDownloadedFile(downloadId))
        forget(downloadId)
        mainHandler.post { openOrQueueInstall(uri) }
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

    private fun openIfCompleted(context: Context, downloadId: Long) {
        try {
            val manager = checkNotNull(context.getSystemService(DownloadManager::class.java))
            val status = manager.query(DownloadManager.Query().setFilterById(downloadId))?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                else null
            }
            when (status) {
                DownloadManager.STATUS_SUCCESSFUL -> if (pendingDownloadIds.remove(downloadId)) install(context, downloadId)
                DownloadManager.STATUS_FAILED, null -> forget(downloadId)
            }
        } catch (failure: RuntimeException) {
            forget(downloadId)
            mainHandler.post { context.makeToast(AppLanguage.getString(R.string.apk_open_failed)) }
        }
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

}
