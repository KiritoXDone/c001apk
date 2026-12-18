package com.example.c001apk.compose.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.component.AdaptiveCardColumn
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.MiuixActionButton
import com.example.c001apk.compose.ui.component.MiuixPagerTabRow
import com.example.c001apk.compose.ui.component.MiuixScaffold
import com.example.c001apk.compose.ui.component.MiuixToolbarIconButton
import com.example.c001apk.compose.ui.component.MiuixTopBar
import com.example.c001apk.compose.ui.component.TopBarScrollPage
import com.example.c001apk.compose.ui.component.rememberHapticClick
import com.example.c001apk.compose.ui.component.cards.FavoriteReplyCard
import com.example.c001apk.compose.ui.component.cards.HistoryCard
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.ui.ffflist.FFFContentScreen
import com.example.c001apk.compose.ui.ffflist.FFFListType
import com.example.c001apk.compose.util.ReportType
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.SinkFeedback

private enum class LocalFavoriteCategory {
    FEEDS,
    REPLIES,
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
    var localCategory by rememberSaveable { mutableStateOf(LocalFavoriteCategory.FEEDS) }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(pagerState.currentPage, localCategory) {
        showClearDialog = false
    }

    val canClearCurrentPage = pagerState.currentPage == 0 && when (localCategory) {
        LocalFavoriteCategory.FEEDS -> localFavorites.isNotEmpty()
        LocalFavoriteCategory.REPLIES -> favoriteReplies.isNotEmpty()
    }

    MiuixScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Column {
                MiuixTopBar(
                    title = stringResource(R.string.profile_collections),
                    navigationIcon = { BackButton(onBack) },
                    actions = {
                        if (canClearCurrentPage) {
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
                    val layoutDirection = LocalLayoutDirection.current
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = padding.calculateTopPadding()),
                    ) {
                        LocalFavoriteCategoryRow(
                            selected = localCategory,
                            feedCount = localFavorites.size,
                            replyCount = favoriteReplies.size,
                            onSelect = { localCategory = it },
                            modifier = Modifier.padding(
                                start = padding.calculateLeftPadding(layoutDirection) + 12.dp,
                                end = padding.calculateRightPadding(layoutDirection) + 12.dp,
                                top = 8.dp,
                                bottom = 4.dp,
                            ),
                        )
                        when (localCategory) {
                            LocalFavoriteCategory.FEEDS -> {
                                if (localFavorites.isEmpty()) {
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .padding(bottom = padding.calculateBottomPadding()),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        LoadingCard(state = LoadingState.Empty)
                                    }
                                } else {
                                    AdaptiveCardColumn(
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                        contentPadding = PaddingValues(
                                            start = padding.calculateLeftPadding(layoutDirection) + 10.dp,
                                            top = 6.dp,
                                            end = padding.calculateRightPadding(layoutDirection) + 10.dp,
                                            bottom = padding.calculateBottomPadding() + 10.dp,
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        items(localFavorites, key = { it.id }) { favorite ->
                                            HistoryCard(
                                                data = favorite,
                                                onViewUser = onViewUser,
                                                onReport = onReport,
                                                onDelete = localViewModel::delete,
                                                onBlockUser = localViewModel::blockUser,
                                                onOpenLink = onOpenLink,
                                                onViewFeed = onViewFeed,
                                                onCopyText = onCopyText,
                                            )
                                        }
                                    }
                                }
                            }

                            LocalFavoriteCategory.REPLIES -> {
                                if (favoriteReplies.isEmpty()) {
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .padding(bottom = padding.calculateBottomPadding()),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        LoadingCard(state = LoadingState.Empty)
                                    }
                                } else {
                                    AdaptiveCardColumn(
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                        contentPadding = PaddingValues(
                                            start = padding.calculateLeftPadding(layoutDirection) + 10.dp,
                                            top = 6.dp,
                                            end = padding.calculateRightPadding(layoutDirection) + 10.dp,
                                            bottom = padding.calculateBottomPadding() + 10.dp,
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        items(favoriteReplies, key = { it.id }) { reply ->
                                            FavoriteReplyCard(
                                                data = reply,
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
        when (localCategory) {
            LocalFavoriteCategory.FEEDS -> HistoryClearDialog(
                type = HistoryType.FAV,
                onDismiss = { showClearDialog = false },
                onClear = localViewModel::clearAll,
            )

            LocalFavoriteCategory.REPLIES -> HistoryClearDialog(
                type = HistoryType.FAV,
                titleRes = R.string.reply_favorites_clear_title,
                summaryRes = R.string.reply_favorites_clear_summary,
                onDismiss = { showClearDialog = false },
                onClear = localViewModel::clearAllFavoriteReplies,
            )
        }
    }
}

@Composable
private fun LocalFavoriteCategoryRow(
    selected: LocalFavoriteCategory,
    feedCount: Int,
    replyCount: Int,
    onSelect: (LocalFavoriteCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = listOf(
        Triple(LocalFavoriteCategory.FEEDS, stringResource(R.string.label_feed), feedCount),
        Triple(LocalFavoriteCategory.REPLIES, stringResource(R.string.label_comment), replyCount),
    )
    Row(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        entries.forEach { (category, label, count) ->
            val isSelected = selected == category
            val displayText = if (count > 0) "$label $count" else label
            Box(
                modifier = Modifier
                    .squircleSurface(
                        if (isSelected) MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)
                        else MiuixTheme.colorScheme.surfaceContainer,
                        12.dp,
                    )
                    .selectable(
                        selected = isSelected,
                        role = Role.Tab,
                        interactionSource = null,
                        indication = SinkFeedback(),
                        onClick = rememberHapticClick {
                            if (!isSelected) onSelect(category)
                        },
                    )
                    .sizeIn(minWidth = 64.dp, minHeight = 36.dp)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("local_favorite_category_${category.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = displayText,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) MiuixTheme.colorScheme.primary
                    else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                )
            }
        }
    }
}
