package com.example.c001apk.compose.logic.update

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@AndroidEntryPoint
class UpdateReceiver : BroadcastReceiver() {
    @Inject lateinit var installer: UpdateInstaller

    override fun onReceive(context: Context, intent: Intent) {
        // 只把系统广播当作刷新信号，下载状态与安装包均由应用自行复核。
        if (intent.action == DownloadManager.ACTION_DOWNLOAD_COMPLETE || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            refreshUpdate(installer)
        }
    }
}

@AndroidEntryPoint
class CancelUpdateReceiver : BroadcastReceiver() {
    @Inject lateinit var installer: UpdateInstaller

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.data?.schemeSpecificPart?.toLongOrNull()?.takeIf { it >= 0 } ?: return
        refreshUpdate(installer, id)
    }
}

private fun BroadcastReceiver.refreshUpdate(installer: UpdateInstaller, cancelId: Long? = null) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.Main.immediate).launch {
        try {
            installer.refresh(cancelId)
        } finally {
            pending.finish()
        }
    }
}
