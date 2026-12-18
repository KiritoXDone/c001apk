package com.example.c001apk.compose.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.FavoriteReplyEntity
import com.example.c001apk.compose.logic.model.FeedEntity
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.component.AdaptiveCardColumn
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.MiuixActionButton
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.MiuixPagerTabRow
import com.example.c001apk.compose.ui.component.MiuixScaffold
import com.example.c001apk.compose.ui.component.MiuixToolbarIconButton
import com.example.c001apk.compose.ui.component.MiuixTopBar
import com.example.c001apk.compose.ui.component.TopBarScrollPage
import com.example.c001apk.compose.ui.component.cards.FavoriteReplyCard
import com.example.c001apk.compose.ui.component.cards.HistoryCard
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.ui.ffflist.FFFContentScreen
import com.example.c001apk.compose.ui.ffflist.FFFListType
import com.example.c001apk.compose.util.ReportType
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private sealed interface LocalFavoriteEntry {
    val key: String
    val contentType: String
    val savedTimeMs: Long

    data class Feed(val data: FeedEntity) : LocalFavoriteEntry {
        override val key: String = "feed:${data.id}"
        override val contentType: String = "feed"
        override val savedTimeMs: Long = data.time.toLongOrNull() ?: 0L
    }

    data class Reply(val data: FavoriteReplyEntity) : LocalFavoriteEntry {
        override val key: String = "reply:${data.id}"
        override val contentType: String = "reply"
        override val savedTimeMs: Long = data.savedTime
    }
}

@Composable
internal fun MyCollectionsScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onViewReply: (String, String) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onReport: (String, ReportType) -> Unit,
    onViewFFFList: (String?, String, String?, String?) -> Unit,
) {
    val sources = listOf(
        stringResource(R.string.profile_local_favorites),
        stringResource(R.string.profile_cloud_favorites),
    )
    val pagerState = rememberPagerState { sources.size }
    val prefs = LocalUserPreferences.current
    val localViewModel =
        hiltViewModel<HistoryViewModel, HistoryViewModel.ViewModelFactory>(key = HistoryType.FAV.name) {
            it.create(HistoryType.FAV)
        }
    val localFavorites by localViewModel.dataList.collectAsStateWithLifecycle(initialValue = emptyList())
    val favoriteReplies by localViewModel.favoriteReplyList.collectAsStateWithLifecycle(initialValue = emptyList())
    val localEntries = remember(localFavorites, favoriteReplies) {
        (localFavorites.map(LocalFavoriteEntry::Feed) + favoriteReplies.map(LocalFavoriteEntry::Reply))
            .sortedByDescending(LocalFavoriteEntry::savedTimeMs)
    }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(pagerState.currentPage) {
        showClearDialog = false
    }

    MiuixScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Column {
                MiuixTopBar(
                    title = stringResource(R.string.profile_collections),
                    navigationIcon = { BackButton(onBack) },
                    actions = {
                        if (pagerState.currentPage == 0 && localEntries.isNotEmpty()) {
                            MiuixToolbarIconButton(onClick = { showClearDialog = true }) {
                                Icon(MiuixIconVectors.delete, contentDescription = stringResource(R.string.history_clear))
                            }
                        }
                    },
                )
                MiuixPagerTabRow(tabs = sources, pagerState = pagerState)
            }
        },
    ) { padding ->
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            TopBarScrollPage(active = pagerState.currentPage == page) {
                if (page == 0) {
                    if (localEntries.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                            LoadingCard(state = LoadingState.Empty)
                        }
                    } else {
                        val layoutDirection = LocalLayoutDirection.current
                        AdaptiveCardColumn(
                            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
                            contentPadding = PaddingValues(
                                start = padding.calculateLeftPadding(layoutDirection) + 10.dp,
                                top = 10.dp,
                                end = padding.calculateRightPadding(layoutDirection) + 10.dp,
                                bottom = padding.calculateBottomPadding() + 10.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(
                                items = localEntries,
                                key = { it.key },
                                contentType = { it.contentType },
                            ) { entry ->
                                when (entry) {
                                    is LocalFavoriteEntry.Feed -> HistoryCard(
                                        data = entry.data,
                                        onViewUser = onViewUser,
                                        onReport = onReport,
                                        onDelete = localViewModel::delete,
                                        onBlockUser = localViewModel::blockUser,
                                        onOpenLink = onOpenLink,
                                        onViewFeed = onViewFeed,
                                        onCopyText = onCopyText,
                                    )

                                    is LocalFavoriteEntry.Reply -> FavoriteReplyCard(
                                        data = entry.data,
                                        onViewUser = onViewUser,
                                        onViewFeed = onViewFeed,
                                        onViewReply = onViewReply,
                                        onOpenLink = onOpenLink,
                                        onCopyText = onCopyText,
                                        onReport = onReport,
                                        onBlockUser = localViewModel::blockUser,
                                        onRemoveFavorite = localViewModel::deleteFavoriteReply,
                                    )
                                }
                            }
                        }
                    }
                } else if (prefs.isLogin) {
                    FFFContentScreen(
                        uid = null,
                        id = null,
                        type = FFFListType.COLLECTION.name,
                        paddingValues = padding,
                        refreshState = null,
                        resetRefreshState = {},
                        onViewUser = onViewUser,
                        onViewFeed = onViewFeed,
                        onOpenLink = onOpenLink,
                        onCopyText = onCopyText,
                        onReport = onReport,
                        onViewFFFList = onViewFFFList,
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    ) {
                        Text(
                            stringResource(R.string.profile_cloud_favorites_login),
                            style = MiuixTheme.textStyles.body2,
                            textAlign = TextAlign.Center,
                        )
                        MiuixActionButton(onClick = onLogin) { Text(stringResource(R.string.profile_login)) }
                    }
                }
            }
        }
    }

    if (showClearDialog && pagerState.currentPage == 0) {
        HistoryClearDialog(
            type = HistoryType.FAV,
            onDismiss = { showClearDialog = false },
            onClear = localViewModel::clearAll,
        )
    }
}
