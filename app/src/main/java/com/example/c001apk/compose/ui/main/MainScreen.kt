package com.example.c001apk.compose.ui.main

import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import com.example.c001apk.compose.logic.follow.RelationshipList
import com.example.c001apk.compose.logic.model.BottomBarStyle
import com.example.c001apk.compose.logic.model.MainNavigationOrder
import com.example.c001apk.compose.logic.model.UpdateCheckItem
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.MiuixNavigationScaffold
import com.example.c001apk.compose.ui.component.WindowWidthSizeClass
import com.example.c001apk.compose.ui.home.FollowScreen
import com.example.c001apk.compose.ui.home.HomeScreen
import com.example.c001apk.compose.ui.message.MessageScreen
import com.example.c001apk.compose.util.ReportType
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.springAnimateToPage

/** Created by bggRGjQaUbCoE on 2024/5/30 */
@Composable
internal fun MainScreen(
    pageState: MainPageState,
    onSelect: (Int) -> Unit,
    badge: Int,
    onBadgeChanged: (Int) -> Unit,
    onSettingsClick: () -> Unit,
    onAccountsClick: () -> Unit,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onSearch: () -> Unit,
    onSearchUsers: (String?, RelationshipList) -> Unit,
    onBottomSearch: () -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onViewApp: (String) -> Unit,
    onLogin: () -> Unit,
    onCheckUpdate: (List<UpdateCheckItem>) -> Unit,
    onViewFFFList: (String?, String) -> Unit,
    onReport: (String, ReportType) -> Unit,
    onViewNotice: (String) -> Unit,
    onViewHistory: (String) -> Unit,
    widthSizeClass: WindowWidthSizeClass,
) {

    val preferences = LocalUserPreferences.current
    val order = preferences.mainNavigationOrder
    val wide = widthSizeClass != WindowWidthSizeClass.Compact
    val hasBottomSearch = !wide && when (preferences.effectiveBottomBarStyle) {
        BottomBarStyle.OS4, BottomBarStyle.LiquidGlass -> true
        BottomBarStyle.Classic, BottomBarStyle.Floating -> false
    }
    val selectedPageId = pageState.selectedIndex
    val selectedPosition = order.indexOf(selectedPageId)
    val savableStateHolder = rememberSaveableStateHolder()
    val bottomSearchProgress = LocalBottomSearchProgress.current

    MiuixNavigationScaffold(
        items = mainNavigationItems(selectedPageId, order),
        selectedIndex = selectedPosition,
        wide = wide,
        unreadCount = badge,
        onSelect = { position -> onSelect(order[position]) },
        showRail = false,
        badgeIndex = order.indexOf(MainNavigationOrder.PROFILE),
        onSearch = onBottomSearch.takeIf { hasBottomSearch },
        contentModifier = Modifier.bottomSearchContent(bottomSearchProgress),
        bottomBarModifier = Modifier.bottomSearchBar(bottomSearchProgress),
    ) { mainPadding ->
        MainSectionPager(pageState, onSelect) { pageId ->
            savableStateHolder.SaveableStateProvider(
                key = mainPageRouter(pageId).name,
                content = {
                    when (pageId) {
                        MainNavigationOrder.HOME ->
                            HomeScreen(
                                bottomPadding = mainPadding.calculateBottomPadding(),
                                refreshState = pageState.homeRefreshing,
                                onHomeTabSettled = pageState::onHomeTabSettled,
                                onRefresh = {
                                    pageState.homeRefreshing = true
                                },
                                resetRefreshState = {
                                    pageState.homeRefreshing = false
                                },
                                onViewUser = onViewUser,
                                onViewFeed = onViewFeed,
                                onSearch = onSearch,
                                showSearchAction = !hasBottomSearch,
                                onOpenLink = onOpenLink,
                                onCopyText = onCopyText,
                                onViewApp = onViewApp,
                                onCheckUpdate = onCheckUpdate,
                                onReport = onReport,
                            )

                        MainNavigationOrder.FOLLOW ->
                            FollowScreen(
                                onSearchUsers = onSearchUsers,
                                bottomPadding = mainPadding.calculateBottomPadding(),
                                refreshState = pageState.followRefreshing,
                                resetRefreshState = { pageState.followRefreshing = false },
                                onLogin = onLogin,
                                onViewUser = onViewUser,
                                onViewFeed = onViewFeed,
                                onOpenLink = onOpenLink,
                                onCopyText = onCopyText,
                                onReport = onReport,
                            )

                        MainNavigationOrder.PROFILE ->
                            MessageScreen(
                                onBadgeChanged = onBadgeChanged,
                                onSettingsClick = onSettingsClick,
                                onAccountsClick = onAccountsClick,
                                bottomPadding = mainPadding.calculateBottomPadding(),
                                onLogin = onLogin,
                                onViewUser = onViewUser,
                                onViewFFFList = onViewFFFList,
                                onViewNotice = onViewNotice,
                                onViewHistory = onViewHistory,
                            )
                    }
                },
            )
        }
    }

}

