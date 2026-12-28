package com.example.c001apk.compose.ui.user

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.component.pullToRefreshTexts
import com.example.c001apk.compose.ui.contentfilter.rememberContentFilter
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.providable.userDisplayName
import com.example.c001apk.compose.logic.model.TopBarStyle
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.component.FooterCard
import com.example.c001apk.compose.ui.component.ItemCard
import com.example.c001apk.compose.ui.component.MiuixHeader
import com.example.c001apk.compose.ui.component.MiuixMenuBox
import com.example.c001apk.compose.ui.component.MiuixDialogButton as TextButton
import com.example.c001apk.compose.ui.component.MiuixAlertDialog as AlertDialog
import com.example.c001apk.compose.ui.component.MiuixMenu as DropdownMenu
import com.example.c001apk.compose.ui.component.MiuixMenuItem as DropdownMenuItem
import com.example.c001apk.compose.ui.component.MiuixScaffold as Scaffold
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.ui.component.cards.UserProfileHeader
import com.example.c001apk.compose.ui.component.cards.UserProfileDefaults
import com.example.c001apk.compose.ui.component.TopBarScrollEffect
import com.example.c001apk.compose.util.CookieUtil.isLogin
import com.example.c001apk.compose.util.DateUtils.timeStamp2Date
import com.example.c001apk.compose.util.ReportType
import com.example.c001apk.compose.util.ShareType
import com.example.c001apk.compose.util.copyText
import com.example.c001apk.compose.util.getShareText
import com.example.c001apk.compose.util.makeToast
import com.example.c001apk.compose.util.shareText
import kotlinx.coroutines.flow.collect
import top.yukonga.miuix.kmp.basic.Icon
import com.example.c001apk.compose.ui.component.MiuixToolbarIconButton as IconButton
import top.yukonga.miuix.kmp.basic.RefreshState
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.basic.Text
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.PopupPositionProvider

