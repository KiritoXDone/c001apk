package com.example.c001apk.compose.ui.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.MiuixCascadingMenu
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.MiuixPagerTabRow
import com.example.c001apk.compose.ui.component.MiuixScaffold as Scaffold
import com.example.c001apk.compose.ui.component.MiuixSearchCircleButton
import com.example.c001apk.compose.util.ReportType
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Created by bggRGjQaUbCoE on 2024/6/9 */
enum class SearchType {
    FEED,
    APP,
    GAME,
    PRODUCT,
    USER,
    TOPIC,
}

enum class SearchFeedType {
    ALL,
    FEED,
    ARTICLE,
    COOLPIC,
    COMMENT,
    RATING,
    ANSWER,
    QUESTION,
    VOTE,
}

enum class SearchOrderType(val title: String, val sort: String, val isStrict: Boolean = false) {
    COMPREHENSIVE("综合", "none"),
    DATELINE("实时", "dateline"),
    HOT("热度", "hot"),
    REPLY("回复", "reply"),
    EXACT("精确", "none", isStrict = true),
}

internal fun searchTypeTitleRes(type: SearchType): Int = when (type) {
    SearchType.FEED -> R.string.label_feed
    SearchType.APP -> R.string.label_app
    SearchType.GAME -> R.string.label_game
    SearchType.PRODUCT -> R.string.label_device
    SearchType.USER -> R.string.label_user
    SearchType.TOPIC -> R.string.label_topic
}

internal fun searchFeedTitleRes(type: SearchFeedType): Int = when (type) {
    SearchFeedType.ALL -> R.string.label_all
    SearchFeedType.FEED -> R.string.label_feed
    SearchFeedType.ARTICLE -> R.string.label_article
    SearchFeedType.COOLPIC -> R.string.label_coolpic
    SearchFeedType.COMMENT -> R.string.label_comment
    SearchFeedType.RATING -> R.string.label_rating
    SearchFeedType.ANSWER -> R.string.label_answer
    SearchFeedType.QUESTION -> R.string.label_question
    SearchFeedType.VOTE -> R.string.label_vote
}

internal fun searchOrderTitleRes(type: SearchOrderType): Int = when (type) {
    SearchOrderType.COMPREHENSIVE -> R.string.search_order_comprehensive
    SearchOrderType.DATELINE -> R.string.search_order_dateline
    SearchOrderType.HOT -> R.string.search_order_hot
    SearchOrderType.REPLY -> R.string.search_order_reply
    SearchOrderType.EXACT -> R.string.search_order_exact
}

@Composable
fun SearchResultScreen(
    onBackClick: () -> Unit,
    onQueryChange: (String) -> Unit,
    keyword: String,
    title: String?,
    pageType: String?,
    pageParam: String?,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    initialPage: Int = 0,
    updateInitPage: (Int) -> Unit,
    onReport: (String, ReportType) -> Unit,
) {
    var query by rememberSaveable(keyword) { mutableStateOf(keyword) }
    var submittedKeyword by rememberSaveable(keyword) { mutableStateOf(keyword) }
    val searchViewModel = hiltViewModel<SearchViewModel>()
    val tabList = SearchType.entries
    val isGlobalSearch = pageType.isNullOrEmpty()
    val safeInitialPage = if (isGlobalSearch) initialPage.coerceIn(tabList.indices) else 0
    val pagerState =
        rememberPagerState(
            initialPage = safeInitialPage,
            pageCount = { if (isGlobalSearch) tabList.size else 1 },
        )
    var refreshState by remember { mutableStateOf(false) }
    var feedType by rememberSaveable { mutableStateOf(SearchFeedType.ALL) }
    val defaultOrder = LocalUserPreferences.current.defaultSearchOrder
    val defaultOrderType = remember(defaultOrder) {
        SearchOrderType.entries.firstOrNull { it.name == defaultOrder } ?: SearchOrderType.COMPREHENSIVE
    }
    var orderType by rememberSaveable { mutableStateOf(defaultOrderType) }
    val hasActiveFilter = feedType != SearchFeedType.ALL || orderType != defaultOrderType
    val scopeMeta = remember(pageType) { if (isGlobalSearch) null else resolveSearchScopeMeta(pageType) }
    val subtitle = searchScopeSubtitle(pageType, title)
    val topBarScrollBehavior = MiuixScrollBehavior()
    val scrollModifier = Modifier.nestedScroll(topBarScrollBehavior.nestedScrollConnection)
    val filterMenu = DropdownEntry(
        items = listOf(
            DropdownItem(
                text = stringResource(R.string.search_type),
                children = SearchFeedType.entries.map { feed ->
                    DropdownItem(
                        text = stringResource(searchFeedTitleRes(feed)),
                        selected = feedType == feed,
                        onClick = { feedType = feed },
                    )
                },
            ),
            DropdownItem(
                text = stringResource(R.string.menu_sort),
                children = SearchOrderType.entries.map { order ->
                    DropdownItem(
                        text = stringResource(searchOrderTitleRes(order)),
                        selected = orderType == order,
                        onClick = { orderType = order },
                    )
                },
            ),
        ),
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            SearchResultHeader(
                query = query,
                onQueryChange = {
                    query = it
                    onQueryChange(it)
                },
                onSearch = { value ->
                    query = value
                    onQueryChange(value)
                    refreshState = value == submittedKeyword
                    submittedKeyword = value
                    searchViewModel.saveHistory(value)
                },
                onBackClick = onBackClick,
                subtitle = subtitle,
                scopeIcon = scopeMeta?.icon,
                headerTitle = stringResource(R.string.search_hint),
                scrollBehavior = topBarScrollBehavior,
                actions = {
                    AnimatedContent(
                        targetState = pagerState.currentPage == 0,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "searchResultAction",
                    ) { isFeedTab ->
                        if (isFeedTab) {
                            MiuixCascadingMenu(
                                entries = listOf(filterMenu),
                                useSearchCircleButton = true,
                            ) {
                                Icon(
                                    imageVector = MiuixIconVectors.filter,
                                    contentDescription = stringResource(R.string.search_filter),
                                    modifier = Modifier.size(20.dp),
                                    tint = if (hasActiveFilter) {
                                        MiuixTheme.colorScheme.primary
                                    } else {
                                        MiuixTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        } else {
                            MiuixSearchCircleButton(onClick = onBackClick) {
                                Icon(
                                    imageVector = MiuixIconVectors.close1,
                                    contentDescription = stringResource(R.string.action_close),
                                    modifier = Modifier.size(20.dp),
                                    tint = MiuixTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                },
                bottomContent = if (isGlobalSearch) {
                    {
                        MiuixPagerTabRow(
                            tabs = tabList.map { stringResource(searchTypeTitleRes(it)) },
                            pagerState = pagerState,
                            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 6.dp),
                            onReselect = { refreshState = true },
                        )
                    }
                } else null,
            )
        },
    ) { paddingValues ->
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { index ->
            key(submittedKeyword) {
                SearchContentScreen(
                    searchType = tabList[index],
                    keyword = submittedKeyword,
                    pageType = pageType,
                    pageParam = pageParam,
                    refreshState = refreshState,
                    resetRefreshState = { refreshState = false },
                    feedType = feedType,
                    orderType = orderType,
                    paddingValues = paddingValues,
                    onViewUser = onViewUser,
                    onViewFeed = onViewFeed,
                    onOpenLink = onOpenLink,
                    onCopyText = onCopyText,
                    updateInitPage = { updateInitPage(pagerState.currentPage) },
                    onReport = onReport,
                    listModifier = scrollModifier,
                )
            }
        }
    }
}
