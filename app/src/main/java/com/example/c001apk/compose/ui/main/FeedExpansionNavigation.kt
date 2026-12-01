package com.example.c001apk.compose.ui.main

import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.ui.component.FeedExpansionNavigation
import top.yukonga.miuix.kmp.nav.core.NavKey

internal class AppFeedExpansionNavigation(
    private val navigator: AppNavigator,
    override val originId: String,
    private val accountRevision: Long,
) : FeedExpansionNavigation {
    override fun createEntry(feedId: String, visitId: String): NavKey =
        ExpandedFeedNavEntry(AppDestination.Feed(feedId), visitId)

    override fun open(entry: NavKey, preview: HomeFeedResponse.Data, onOpen: () -> Unit): Boolean =
        navigator.withFeedExpansion(entry as ExpandedFeedNavEntry, originId, accountRevision, preview, onOpen)

    override fun containsEntry(entry: NavKey): Boolean = navigator.controller.backStack.contains(entry)
}

internal data class FeedExpansionRequest(
    val entry: ExpandedFeedNavEntry,
    val originId: String,
    val accountRevision: Long,
    val preview: HomeFeedResponse.Data,
)
