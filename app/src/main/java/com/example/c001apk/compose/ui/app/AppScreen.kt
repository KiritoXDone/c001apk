package com.example.c001apk.compose.ui.app

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.R
import com.example.c001apk.compose.constant.Constants.EMPTY_STRING
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.rememberCollapsingHeaderScrollConnection
import com.example.c001apk.compose.ui.component.LocalTabContentPadding
import com.example.c001apk.compose.ui.component.MiuixScaffold
import com.example.c001apk.compose.ui.component.MiuixToolbarIconButton
import com.example.c001apk.compose.ui.component.MiuixMenuBox
import com.example.c001apk.compose.ui.component.MiuixHeader as TopAppBar
import com.example.c001apk.compose.ui.component.MiuixMenu as DropdownMenu
import com.example.c001apk.compose.ui.component.MiuixMenuItem as DropdownMenuItem
import com.example.c001apk.compose.ui.component.cards.AppInfoCard
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.ui.component.rememberHapticClick
import com.example.c001apk.compose.ui.component.TopBarScrollEffect
import com.example.c001apk.compose.ui.component.TopBarScrollPage
import com.example.c001apk.compose.ui.feed.reply.ReplyActivity
import com.example.c001apk.compose.util.CookieUtil.isLogin
import com.example.c001apk.compose.util.ReportType
import com.example.c001apk.compose.util.downloadApk
import com.example.c001apk.compose.util.makeToast
import kotlinx.coroutines.launch
import me.onebone.toolbar.CollapsingToolbarScaffold
import me.onebone.toolbar.ExperimentalToolbarApi
import me.onebone.toolbar.ScrollStrategy
import me.onebone.toolbar.rememberCollapsingToolbarScaffoldState
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.PagerTabSwipeAnnouncer
import top.yukonga.miuix.kmp.utils.springAnimateToPage

