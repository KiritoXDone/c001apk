package com.example.c001apk.compose.logic.update

import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.settings.AppLanguage
import com.example.c001apk.compose.ui.main.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class UpdateFileProvider : FileProvider()

@Singleton
class UpdateInstaller @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloads: UpdateDownload,
) : Application.ActivityLifecycleCallbacks {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private var resumed: WeakReference<ComponentActivity>? = null
    private val activity get() = resumed?.get()?.takeUnless { it.isFinishing || it.isDestroyed }
    private var permissionHost: WeakReference<Activity>? = null
    private var permissionRequest: ReleaseInfo? = null
    private var installing = false
    private var lastFailure: UpdateState? = null

    fun initialize(application: Application) {
        application.registerActivityLifecycleCallbacks(this)
        if (Build.VERSION.SDK_INT >= 26) {
            notifications.createNotificationChannels(
                listOf(
                    NotificationChannel(PROGRESS, AppLanguage.getString(R.string.update_progress_channel), NotificationManager.IMPORTANCE_DEFAULT)
                        .apply { setSound(null, null) },
                    NotificationChannel(RESULT, AppLanguage.getString(R.string.update_channel), NotificationManager.IMPORTANCE_DEFAULT),
                ),
            )
        }
        scope.launch {
            downloads.refresh()
            downloads.state.collect { display() }
        }
    }

    override fun onActivityResumed(activity: Activity) {
        val host = activity as? ComponentActivity ?: return
        resumed = WeakReference(host)
        scope.launch {
            downloads.refresh()
            if (this@UpdateInstaller.activity !== host) return@launch
            val pending = permissionRequest
            if (pending != null && permissionHost?.get() === host && Build.VERSION.SDK_INT >= 26) {
                clearPermissionRequest()
                if (context.packageManager.canRequestPackageInstalls()) downloads.setInstallRequest(pending, true)
                else toast(R.string.update_install_permission)
            }
            display()
        }
    }

    override fun onActivityPaused(activity: Activity) {
        if (resumed?.get() === activity) resumed = null
    }

    override fun onActivityDestroyed(activity: Activity) {
        if (resumed?.get() === activity) resumed = null
        if (permissionHost?.get() === activity) clearPermissionRequest()
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    private fun clearPermissionRequest() {
        permissionHost = null
        permissionRequest = null
    }

    internal suspend fun refresh(id: Long? = null) {
        if (id != null) downloads.cancel(id) else downloads.refresh()
    }

    fun display() {
        val state = downloads.state.value
        val release = state.release
        if (state.status != UpdateStatus.FAILED) lastFailure = null
        val preparing = state.status == UpdateStatus.VERIFYING && state.installationVersionCode > 0
        if (!state.busy || preparing) notifications.cancel(PROGRESS_ID)
        if (preparing) return
        if (state.busy || state.status == UpdateStatus.IDLE || state.ready && !state.requestInstall) {
            notifications.cancel(RESULT_ID)
        }
        when {
            release == null -> return
            state.busy -> notify(state)
            state.failure != null && state != lastFailure -> {
                lastFailure = state
                if (activity != null) toast(state.failure.message) else notify(state)
            }
            state.ready && state.requestInstall && !installing -> {
                val host = activity
                if (host == null) notify(state) else install(host, release)
            }
        }
    }

    private fun install(host: Activity, release: ReleaseInfo) {
        installing = true
        scope.launch {
            try {
                val file = downloads.prepareInstallation(release) ?: return@launch
                val current = downloads.state.value
                if (!current.ready || !current.matches(release) || !current.requestInstall) return@launch
                if (activity !== host) {
                    notify(current)
                    return@launch
                }
                downloads.setInstallRequest(release, false)
                if (activity !== host) {
                    downloads.setInstallRequest(release, true)
                    return@launch
                }
                if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
                    permissionHost = WeakReference(host)
                    permissionRequest = release
                    host.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${host.packageName}")))
                } else {
                    launchInstaller(host, file)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: RuntimeException) {
                clearPermissionRequest()
                Log.w("UpdateInstaller", "Cannot open package installer", error)
                toast(R.string.update_install_error)
            } finally {
                installing = false
            }
        }
    }

    private fun launchInstaller(host: Activity, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updatefileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val flags = PackageManager.MATCH_DEFAULT_ONLY or PackageManager.MATCH_SYSTEM_ONLY
        val installer = checkNotNull(context.packageManager.resolveActivity(intent, flags)).activityInfo
        intent.component = ComponentName(installer.packageName, installer.name)
        host.startActivity(intent)
    }

    private fun notify(state: UpdateState) {
        if (!notifications.areNotificationsEnabled()) return
        val ongoing = state.busy
        val id = if (ongoing) PROGRESS_ID else RESULT_ID
        val intent = Intent(context, MainActivity::class.java)
        intent.action = if (state.ready) INSTALL_UPDATE else SHOW_UPDATE
        val open = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val text = when {
            state.failure != null -> AppLanguage.getString(state.failure.message)
            state.ready -> AppLanguage.getString(R.string.update_notification_ready)
            state.status == UpdateStatus.VERIFYING -> AppLanguage.getString(R.string.update_verifying)
            else -> AppLanguage.getString(R.string.update_progress, state.percent)
        }
        val notification = NotificationCompat.Builder(context, if (ongoing) PROGRESS else RESULT)
            .setSmallIcon(if (ongoing) android.R.drawable.stat_sys_download else android.R.drawable.stat_sys_download_done)
            .setContentTitle(AppLanguage.getString(R.string.update_notification_title, state.release?.version.toString()))
            .setContentText(text)
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setShowWhen(!ongoing)
        if (ongoing) {
            notification.setSilent(true).setProgress(100, state.percent, state.status == UpdateStatus.VERIFYING)
            if (state.status == UpdateStatus.DOWNLOADING && state.downloadId >= 0) {
                val cancel = Intent(context, CancelUpdateReceiver::class.java)
                    .setData(Uri.fromParts("update-download", state.downloadId.toString(), null))
                val action = PendingIntent.getBroadcast(context, 0, cancel, PendingIntent.FLAG_IMMUTABLE)
                notification.addAction(0, AppLanguage.getString(R.string.apk_download_cancel), action)
            }
        } else {
            notification.setStyle(NotificationCompat.BigTextStyle().bigText(text))
        }
        try {
            notifications.notify(id, notification.build())
        } catch (error: SecurityException) {
            Log.w("UpdateInstaller", "Notification permission denied", error)
        }
    }

    private fun toast(message: Int) {
        Toast.makeText(context, AppLanguage.getString(message), Toast.LENGTH_LONG).show()
    }

    companion object {
        const val INSTALL_UPDATE = "com.example.c001apk.compose.action.INSTALL_UPDATE"
        const val SHOW_UPDATE = "com.example.c001apk.compose.action.SHOW_UPDATE"
        private const val PROGRESS = "update_progress"
        private const val RESULT = "update_result"
        private const val PROGRESS_ID = 2403
        private const val RESULT_ID = 2401
    }
}
