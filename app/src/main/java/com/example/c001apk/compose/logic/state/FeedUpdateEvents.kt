package com.example.c001apk.compose.logic.state

import com.example.c001apk.compose.logic.model.HomeFeedResponse
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

// 在服务端确认动态编辑成功后，通知已打开的详情与列表同步最新内容。
object FeedUpdateEvents {
    private val updates = MutableSharedFlow<HomeFeedResponse.Data>(extraBufferCapacity = 16)
    val events = updates.asSharedFlow()

    suspend fun updated(feed: HomeFeedResponse.Data) {
        updates.emit(feed)
    }
}
