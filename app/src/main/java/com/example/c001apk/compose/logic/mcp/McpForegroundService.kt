package com.example.c001apk.compose.logic.mcp

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.settings.AppLanguage
import com.example.c001apk.compose.ui.main.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

// 前台通知保活服务，仅在 MCP 服务运行时存活，进程被回收后不自动重建。
@AndroidEntryPoint
class McpForegroundService : Service() {

    @Inject
    lateinit var mcpServiceManager: McpServiceManager

    private var activeSessionId: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val sessionId = intent?.getLongExtra(EXTRA_SESSION_ID, 0L) ?: 0L
        val localized = AppLanguage.wrap(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    localized.getString(R.string.mcp_notification_channel),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setContentTitle(localized.getString(R.string.mcp_notification_title))
            .setContentText(localized.getString(R.string.mcp_notification_text))
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()

        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }

        // 系统在后台限制或权限异常时可能拒绝前台提升，捕获后通知管理器回滚监听状态。
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
        } catch (_: SecurityException) {
            handlePromotionFailure(sessionId, startId)
            return START_NOT_STICKY
        } catch (_: IllegalStateException) {
            handlePromotionFailure(sessionId, startId)
            return START_NOT_STICKY
        }

        if (!mcpServiceManager.isActiveSession(sessionId)) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
            return START_NOT_STICKY
        }

        activeSessionId = sessionId
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val sessionId = activeSessionId
        activeSessionId = 0L
        if (sessionId != 0L) {
            mcpServiceManager.stopForTaskRemoved(sessionId)
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        val sessionId = activeSessionId
        activeSessionId = 0L
        if (sessionId != 0L) {
            mcpServiceManager.onForegroundServiceDestroyed(sessionId)
        }
        super.onDestroy()
    }

    private fun handlePromotionFailure(sessionId: Long, startId: Int) {
        if (sessionId != 0L) {
            mcpServiceManager.onForegroundPromotionFailed(sessionId)
        }
        stopSelf(startId)
    }

    companion object {
        const val EXTRA_SESSION_ID = "mcp_session_id"
        private const val CHANNEL_ID = "mcp"
        private const val NOTIFICATION_ID = 18765
    }
}
