package com.example.c001apk.compose.ui.message

import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.notification.NoticeType
import com.example.c001apk.compose.ui.notification.notificationCategories

internal enum class MessageEntry(val titleRes: Int, val destination: NoticeType) {
    NOTICES(R.string.notice_notifications, NoticeType.NOTICES),
    LIKES(R.string.action_like, NoticeType.LIKE),
    FOLLOWS(R.string.follow, NoticeType.FOLLOW),
    MESSAGES(R.string.label_private_message, NoticeType.MESSAGE);

    fun unreadCount(counts: Map<NoticeType, Int?>): Int {
        val types = if (this == NOTICES) notificationCategories else listOf(destination)
        return types.sumOf { (counts[it] ?: 0).coerceAtLeast(0).toLong() }
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }
}