/** Created by bggRGjQaUbCoE on 2024/6/4 */
@Composable
fun UserScreen(
    uid: String,
    onBackClick: () -> Unit,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onSearch: (String, String, String) -> Unit,
    onViewFFFList: (String, String) -> Unit,
    onReport: (String, ReportType) -> Unit,
    onPMUser: (String, String) -> Unit,
) {

    val layoutDirection = LocalLayoutDirection.current

    val context = LocalContext.current
    val prefs = LocalUserPreferences.current
    val contentFilter = rememberContentFilter()
    val viewModel =
        hiltViewModel<UserViewModel, UserViewModel.ViewModelFactory>(key = uid) { factory ->
            factory.create(uid)
        }
    var showUserInfoDialog by remember { mutableStateOf(false) }
    var showRemarkDialog by rememberSaveable(uid, prefs.accountRevision) { mutableStateOf(false) }
    var dropdownMenuExpanded by remember { mutableStateOf(false) }
    var menuHeldDown by remember { mutableStateOf(false) }
    val lazyListState = rememberLazyListState()
    val feedListState = rememberLazyListState()
    val feedRefreshState = rememberPullToRefreshState()
    val profileScrollConnection = remember(lazyListState, feedListState, feedRefreshState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // 刷新与回弹交给原生组件，资料滚动只消费空闲状态。
                if (feedRefreshState.refreshState != RefreshState.Idle || viewModel.isRefreshing) return Offset.Zero
                val feedAtTop = feedListState.firstVisibleItemIndex == 0 && feedListState.firstVisibleItemScrollOffset == 0
                return if (available.y < 0f || feedAtTop) {
                    Offset(0f, -lazyListState.dispatchRawDelta(-available.y))
                } else Offset.Zero
            }
        }
    }
    val profile = (viewModel.userState as? LoadingState.Success)?.response
    val canSetRemark = prefs.isLogin && profile?.isFollow == 1 &&
        !profile.uid.isNullOrBlank() && prefs.uid != profile.uid
    val colors = MiuixTheme.colorScheme
    val topInset = WindowInsets.statusBars.union(WindowInsets.displayCutout).asPaddingValues().calculateTopPadding()
    val coverHeight = maxOf(UserProfileDefaults.CoverHeight, topInset + 144.dp)
    val coverHeightPx = with(LocalDensity.current) { coverHeight.toPx() }
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    val topBarProgress = remember(profile != null, coverHeightPx, lazyListState) {
        derivedStateOf {
            val collapseDistancePx = (coverHeightPx - topBarHeightPx).coerceAtLeast(1f)
            when {
                profile == null || lazyListState.firstVisibleItemIndex > 0 -> 1f
                else -> (lazyListState.firstVisibleItemScrollOffset / collapseDistancePx).coerceIn(0f, 1f)
            }
        }
    }
    val collapsedButtonBackground = if (prefs.topBarStyle == TopBarStyle.OS4) {
        colors.surfaceContainer.copy(alpha = 1f)
    } else Color.Transparent
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val darkTheme = prefs.isDarkMode()
    LaunchedEffect(lifecycleOwner, view, topBarProgress, darkTheme) {
        val window = (context as? android.app.Activity)?.window ?: return@LaunchedEffect
        val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                snapshotFlow { topBarProgress.value >= 0.5f && !darkTheme }.collect { useDarkIcons ->
                    controller.isAppearanceLightStatusBars = useDarkIcons
                }
            } finally {
                controller.isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBarBackgroundAlpha = { topBarProgress.value },
        topBar = {
            val progress = topBarProgress.value
            val foreground = lerp(Color.White, colors.onSurface, progress)
            val buttonBackground = lerp(Color.Black.copy(alpha = 0.24f), collapsedButtonBackground, progress)
            MiuixHeader(
                modifier = Modifier.onSizeChanged { topBarHeightPx = it.height },
                color = Color.Transparent,
                centerTitle = true,
                windowInsets =
                    WindowInsets.statusBars.union(WindowInsets.displayCutout),
                navigationIcon = {
                    IconButton(
                        onClick = com.example.c001apk.compose.util.composeClick { onBackClick() },
                        modifier = Modifier.testTag("user_back"),
                        backgroundColor = buttonBackground,
                    ) {
                        Icon(MiuixIconVectors.chevronBackward, stringResource(R.string.action_back), Modifier.size(24.dp), tint = foreground)
                    }
                },
                title = {
                    Text(
                        text = userDisplayName(profile?.uid, profile?.username ?: stringResource(R.string.user_profile)),
                        modifier = Modifier.graphicsLayer {
                            alpha = ((topBarProgress.value - 0.5f) * 2f).coerceIn(0f, 1f)
                        }.then(
                            if (progress <= 0.5f) Modifier.clearAndSetSemantics {} else Modifier,
                        ),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    if (profile != null) {
                        Row(Modifier.wrapContentSize(Alignment.TopEnd)) {
                            IconButton(
                                onClick = {
                                    onSearch(viewModel.username, "user", viewModel.uid)
                                },
                                modifier = Modifier.testTag("user_search"),
                                backgroundColor = buttonBackground,
                            ) {
                                Icon(MiuixIconVectors.search, stringResource(R.string.search_user_feeds), Modifier.size(24.dp), tint = foreground)
                            }
                            MiuixMenuBox {
                                IconButton(
                                    onClick = { dropdownMenuExpanded = true; menuHeldDown = true },
                                    holdDownState = menuHeldDown,
                                    modifier = Modifier.testTag("user_more"),
                                    backgroundColor = buttonBackground,
                                ) {
                                    Icon(MiuixIconVectors.more, stringResource(R.string.update_more), Modifier.size(24.dp), tint = foreground)
                                }
                                DropdownMenu(
                                    expanded = dropdownMenuExpanded,
                                    onDismissRequest = { dropdownMenuExpanded = false },
                                    onDismissFinished = { menuHeldDown = false },
                                    alignment = PopupPositionProvider.Align.End,
                                ) {
                                    listOf(R.string.action_copy, R.string.action_share, R.string.user_info).forEachIndexed { index, menu ->
                                        DropdownMenuItem(
                                            text = { Text(stringResource(menu)) },
                                            leadingIcon = {
                                                Icon(
                                                    listOf(MiuixIconVectors.copy, MiuixIconVectors.share, MiuixIconVectors.info)[index],
                                                    null,
                                                    Modifier.size(26.dp),
                                                )
                                            },
                                            onClick = {
                                                dropdownMenuExpanded = false
                                                when (index) {
                                                    0 ->
                                                        context.copyText(
                                                            getShareText(ShareType.USER, uid),
                                                        )

                                                    1 ->
                                                        context.shareText(
                                                            com.example.c001apk.compose.util
                                                                .ShareContent
                                                                .text(
                                                                    ShareType.USER,
                                                                    uid,
                                                                    title = viewModel.username,
                                                                ),
                                                        )

                                                    2 -> showUserInfoDialog = true
                                                }
                                            },
                                        )
                                    }
                                    if (canSetRemark) {
                                        DropdownMenuItem(
                                            modifier = Modifier.testTag("user_edit_remark"),
                                            leadingIcon = { Icon(MiuixIconVectors.edit, null, Modifier.size(26.dp)) },
                                            text = { Text(stringResource(R.string.user_remark_edit)) },
                                            onClick = {
                                                dropdownMenuExpanded = false
                                                showRemarkDialog = true
                                            },
                                        )
                                    }
                                    if (prefs.isLogin && prefs.quietFollow && prefs.uid != profile.uid) {
                                        val isLocallyFollowed = prefs.localFollows.any { it.uid == profile.uid }
                                        val label = if (isLocallyFollowed) R.string.user_quietly_followed else R.string.user_quiet_follow
                                        DropdownMenuItem(
                                            modifier = Modifier.testTag("user_quiet_follow"),
                                            leadingIcon = { Icon(MiuixIconVectors.hide, null, Modifier.size(26.dp)) },
                                            text = { Text(stringResource(label)) },
                                            onClick = {
                                                dropdownMenuExpanded = false
                                                viewModel.toggleLocalFollow()
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(MiuixIconVectors.blocklist, null, Modifier.size(26.dp)) },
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
                                            viewModel.onBlockUser(viewModel.uid)
                                        },
                                    )
                                    if (isLogin) {
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(MiuixIconVectors.report, null, Modifier.size(26.dp)) },
                                            text = {
                                                Text(stringResource(id = R.string.menu_report))
                                            },
                                            onClick = {
                                                dropdownMenuExpanded = false
                                                onReport(uid, ReportType.USER)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
            )
        },
    ) { paddingValues ->
        BoxWithConstraints(
            Modifier.padding(
                start = paddingValues.calculateLeftPadding(layoutDirection),
                end = paddingValues.calculateRightPadding(layoutDirection),
            ),
        ) {
            val sideInset = ((maxWidth - 800.dp) / 2).coerceAtLeast(0.dp)
            // 外层需能将整段资料移出视口，避免关注按钮停留在顶栏采样区。
            val feedViewportHeight = maxHeight
            TopBarScrollEffect {
                feedListState.requestScrollToItem(0)
                lazyListState.animateScrollToItem(0)
            }
            val navigationInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val bottomSpacing = if (navigationInset > 0.dp) 12.dp else 20.dp
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(
                        top = if (profile != null) 0.dp else paddingValues.calculateTopPadding() + 10.dp,
                        bottom = if (profile != null) 0.dp else maxOf(navigationInset, paddingValues.calculateBottomPadding()) + bottomSpacing,
                        start = sideInset,
                        end = sideInset,
                    ),
                state = lazyListState,
            ) {
                when (viewModel.userState) {
                    LoadingState.Loading,
                    LoadingState.Empty,
                    is LoadingState.Error -> {
                        item(key = "userState") {
                            Box(modifier = Modifier.fillParentMaxSize()) {
                                LoadingCard(
                                    modifier =
                                        Modifier.align(Alignment.Center)
                                            .padding(horizontal = 10.dp),
                                    state = viewModel.userState,
                                    onClick =
                                        if (viewModel.userState is LoadingState.Loading) null
                                        else viewModel::refresh,
                                )
                            }
                        }
                    }

                    is LoadingState.Success -> {
                        item(key = "userInfo") {
                            UserProfileHeader(
                                data = (viewModel.userState as LoadingState.Success).response,
                                coverHeight = coverHeight,
                                onFollow = viewModel::onFollowUser,
                                onLocalFollow = viewModel::toggleLocalFollow,
                                onPMUser = onPMUser,
                                onViewFFFList = onViewFFFList,
                            )
                        }
                    }
                }

                if (viewModel.userState is LoadingState.Success) {
                    item(key = "userFeed") {
                        top.yukonga.miuix.kmp.basic.PullToRefresh(
                            modifier = Modifier.fillMaxWidth().height(feedViewportHeight)
                                .nestedScroll(profileScrollConnection)
                                .testTag("user_feed_refresh"),
                            refreshTexts = pullToRefreshTexts(),
                            pullToRefreshState = feedRefreshState,
                            // PullToRefresh 位于资料卡下方，顶部偏移需与内层列表一致，避免被动态卡片遮挡。
                            contentPadding = PaddingValues(top = UserProfileDefaults.SectionSpacing),
                            isRefreshing = viewModel.isRefreshing || viewModel.loadingState is LoadingState.Loading,
                            onRefresh = {
                                viewModel.isPull = true
                                viewModel.refresh()
                            },
                        ) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                state = feedListState,
                                contentPadding = PaddingValues(
                                    top = UserProfileDefaults.SectionSpacing,
                                    bottom = maxOf(navigationInset, paddingValues.calculateBottomPadding()) + bottomSpacing,
                                ),
                                verticalArrangement = Arrangement.spacedBy(UserProfileDefaults.SectionSpacing),
                            ) {
                                item(key = "feedSection") {
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            stringResource(R.string.label_feed),
                                            style =
                                                top.yukonga.miuix.kmp.theme.MiuixTheme.textStyles.subtitle,
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                        )
                                        Text(
                                            "${(viewModel.userState as LoadingState.Success).response.feed?.id ?: 0}",
                                            modifier = Modifier.padding(start = 8.dp),
                                            style =
                                                top.yukonga.miuix.kmp.theme.MiuixTheme.textStyles.footnote1,
                                            color =
                                                top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
                                                    .onSurfaceVariantSummary,
                                        )
                                    }
                                }
                                ItemCard(
                                    loadingState = viewModel.loadingState,
                                    loadMore = viewModel::loadMore,
                                    isEnd = viewModel.stopAutomaticLoading,
                                    contentFilter = contentFilter,
                                    onViewUser = { uid ->
                                        if (uid != viewModel.uid) {
                                            onViewUser(uid)
                                        }
                                    },
                                    onViewFeed = onViewFeed,
                                    onOpenLink = onOpenLink,
                                    onCopyText = onCopyText,
                                    onReport = onReport,
                                    onLike = viewModel::onLike,
                                    onDelete = { id, deleteType, _ ->
                                        viewModel.onDelete(id, deleteType)
                                    },
                                    onBlockUser = { uid, _ ->
                                        viewModel.onBlockUser(uid)
                                    },
                                )

                                FooterCard(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    footerState = viewModel.footerState,
                                    loadMore = viewModel::loadMore,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    when {
        showRemarkDialog && canSetRemark -> {
            EditUserRemarkDialog(profile.uid.orEmpty(), profile.username.orEmpty()) {
                showRemarkDialog = false
            }
        }

        showUserInfoDialog -> {
            val data = (viewModel.userState as LoadingState.Success).response
            AlertDialog(
                onDismissRequest = { showUserInfoDialog = false },
                confirmButton = {
                    TextButton(
                        onClick = { showUserInfoDialog = false },
                    ) {
                        Text(text = stringResource(R.string.action_cancel))
                    }
                },
                title = {
                    Text(
                        modifier = Modifier.fillMaxWidth(),
                        text = data.username.orEmpty(),
                    )
                },
                text = {
                    Text(
                        text =
                            stringResource(
                                R.string.user_details,
                                data.uid.toString(),
                                data.level.toString(),
                                stringResource(when (data.gender) {
                                    0 -> R.string.user_gender_female
                                    1 -> R.string.user_gender_male
                                    else -> R.string.user_gender_unknown
                                }),
                                (System.currentTimeMillis() / 1000 - (data.regdate ?: 0)) / 24 / 3600,
                                timeStamp2Date(data.regdate ?: 0),
                            ),
                    )
                },
            )
        }
    }

    viewModel.toastText?.let {
        viewModel.resetToastText()
        context.makeToast(it)
    }
}
