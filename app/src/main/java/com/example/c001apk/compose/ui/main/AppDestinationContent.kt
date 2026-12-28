package com.example.c001apk.compose.ui.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.c001apk.compose.constant.Constants.URL_LOGIN
import com.example.c001apk.compose.logic.follow.LocalFollowTargetType
import com.example.c001apk.compose.logic.follow.RelationshipList
import com.example.c001apk.compose.ui.app.AppScreen
import com.example.c001apk.compose.ui.appupdate.ApkDownloadsScreen
import com.example.c001apk.compose.ui.appupdate.AppUpdateScreen
import com.example.c001apk.compose.ui.blacklist.BlackListScreen
import com.example.c001apk.compose.ui.carousel.CarouselScreen
import com.example.c001apk.compose.ui.chat.ChatScreen
import com.example.c001apk.compose.ui.collection.CollectionScreen
import com.example.c001apk.compose.ui.component.WindowWidthSizeClass
import com.example.c001apk.compose.ui.component.TopBarScrollPage
import com.example.c001apk.compose.ui.coolpic.CoolPicScreen
import com.example.c001apk.compose.ui.dyh.DyhScreen
import com.example.c001apk.compose.ui.event.EventScreen
import com.example.c001apk.compose.ui.feed.FeedHistoryScreen
import com.example.c001apk.compose.ui.feed.FeedScreen
import com.example.c001apk.compose.ui.ffflist.FFFListScreen
import com.example.c001apk.compose.ui.ffflist.FFFListType
import com.example.c001apk.compose.ui.ffflist.RelationshipSearchScreen
import com.example.c001apk.compose.ui.history.HistoryScreen
import com.example.c001apk.compose.ui.history.HistoryType
import com.example.c001apk.compose.ui.history.MyCollectionsScreen
import com.example.c001apk.compose.ui.home.HomeTabEditorScreen
import com.example.c001apk.compose.ui.login.LoginScreen
import com.example.c001apk.compose.ui.notification.NoticeScreen
import com.example.c001apk.compose.ui.others.CopyTextScreen
import com.example.c001apk.compose.ui.search.SearchResultScreen
import com.example.c001apk.compose.ui.search.SearchScreen
import com.example.c001apk.compose.ui.settings.AboutScreen
import com.example.c001apk.compose.ui.settings.LicenseScreen
import com.example.c001apk.compose.ui.settings.McpScreen
import com.example.c001apk.compose.ui.settings.ParamsScreen
import com.example.c001apk.compose.ui.settings.SettingsScreen
import com.example.c001apk.compose.ui.topic.TopicScreen
import com.example.c001apk.compose.ui.user.UserScreen
import com.example.c001apk.compose.ui.webview.WebViewScreen
import com.example.c001apk.compose.util.CookieUtil
import com.example.c001apk.compose.util.CoolapkLinkTarget
import com.example.c001apk.compose.util.ReportType
import com.example.c001apk.compose.util.openInBrowser
import kotlin.math.max
import kotlin.math.min

