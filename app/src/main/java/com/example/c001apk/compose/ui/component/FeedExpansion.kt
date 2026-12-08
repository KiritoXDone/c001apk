package com.example.c001apk.compose.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.collect
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val NEXT_FEED_VISIT_ID = AtomicLong(0L)

private fun nextFeedVisitId(): String = NEXT_FEED_VISIT_ID.incrementAndGet().toString()

internal interface FeedExpansionNavigation {
    val originId: String

    fun createEntry(feedId: String, visitId: String): NavKey

    fun open(entry: NavKey, preview: HomeFeedResponse.Data, onOpen: () -> Unit): Boolean

    fun containsEntry(entry: NavKey): Boolean
}

internal class FeedPreview(val data: HomeFeedResponse.Data, val onConsumed: () -> Unit)

internal val LocalFeedExpansionNavigation = staticCompositionLocalOf<FeedExpansionNavigation?> { null }
internal val LocalFeedPreview = staticCompositionLocalOf<FeedPreview?> { null }

internal class FeedCardExpansion(val modifier: Modifier, val onOpen: () -> Unit)

@Composable
internal fun rememberFeedCardExpansion(
    data: HomeFeedResponse.Data,
    onOpen: () -> Unit,
): FeedCardExpansion? {
    val navigation = LocalFeedExpansionNavigation.current ?: return null
    val feedId = data.id?.takeIf(String::isNotBlank) ?: return null
    val transition = LocalNavTransitionScope.current
    val chrome = LocalFeedExpansionChrome.current
    val currentOnOpen by rememberUpdatedState(onOpen)
    var visitId by rememberSaveable(navigation.originId, feedId) {
        mutableStateOf(nextFeedVisitId())
    }
    var wasOpened by rememberSaveable(navigation.originId, feedId) { mutableStateOf(false) }
    val entry = remember(navigation, feedId, visitId) { navigation.createEntry(feedId, visitId) }

    // 仅在卡片真正打开过时监听返回动画完成，避免滚动期为每张卡片创建空转协程。
    if (wasOpened) {
        LaunchedEffect(transition, navigation, entry) {
            snapshotFlow {
                !navigation.containsEntry(entry) && transition.relativeDepth == 0f && !transition.isRunning
            }.collect { hasReturned ->
                if (hasReturned) {
                    wasOpened = false
                    visitId = nextFeedVisitId()
                }
            }
        }
    }

    return FeedCardExpansion(
        modifier = Modifier.navTransitionSource(
            route = entry,
            cornerRadius = 16.dp,
            containerColor = MiuixTheme.colorScheme.surfaceContainer,
            sourceKey = visitId,
        ),
        onOpen = {
            if (navigation.open(entry, data) { currentOnOpen() }) {
                wasOpened = true
                chrome?.open(entry)
            }
        },
    )
}