/** Created by bggRGjQaUbCoE on 2024/6/10 */
@OptIn(ExperimentalToolbarApi::class)
@Composable
fun AppScreen(
    onBackClick: () -> Unit,
    packageName: String,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onSearch: (String, String, String) -> Unit,
    onReport: (String, ReportType) -> Unit,
) {

    val viewModel =
        hiltViewModel<AppViewModel, AppViewModel.ViewModelFactory>(key = packageName) { factory ->
            factory.create(packageName)
        }

    val context = LocalContext.current

    val tabList = listOf(R.string.sort_reply, R.string.sort_dateline, R.string.sort_hot).map { stringResource(it) }
    var dropdownMenuExpanded by remember { mutableStateOf(false) }
    var menuHeld by remember { mutableStateOf(false) }

    val pagerState =
        rememberPagerState(
            initialPage = 0,
            pageCount = {
                tabList.size
            },
        )
    val scope = rememberCoroutineScope()
    var refreshState by remember { mutableStateOf(false) }
    var lastTapTarget by remember(pagerState) { mutableStateOf<Int?>(null) }
    PagerTabSwipeAnnouncer(
        pagerState = pagerState,
        tabs = tabList,
        lastTapTarget = { lastTapTarget },
        onConsumeTapTarget = { lastTapTarget = null },
    )

    val state = rememberCollapsingToolbarScaffoldState()
    val headerScrollConnection = rememberCollapsingHeaderScrollConnection(state.toolbarState)

    MiuixScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                windowInsets =
                    WindowInsets.systemBars.only(WindowInsetsSides.Start + WindowInsetsSides.Top),
                navigationIcon = {
                    BackButton { onBackClick() }
                },
                title = {
                    Text(
                        modifier =
                            Modifier.graphicsLayer {
                                alpha = if (state.toolbarState.progress == 0f) 1f else 0f
                            },
                        text = viewModel.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    if (viewModel.appState is LoadingState.Success) {
                        Row(Modifier.wrapContentSize(Alignment.TopEnd)) {
                            MiuixToolbarIconButton(
                                onClick = {
                                    onSearch(viewModel.title, "apk", viewModel.id)
                                },
                            ) {
                                Icon(MiuixIconVectors.search, contentDescription = stringResource(R.string.search_app_feeds), modifier = Modifier.size(24.dp))
                            }
                            if (isLogin) {
                                MiuixToolbarIconButton(
                                    onClick = rememberHapticClick {
                                        val intent = Intent(context, ReplyActivity::class.java)
                                        intent.putExtra("type", "createFeed")
                                        intent.putExtra("targetType", "apk")
                                        intent.putExtra(
                                            "targetId",
                                            "${1000000000 + (viewModel.id.toIntOrNull() ?: 4599)}",
                                        )
                                        val animationBundle =
                                            ActivityOptionsCompat.makeCustomAnimation(
                                                context,
                                                R.anim.anim_bottom_sheet_slide_up,
                                                R.anim.anim_bottom_sheet_slide_down,
                                            ).toBundle()
                                        context.startActivity(intent, animationBundle)
                                    },
                                ) {
                                    Icon(MiuixIconVectors.edit, contentDescription = stringResource(R.string.feed_publish), modifier = Modifier.size(24.dp))
                                }
                            }
                            MiuixMenuBox {
                                MiuixToolbarIconButton(
                                    onClick = {
                                        menuHeld = true
                                        dropdownMenuExpanded = true
                                    },
                                    holdDownState = menuHeld,
                                ) {
                                    Icon(MiuixIconVectors.more, contentDescription = stringResource(R.string.update_more), modifier = Modifier.size(24.dp))
                                }
                                DropdownMenu(
                                    expanded = dropdownMenuExpanded,
                                    onDismissRequest = { dropdownMenuExpanded = false },
                                    onDismissFinished = { menuHeld = false },
                                ) {
                                    com.example.c001apk.compose.ui.component.ContentShareMenuItems(
                                        type = com.example.c001apk.compose.util.ShareType.APP,
                                        id = packageName,
                                        title =
                                            (viewModel.appState as LoadingState.Success)
                                                .response
                                                .title,
                                        dismiss = { dropdownMenuExpanded = false },
                                    )
                                    if (isLogin) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (viewModel.isFollowed) {
                                                        stringResource(id = R.string.menu_unfollow)
                                                    } else {
                                                        stringResource(id = R.string.menu_follow)
                                                    },
                                                )
                                            },
                                            onClick = {
                                                dropdownMenuExpanded = false
                                                viewModel.onGetFollowApk()
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (viewModel.isBlocked) {
                                                    stringResource(id = R.string.menu_unblock)
                                                } else {
                                                    stringResource(R.string.menu_block)
                                                },
                                            )
                                        },
                                        onClick = {
                                            dropdownMenuExpanded = false
                                            viewModel.blockApp()
                                        },
                                    )
                                }
                            }
                        }
                    }
                },
                color = Color.Transparent,
            )
        },
    ) { paddingValues ->
        val topPadding = paddingValues.calculateTopPadding()
        val topPaddingPx = with(LocalDensity.current) { topPadding.roundToPx() }
        TopBarScrollEffect { state.toolbarState.expand() }
        CollapsingToolbarScaffold(
            state = state,
            scrollStrategy = ScrollStrategy.ExitUntilCollapsed,
            modifier = Modifier.fillMaxSize(),
            toolbarModifier = Modifier.padding(top = topPadding),
            toolbar = {
                Spacer(Modifier)
                if (viewModel.appState !is LoadingState.Error) {
                    AppInfoCard(
                        modifier =
                            Modifier.parallax(0.5f)
                                .graphicsLayer {
                                    alpha = state.toolbarState.progress
                                },
                        data = (viewModel.appState as? LoadingState.Success)?.response,
                        onDownloadApk = viewModel::onGetDownloadLink,
                    )
                }
            },
        ) {
            // 用初始内容留白避让顶栏，滚动后正文可以进入顶栏的背景采样区域。
            CompositionLocalProvider(LocalTabContentPadding provides PaddingValues(top = topPadding)) {
                Column(modifier = Modifier.offset { IntOffset(0, -topPaddingPx) }.fillMaxSize()) {
                    when (viewModel.appState) {
                        LoadingState.Loading,
                        LoadingState.Empty,
                        is LoadingState.Error -> {
                            Box(modifier = Modifier.fillMaxSize().padding(top = topPadding)) {
                                LoadingCard(
                                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 10.dp),
                                    state = viewModel.appState,
                                    onClick =
                                        if (viewModel.appState is LoadingState.Loading) null
                                        else viewModel::refresh,
                                )
                            }
                        }

                        is LoadingState.Success -> {

                            if (viewModel.commentStatus == 1) {

                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.weight(1f),
                                ) { index ->
                                    TopBarScrollPage(pagerState.currentPage == index) {
                                        AppContentScreen(
                                            refreshState = refreshState,
                                            resetRefreshState = {
                                                refreshState = false
                                            },
                                            id = viewModel.id,
                                            appCommentSort =
                                                when (index) {
                                                    0 -> EMPTY_STRING
                                                    1 -> "&sort=dateline_desc"
                                                    2 -> "&sort=popular"
                                                    else -> EMPTY_STRING
                                                },
                                            appCommentTitle = tabList[index],
                                            onViewUser = onViewUser,
                                            onViewFeed = onViewFeed,
                                            onOpenLink = onOpenLink,
                                            onCopyText = onCopyText,
                                            onReport = onReport,
                                            listHeader = {
                                                AppSortOptions(
                                                    options = tabList,
                                                    selectedIndex = pagerState.currentPage,
                                                    onSelect = { selectedIndex ->
                                                        if (pagerState.currentPage == selectedIndex) {
                                                            refreshState = true
                                                        } else {
                                                            lastTapTarget = selectedIndex
                                                        }
                                                        scope.launch {
                                                            pagerState.springAnimateToPage(selectedIndex)
                                                        }
                                                    },
                                                )
                                            },
                                            listModifier = Modifier.nestedScroll(headerScrollConnection),
                                        )
                                    }
                                }
                            } else {
                                Column(Modifier.fillMaxSize().padding(top = topPadding)) {
                                    HorizontalDivider()
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Text(
                                            modifier = Modifier.padding(16.dp).align(Alignment.Center),
                                            text = viewModel.commentStatusText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val autoOpenDownloadedApk by rememberUpdatedState(LocalUserPreferences.current.autoOpenDownloadedApk)
    LaunchedEffect(viewModel) {
        viewModel.downloadRequests.collect { download ->
            context.downloadApk(download.url, download.fileName, autoOpenDownloadedApk)
        }
    }

    LaunchedEffect(viewModel.toastText) {
        viewModel.toastText?.let {
            context.makeToast(it)
            viewModel.resetToastText()
        }
    }
}
