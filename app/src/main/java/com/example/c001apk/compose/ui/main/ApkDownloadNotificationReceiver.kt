package com.example.c001apk.compose.ui.main

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.c001apk.compose.logic.update.ApkDownloads
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal const val ACTION_OPEN_APK_DOWNLOADS = "com.example.c001apk.compose.action.OPEN_APK_DOWNLOADS"

@AndroidEntryPoint
class ApkDownloadNotificationReceiver : BroadcastReceiver() {
    @Inject lateinit var downloads: ApkDownloads

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != DownloadManager.ACTION_NOTIFICATION_CLICKED) return
        val ids = intent.getLongArrayExtra(DownloadManager.EXTRA_NOTIFICATION_CLICK_DOWNLOAD_IDS) ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main.immediate).launch {
            try {
                // 系统会合并同一应用的下载通知，失败通知也可能发出相同广播。
                if (downloads.hasActiveDownload(ids)) {
                    context.startActivity(
                        Intent(context, MainActivity::class.java)
                            .setAction(ACTION_OPEN_APK_DOWNLOADS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w("ApkDownloads", "无法从系统通知打开下载管理", failure)
            } finally {
                pending.finish()
            }
        }
    }
}