@Composable
internal fun AppDestinationContent(
    route: AppDestination,
    entryId: String,
    navigator: AppNavigator,
    mainPageState: MainPageState,
    onMainPageSelected: (Int) -> Unit,
    badge: Int,
    onBadgeChanged: (Int) -> Unit,
    widthSizeClass: WindowWidthSizeClass,
    onViewFeed: (String, Boolean) -> Unit,
    openLink: (String, String?) -> CoolapkLinkTarget,
    onReport: (String, ReportType) -> Unit,
) {
    val context = LocalContext.current
    val onOpenLink: (String, String?) -> Unit = { url, title -> openLink(url, title) }
    val onSearchUsers: (String?, RelationshipList) -> Unit = { uid, list ->
        navigator.navigate(AppDestination.RelationshipSearch(uid, list))
    }
    when (route) {
        AppDestination.Main -> {
            MainScreen(
                pageState = mainPageState,
                onSelect = onMainPageSelected,
                badge = badge,
                onBadgeChanged = onBadgeChanged,
                widthSizeClass = widthSizeClass,
                onSettingsClick = { navigator.navigate(AppDestination.Settings()) },
                onAccountsClick = { navigator.navigate(AppDestination.Accounts) },
                onViewUser = navigator::navigateToUser,
                onViewFeed = onViewFeed,
                onSearch = {
                    navigator.navigateToSearch(null, null, null)
                },
                onSearchUsers = onSearchUsers,
                onBottomSearch = {
                    navigator.navigate(AppDestination.Search(null, null, null, isFromBottomBar = true))
                },
                onOpenLink = onOpenLink,
                onCopyText = navigator::navigateToCopyText,
                onViewApp = navigator::navigateToApp,
                onLogin = {
                    navigator.navigate(AppDestination.Login)
                },
                onCheckUpdate = { data ->
                    navigator.navigate(AppDestination.Updates(data.toList()))
                },
                onViewFFFList = { viewUid, viewType ->
                    navigator.navigateToFFFList(viewUid, viewType, null, null)
                },
                onReport = onReport,
                onViewNotice = navigator::navigateToNotice,
                onViewHistory = navigator::navigateToHistory,
            )
        }

        is AppDestination.Settings -> {
            // Restore old saved account-category routes directly into account management.
            if (route.section == "Accounts") {
                com.example.c001apk.compose.ui.accounts.AccountsScreen(
                    onBack = { navigator.popBackStack() },
                    onLogin = { navigator.navigate(AppDestination.Login) },
                )
            } else SettingsScreen(
                section = route.section,
                onSectionClick = { section ->
                    navigator.navigate(AppDestination.Settings(section))
                },
                onBackClick = { navigator.popBackStack() },
                onAccountsClick = { navigator.navigate(AppDestination.Accounts) },
                onLocalFollowsClick = { navigator.navigate(AppDestination.LocalFollows) },
                onContentFilters = { navigator.navigate(AppDestination.ContentFilters) },
                onHomeTabsClick = { navigator.navigate(AppDestination.TabEditor) },
                onNavigationOrderClick = { navigator.navigate(AppDestination.NavigationOrder) },
                onParamsClick = { navigator.navigate(AppDestination.Params) },
                onMcpClick = { navigator.navigate(AppDestination.McpServer) },
                onDeviceImport = { navigator.navigate(AppDestination.DeviceImport) },
                onAboutClick = { navigator.navigate(AppDestination.About) },
                onViewBlackList = navigator::navigateToBlackList,
            )
        }

        AppDestination.ContentFilters -> com.example.c001apk.compose.ui.contentfilter.ContentFilterScreen(
            onBack = { navigator.popBackStack() },
            onEdit = { navigator.navigate(AppDestination.ContentRule(it)) },
            onRemoteRules = { navigator.navigate(AppDestination.TwilightRules) },
        )
        AppDestination.TwilightRules -> com.example.c001apk.compose.ui.contentfilter.TwilightRulesScreen { navigator.popBackStack() }
        is AppDestination.ContentRule -> com.example.c001apk.compose.ui.contentfilter.ContentRuleScreen(route.id) { navigator.popBackStack() }

        AppDestination.LocalFollows -> {
            com.example.c001apk.compose.ui.follow.LocalFollowListScreen(
                onBack = { navigator.popBackStack() },
                onUser = navigator::navigateToUser,
                onSearch = { onSearchUsers(null, RelationshipList.LOCAL) },
                onTarget = { target ->
                    when (target.type) {
                        LocalFollowTargetType.TOPIC -> navigator.navigateToTopic(tag = target.title, id = null)
                        LocalFollowTargetType.PRODUCT -> navigator.navigateToTopic(tag = null, id = target.id)
                    }
                },
            )
        }

        AppDestination.Accounts -> {
            com.example.c001apk.compose.ui.accounts.AccountsScreen(
                onBack = { navigator.popBackStack() },
                onLogin = { navigator.navigate(AppDestination.Login) },
            )
        }

        AppDestination.TabEditor -> {
            HomeTabEditorScreen(onBackClick = { navigator.popBackStack() })
        }

        AppDestination.NavigationOrder -> {
            com.example.c001apk.compose.ui.settings.NavigationBarOrderScreen(
                onBackClick = { navigator.popBackStack() },
            )
        }

        AppDestination.DeviceImport -> {
            com.example.c001apk.compose.ui.settings.OfficialDeviceIdentityScreen(
                onBack = { navigator.popBackStack() },
            )
        }

        AppDestination.Params -> {
            ParamsScreen(
                onBackClick = navigator::popBackStack,
            )
        }

        AppDestination.McpServer -> {
            McpScreen(
                onBackClick = navigator::popBackStack,
            )
        }

        AppDestination.About -> {
            AboutScreen(
                onViewDownloads = { navigator.navigate(AppDestination.ApkDownloads) },
                onBackClick = navigator::popBackStack,
                onLicenseClick = {
                    navigator.navigate(AppDestination.License)
                },
            )
        }

        AppDestination.License -> {
            LicenseScreen(
                onBackClick = navigator::popBackStack,
            )
        }

        is AppDestination.Feed -> {
            val id = route.id
            val isViewReply = route.isViewReply
            FeedScreen(
                onBackClick = navigator::popBackStack,
                id = id,
                isViewReply = isViewReply,
                targetReplyId = route.replyId,
                onViewEditHistory = { navigator.navigate(AppDestination.FeedHistory(id)) },
                onViewUser = navigator::navigateToUser,
                onViewFeed = onViewFeed,
                openLink = openLink,
                onCopyText = navigator::navigateToCopyText,
                onReport = onReport,
            )
        }

        is AppDestination.FeedHistory -> FeedHistoryScreen(
            route = route,
            onBackClick = navigator::popBackStack,
            onViewVersion = { revision -> navigator.navigate(route.copy(revisionId = revision)) },
            onOpenLink = onOpenLink,
            onCopyText = navigator::navigateToCopyText,
        )

        is AppDestination.User -> {
            val uid = route.uid
            UserScreen(
                uid = uid,
                onBackClick = navigator::popBackStack,
                onViewUser = navigator::navigateToUser,
                onViewFeed = onViewFeed,
                onOpenLink = onOpenLink,
                onCopyText = navigator::navigateToCopyText,
                onSearch = { title, pageType, pageParam ->
                    navigator.navigateToSearch(title, pageType, pageParam)
                },
                onViewFFFList = { viewUid, viewType ->
                    navigator.navigateToFFFList(viewUid, viewType, null, null)
                },
                onReport = onReport,
                onPMUser = { viewUid, viewUsername ->
                    navigator.navigateToChat(
                        "${
                            min(
                                viewUid.toLongOrNull() ?: 0,
                                CookieUtil.uid.toLongOrNull() ?: 0,
                            )
                        }_${
                            max(
                                viewUid.toLongOrNull() ?: 0,
                                CookieUtil.uid.toLongOrNull() ?: 0,
                            )
                        }",
                        viewUid,
                        viewUsername,
                    )
                },
            )
        }

        is AppDestination.Search -> {
            val title = route.title
            val pageType = route.pageType
            val pageParam = route.pageParam
            TopBarScrollPage(active = false) {
                SearchScreen(
                    query = route.query,
                    onQueryChange = { navigator.updateSearchInput(entryId, it) },
                    onBackClick = navigator::popBackStack,
                    title = title,
                    pageType = pageType,
                    onSearch = { keyword, initialTab ->
                        navigator.navigateToSearchResult(keyword, title, pageType, pageParam, initialTab)
                    },
                )
            }
        }

        is AppDestination.SearchResult -> {
            var initialPage by rememberSaveable(route.initialTab) { mutableIntStateOf(route.initialTab) }
            val keyword = route.keyword
            val title = route.title
            val pageType = route.pageType
            val pageParam = route.pageParam
            TopBarScrollPage(active = false) {
                SearchResultScreen(
                    onQueryChange = { navigator.updateSearchInput(entryId, it) },
                    onBackClick = navigator::popBackStack,
                    keyword = keyword,
                    title = title,
                    pageType = pageType,
                    pageParam = pageParam,
                    onViewUser = navigator::navigateToUser,
                    onViewFeed = onViewFeed,
                    onOpenLink = onOpenLink,
                    onCopyText = navigator::navigateToCopyText,
                    initialPage = initialPage,
                    updateInitPage = { index ->
                        initialPage = index
                    },
                    onReport = onReport,
                )
            }
        }

        is AppDestination.CopyText -> {
            val text = route.text.orEmpty()
            CopyTextScreen(text = text)
        }

        is AppDestination.Topic -> {
            val tag = route.tag
            val id = route.id
            TopicScreen(
                onBackClick = navigator::popBackStack,
                tag = tag,
                id = id,
                onViewUser = navigator::navigateToUser,
                onViewFeed = onViewFeed,
                onOpenLink = onOpenLink,
                onCopyText = navigator::navigateToCopyText,
                onSearch = { title, pageType, pageParam ->
                    navigator.navigateToSearch(title, pageType, pageParam)
                },
                onReport = onReport,
            )
        }

        is AppDestination.WebView -> {
            val url = route.url
            val isLogin = route.isLogin
            WebViewScreen(
                onBackClick = {
                    if (navigator.currentDestination == route) {
                        navigator.popBackStack()
                    }
                },
                url = url,
                isLogin = isLogin,
            )
        }

        is AppDestination.App -> {
            val packageName = route.packageName
            AppScreen(
                onViewDownloads = { navigator.navigate(AppDestination.ApkDownloads) },
                onBackClick = navigator::popBackStack,
                packageName = packageName,
                onViewUser = navigator::navigateToUser,
                onViewFeed = onViewFeed,
                onOpenLink = onOpenLink,
                onCopyText = navigator::navigateToCopyText,
                onSearch = { title, pageType, pageParam ->
                    navigator.navigateToSearch(title, pageType, pageParam)
                },
                onReport = onReport,
            )
        }

        AppDestination.Login -> {
            LoginScreen(
                onBackClick = {
                    if (navigator.currentDestination == AppDestination.Login) {
                        navigator.popBackStack()
                    }
                },
                onWebLogin = {
                    navigator.navigateToWebView(url = URL_LOGIN, isLogin = true)
                },
            )
        }

        is AppDestination.Carousel -> {
            val url = route.url
            val title = route.title
            CarouselScreen(
                onBackClick = navigator::popBackStack,
                url = url,
                title = title,
                onViewUser = navigator::navigateToUser,
                onViewFeed = onViewFeed,
                onOpenLink = onOpenLink,
                onCopyText = navigator::navigateToCopyText,
                onReport = onReport,
            )
        }

        is AppDestination.Event -> {
            val id = route.id
            EventScreen(
                id = id,
                onBackClick = navigator::popBackStack,
                onViewUser = navigator::navigateToUser,
                onOpenTab = onOpenLink,
                onRegister = context::openInBrowser,
            )
        }

        AppDestination.ApkDownloads -> ApkDownloadsScreen(onBackClick = navigator::popBackStack)

        is AppDestination.Updates -> {
            val data = route.items
            AppUpdateScreen(
                onViewDownloads = { navigator.navigate(AppDestination.ApkDownloads) },
                onBackClick = navigator::popBackStack,
                data = data,
                onViewApp = navigator::navigateToApp,
            )
        }

        is AppDestination.RelationshipSearch -> RelationshipSearchScreen(
            list = route.list,
            ownerUid = route.uid,
            onBack = navigator::popBackStack,
            onViewUser = navigator::navigateToUser,
        )

        is AppDestination.FFFList -> {
            val uid = route.uid
            val type = route.type
            val id = route.id
            val title = route.title
            FFFListScreen(
                onSearchUsers = onSearchUsers,
                onBackClick = navigator::popBackStack,
                id = id,
                title = title,
                uid = uid,
                type = type,
                onViewUser = navigator::navigateToUser,
                onViewFeed = onViewFeed,
                onOpenLink = onOpenLink,
                onCopyText = navigator::navigateToCopyText,
                onReport = onReport,
                onViewFFFList = navigator::navigateToFFFList,
            )
        }

        is AppDestination.Dyh -> {
            val id = route.id
            val title = route.title
            DyhScreen(
                onBackClick = navigator::popBackStack,
                id = id,
                title = title,
                onViewUser = navigator::navigateToUser,
                onViewFeed = onViewFeed,
                onOpenLink = onOpenLink,
                onCopyText = navigator::navigateToCopyText,
                onReport = onReport,
            )
        }

        is AppDestination.CoolPic -> {
            val title = route.title
            CoolPicScreen(
                onBackClick = navigator::popBackStack,
                title = title,
                onViewUser = navigator::navigateToUser,
                onViewFeed = onViewFeed,
                onOpenLink = onOpenLink,
                onCopyText = navigator::navigateToCopyText,
                onReport = onReport,
            )
        }

        is AppDestination.Notice -> {
            val type = route.type
            NoticeScreen(
                onBackClick = navigator::popBackStack,
                type = type,
                onViewUser = navigator::navigateToUser,
                onViewFeed = onViewFeed,
                onOpenLink = onOpenLink,
                onCopyText = navigator::navigateToCopyText,
                onReport = onReport,
                onViewChat = navigator::navigateToChat,
            )
        }

        is AppDestination.BlackList -> {
            val type = route.type
            BlackListScreen(
                onBackClick = navigator::popBackStack,
                type = type,
                onViewUser = navigator::navigateToUser,
                onViewTopic = { tag ->
                    navigator.navigateToTopic(tag, null)
                },
            )
        }

        is AppDestination.History -> {
            when (HistoryType.valueOf(route.type)) {
                HistoryType.FAV -> MyCollectionsScreen(
                    onBack = navigator::popBackStack,
                    onLogin = { navigator.navigate(AppDestination.Login) },
                    onViewUser = navigator::navigateToUser,
                    onViewFeed = onViewFeed,
                    onViewReply = { feedId, replyId ->
                        navigator.navigateToFeed(feedId, isViewReply = true, replyId = replyId)
                    },
                    onOpenLink = onOpenLink,
                    onCopyText = navigator::navigateToCopyText,
                    onReport = onReport,
                    onViewFFFList = navigator::navigateToFFFList,
                )

                HistoryType.HISTORY -> HistoryScreen(
                    onBackClick = navigator::popBackStack,
                    onViewUser = navigator::navigateToUser,
                    onReport = onReport,
                    onOpenLink = onOpenLink,
                    onViewFeed = onViewFeed,
                    onCopyText = navigator::navigateToCopyText,
                )
            }
        }

        is AppDestination.Chat -> {
            val ukey = route.ukey
            val uid = route.uid
            val username = route.username
            ChatScreen(
                onBackClick = navigator::popBackStack,
                ukey = ukey,
                uid = uid,
                username = username,
                onViewUser = navigator::navigateToUser,
                onReport = onReport,
                onOpenLink = onOpenLink,
            )
        }

        is AppDestination.Collection -> {
            val id = route.id
            CollectionScreen(
                onBackClick = navigator::popBackStack,
                id = id,
                onViewUser = navigator::navigateToUser,
                onViewFeed = onViewFeed,
                onOpenLink = onOpenLink,
                onCopyText = navigator::navigateToCopyText,
                onReport = onReport,
            )
        }
        AppDestination.DetailPlaceholder -> Unit
    }
}
