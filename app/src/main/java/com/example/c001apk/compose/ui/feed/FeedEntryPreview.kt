package com.example.c001apk.compose.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.ui.component.cards.FEED_CONTENT_HORIZONTAL_PADDING
import com.example.c001apk.compose.ui.component.cards.FeedMessage
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

// 预览只展示已有正文和媒体，不创建点赞、投票或评论操作状态。
@Composable
internal fun FeedEntryPreview(
    data: HomeFeedResponse.Data,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
) {
    val preview = remember(data) { data.copy(replyRows = null) }
    Column(
        Modifier.fillMaxWidth()
            .squircleClip(0.dp, 0.dp, 20.dp, 20.dp)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .padding(bottom = 12.dp),
    ) {
        FeedMessage(
            modifier = Modifier.padding(horizontal = FEED_CONTENT_HORIZONTAL_PADDING).fillMaxWidth(),
            data = preview,
            isFeedContent = true,
            onViewFeed = { _, _ -> },
            onOpenLink = onOpenLink,
            onCopyText = onCopyText,
            largeImageModifier = Modifier.fillMaxWidth(),
        )
    }
}
