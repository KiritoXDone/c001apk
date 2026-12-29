package com.example.c001apk.compose.ui.feed

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.ui.component.cards.FEED_CONTENT_HORIZONTAL_PADDING
import kotlinx.coroutines.flow.filterNotNull

@Composable
internal fun FeedDetailLists(
    split: Boolean,
    postState: LazyListState,
    replyState: LazyListState,
    padding: PaddingValues,
    replyBottomSpacing: Dp,
    hideUntilReplyPositioned: Boolean,
    postItems: LazyListScope.() -> Unit,
    replyItems: LazyListScope.() -> Unit,
) {
    fun contentPadding(extraBottom: Dp = 0.dp) = PaddingValues(
        start = FEED_CONTENT_HORIZONTAL_PADDING,
        end = FEED_CONTENT_HORIZONTAL_PADDING,
        top = padding.calculateTopPadding() + 12.dp,
        bottom = padding.calculateBottomPadding() + 16.dp + extraBottom,
    )
    val replyVisibility = Modifier.graphicsLayer { alpha = if (hideUntilReplyPositioned) 0f else 1f }
    if (split) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Row(Modifier.widthIn(max = 1600.dp).fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxHeight().testTag("feed_detail_post"),
                    state = postState,
                    contentPadding = contentPadding(),
                    content = postItems,
                )
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxHeight().then(replyVisibility).testTag("feed_detail_replies"),
                    state = replyState,
                    contentPadding = contentPadding(replyBottomSpacing),
                    content = replyItems,
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().then(replyVisibility).testTag("feed_detail_list"),
            state = replyState,
            contentPadding = contentPadding(replyBottomSpacing),
        ) {
            postItems()
            replyItems()
        }
    }
}

@Composable
internal fun SyncFeedDetailScroll(
    split: Boolean,
    combinedState: LazyListState,
    postState: LazyListState,
    replyState: LazyListState,
    postItemCount: Int,
    enteredFromReply: Boolean,
) {
    var wasSplit by rememberSaveable { mutableStateOf(split) }
    var readingReplies by rememberSaveable { mutableStateOf(enteredFromReply) }
    if (split) {
        LaunchedEffect(postState, replyState) {
            snapshotFlow {
                when {
                    postState.isScrollInProgress -> false
                    replyState.isScrollInProgress -> true
                    else -> null
                }
            }.filterNotNull().collect { readingReplies = it }
        }
    }
    if (wasSplit == split) return
    SideEffect {
        // 合并时接续最近滚动的一栏；展开时只更新单列当前可见的区域。
        if (split) {
            val index = combinedState.firstVisibleItemIndex
            readingReplies = index >= postItemCount
            val target = if (readingReplies) replyState else postState
            target.requestScrollToItem(
                if (readingReplies) index - postItemCount else index,
                combinedState.firstVisibleItemScrollOffset,
            )
        } else {
            val source = if (readingReplies) replyState else postState
            combinedState.requestScrollToItem(
                source.firstVisibleItemIndex + if (readingReplies) postItemCount else 0,
                source.firstVisibleItemScrollOffset,
            )
        }
        wasSplit = split
    }
}
