package com.example.c001apk.compose.logic.repository

import com.example.c001apk.compose.di.RecentEmoji
import com.example.c001apk.compose.logic.dao.StringEntityDao
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecentEmojiRepo @Inject constructor(
    @param:RecentEmoji
    private val recentEmojiDao: StringEntityDao,
) {

    val recentEmojis = recentEmojiDao.loadRecentEmojis()

    suspend fun rememberEmoji(emoji: String) {
        recentEmojiDao.rememberEmoji(emoji, System.currentTimeMillis())
    }

    suspend fun deleteAll() {
        recentEmojiDao.deleteAll()
    }

}