private val swipePages = listOf(MainNavigationOrder.FOLLOW, MainNavigationOrder.HOME)
private val mainPages = swipePages + MainNavigationOrder.PROFILE

@Composable
internal fun MainSectionPager(
    pageState: MainPageState,
    onSelect: (Int) -> Unit,
    content: @Composable (pageId: Int) -> Unit,
) {
    val selectedPageId = pageState.selectedIndex
    val target = mainPages.indexOf(selectedPageId)
    val currentOnSelect by rememberUpdatedState(onSelect)
    var swipeOrigin by remember { mutableStateOf<Int?>(null) }
    val isSwipeReady = swipeOrigin == selectedPageId
    // 底栏排序只影响按钮位置。点击切页时保留“我的”，开放横滑前将它移出可滑范围。
    val pager = rememberPagerState(initialPage = target) {
        if (isSwipeReady) swipePages.size else mainPages.size
    }
    LaunchedEffect(selectedPageId) {
        swipeOrigin = null
        if (pager.currentPage != target || pager.currentPageOffsetFraction != 0f) {
            pager.springAnimateToPage(target)
        }
        if (selectedPageId == MainNavigationOrder.PROFILE) return@LaunchedEffect
        swipeOrigin = selectedPageId

        // 分类在边界交给父级的剩余位移也会改变当前页，等原生吸附完成再同步选中项。
        val destination = snapshotFlow {
            pager.settledPage.takeIf { !pager.isScrollInProgress && pager.currentPageOffsetFraction == 0f }
        }.filterNotNull().first { it != target }
        if (pageState.selectedIndex == selectedPageId) currentOnSelect(mainPages[destination])
    }

    val canSwipe = isSwipeReady && pageState.canSwipeBetweenFeeds
    val flingBehavior = PagerDefaults.flingBehavior(
        state = pager,
        snapAnimationSpec = PagerNavigationSpringSpec,
        snapPositionalThreshold = 0.2f,
    )
    HorizontalPager(
        state = pager,
        modifier = Modifier.fillMaxSize(),
        key = { mainPageRouter(mainPages[it]).name },
        userScrollEnabled = canSwipe,
        flingBehavior = flingBehavior,
        pageNestedScrollConnection = rememberMainSectionScrollConnection(pager, flingBehavior, canSwipe),
    ) { page ->
        content(mainPages[page])
    }
}

@Composable
private fun rememberMainSectionScrollConnection(
    pager: PagerState,
    flingBehavior: FlingBehavior,
    enabled: Boolean,
): NestedScrollConnection {
    val native = PagerDefaults.pageNestedScrollConnection(pager, Orientation.Horizontal)
    if (!enabled) return native

    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return remember(pager, native, flingBehavior, isRtl) {
        object : NestedScrollConnection by native {
            // 分类在边界仍会消耗松手速度。仅当主页面已接收剩余位移时，才优先用该速度吸附。
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (available.x == 0f || pager.currentPageOffsetFraction == 0f || pager.isScrollInProgress) {
                    return native.onPreFling(available)
                }
                val velocity = if (isRtl) available.x else -available.x
                pager.scroll {
                    with(flingBehavior) { performFling(velocity) }
                }
                return Velocity(available.x, 0f)
            }
        }
    }
}
