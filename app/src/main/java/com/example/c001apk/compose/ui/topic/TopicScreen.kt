package com.example.c001apk.compose.ui.topic

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.ContentShareMenuItems
import com.example.c001apk.compose.ui.component.MiuixToolbarIconButton
import com.example.c001apk.compose.ui.component.MiuixMenuBox
import com.example.c001apk.compose.ui.component.MiuixHeader as TopAppBar
import com.example.c001apk.compose.ui.component.MiuixMenu as DropdownMenu
import com.example.c001apk.compose.ui.component.MiuixMenuItem as DropdownMenuItem
import com.example.c001apk.compose.ui.component.MiuixPagerTabRow
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.ui.component.rememberHapticClick
import com.example.c001apk.compose.ui.component.TopBarScrollPage
import com.example.c001apk.compose.ui.feed.reply.ReplyActivity
import com.example.c001apk.compose.util.CookieUtil.isLogin
import com.example.c001apk.compose.util.ReportType
import com.example.c001apk.compose.util.ShareType
import com.example.c001apk.compose.util.makeToast
import me.onebone.toolbar.rememberCollapsingToolbarScaffoldState
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import com.example.c001apk.compose.ui.component.MiuixIconVectors

private const val TOP_BAR_TITLE_REVEAL_PROGRESS = 0.25f

/** Created by bggRGjQaUbCoE on 2024/6/9 */
@Composable
fun TopicScreen(
    onBackClick: () -> Unit,
    tag: String?,
    id: String?,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onSearch: (String, String, String) -> Unit,
    onReport: (String, ReportType) -> Unit,
) {

    val viewModel =
        hiltViewModel<TopicViewModel, TopicViewModel.ViewModelFactory>(key = tag ?: id) { factory ->
            factory.create(tag = tag, id = id)
        }

    val context = LocalContext.current
    val density = LocalDensity.current
    val prefs = LocalUserPreferences.current
    val topicData = (viewModel.topicState as? LoadingState.Success)?.response
    val ratings = viewModel.productRatings
    var showRatings by rememberSaveable(id) { mutableStateOf(false) }
    val detailState = key(topicData != null) { rememberCollapsingToolbarScaffoldState() }
    val showTopBarTitle by remember(detailState) {
        derivedStateOf { detailState.toolbarState.progress < TOP_BAR_TITLE_REVEAL_PROGRESS }
    }
    var titleBarHeight by remember { mutableIntStateOf(0) }
    var dropdownMenuExpanded by remember { mutableStateOf(false) }
    var menuHeld by remember { mutableStateOf(false) }
    val tabList = viewModel.tabList.orEmpty()
    val pagerState =
        if (viewModel.topicState is LoadingState.Success && tabList.isNotEmpty()) {
            rememberPagerState(
                initialPage =
                    tabList.indexOfFirst { it.pageName == viewModel.selectedTab }.coerceAtLeast(0),
                pageCount = { tabList.size },
            )
        } else null
    var refreshState by remember { mutableStateOf(false) }

    TopicDetailLayout(
        state = detailState,
        topBarHeightPx = titleBarHeight,
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                modifier = Modifier.onSizeChanged { titleBarHeight = it.height },
                windowInsets =
                    WindowInsets.systemBars.only(
                        WindowInsetsSides.Start + WindowInsetsSides.Top,
                    ),
                navigationIcon = {
                    BackButton { onBackClick() }
                },
                title = {
                    if (showTopBarTitle) {
                        Text(
                            text = topicData?.title.orEmpty(),
                            modifier = Modifier.graphicsLayer {
                                val reveal = (1f - detailState.toolbarState.progress / TOP_BAR_TITLE_REVEAL_PROGRESS)
                                    .coerceIn(0f, 1f)
                                alpha = reveal
                                translationY = 6.dp.toPx() * (1f - reveal)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    if (viewModel.topicState is LoadingState.Success) {
                        Row(Modifier.wrapContentSize(Alignment.TopEnd)) {
                            MiuixToolbarIconButton(
                                onClick = {
                                    onSearch(
                                        viewModel.title,
                                        if (viewModel.entityType == "topic") "tag"
                                        else "product_phone",
                                        if (viewModel.entityType == "topic") viewModel.title
                                        else viewModel.id.orEmpty(),
                                    )
                                },
                            ) {
                                Icon(
                                    MiuixIconVectors.search,
                                    contentDescription =
                                        stringResource(if (viewModel.entityType == "topic") R.string.search_topic_feeds else R.string.search_product_feeds),
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            if (isLogin) {
                                MiuixToolbarIconButton(
                                    onClick = rememberHapticClick {
                                        val intent = Intent(context, ReplyActivity::class.java)
                                        intent.putExtra("type", "createFeed")
                                        intent.putExtra(
                                            "targetType",
                                            if (viewModel.entityType == "topic") "tag" else "product_phone",
                                        )
                                        intent.putExtra("targetId", viewModel.id)
                                        if (viewModel.entityType == "topic")
                                            intent.putExtra("title", viewModel.title)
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
                                    ContentShareMenuItems(
                                        type =
                                            if (viewModel.entityType == "product")
                                                ShareType.PRODUCT
                                            else ShareType.TOPIC,
                                        id =
                                            if (viewModel.entityType == "product")
                                                viewModel.id.orEmpty()
                                            else viewModel.title,
                                        title = viewModel.title,
                                        dismiss = { dropdownMenuExpanded = false },
                                    )
                                    val target = viewModel.localFollowTarget
                                    if (target != null && prefs.isLogin && prefs.quietFollow) {
                                        val isFollowed = prefs.localFollowTargets.any { it.key == target.key }
                                        DropdownMenuItem(
                                            modifier = Modifier.testTag("topic_local_follow"),
                                            text = {
                                                Text(
                                                    stringResource(
                                                        if (isFollowed) R.string.user_quietly_followed
                                                        else R.string.user_quiet_follow,
                                                    ),
                                                )
                                            },
                                            onClick = {
                                                dropdownMenuExpanded = false
                                                viewModel.setLocalFollow(target, !isFollowed)
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (viewModel.isBlocked) {
                                                    stringResource(id = R.string.menu_unblock)
                                                } else {
                                                    stringResource(id = R.string.menu_block)
                                                },
                                            )
                                        },
                                        onClick = {
                                            dropdownMenuExpanded = false
                                            viewModel.blockTopic()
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
        descriptionHeader = { modifier ->
            topicData?.let { data ->
                val target = viewModel.localFollowTarget
                val followAction = when {
                    prefs.isLogin -> TopicDescriptionFollowAction(
                        label = stringResource(
                            if (viewModel.isFollowed) R.string.user_following else R.string.menu_follow,
                        ),
                        isFollowed = viewModel.isFollowed,
                        onClick = viewModel::toggleAccountFollow,
                    )
                    target != null -> {
                        val isFollowed = prefs.localFollowTargets.any { it.key == target.key }
                        TopicDescriptionFollowAction(
                            label = stringResource(
                                if (isFollowed) R.string.user_locally_followed else R.string.user_local_follow,
                            ),
                            isFollowed = isFollowed,
                            onClick = { viewModel.setLocalFollow(target, !isFollowed) },
                        )
                    }
                    else -> null
                }
                TopicDescriptionHeader(
                    data = data,
                    followAction = followAction,
                    modifier = modifier,
                    rating = ratings?.selectedRating,
                    onShowRatings = { showRatings = true },
                )
            }
        },
        tabs = {
            if (topicData != null && pagerState != null && tabList.size > 1) {
                MiuixPagerTabRow(
                    tabs = tabList.map { it.title.orEmpty() },
                    pagerState = pagerState,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                    withContour = true,
                    onReselect = { refreshState = true },
                )
            }
        },
    ) { paddingValues, listModifier ->
        Box(Modifier.fillMaxSize()) {
            when (viewModel.topicState) {
                LoadingState.Loading,
                LoadingState.Empty,
                is LoadingState.Error -> {
                    Box(Modifier.fillMaxSize().padding(top = paddingValues.calculateTopPadding())) {
                        LoadingCard(
                            modifier = Modifier.align(Alignment.Center).padding(horizontal = 10.dp),
                            state = viewModel.topicState,
                            onClick =
                                if (viewModel.topicState is LoadingState.Loading) null
                                else viewModel::refresh,
                        )
                    }
                }

                is LoadingState.Success -> {
                    val listPadding = PaddingValues(bottom = paddingValues.calculateBottomPadding())
                    if (pagerState != null) {
                        val tabKeys = remember(tabList) {
                            val seen = hashMapOf<String, Int>()
                            tabList.map { tab ->
                                val base = "${tab.url.orEmpty()}:${tab.title.orEmpty()}"
                                val count = seen.getOrDefault(base, 0)
                                seen[base] = count + 1
                                if (count == 0) base else "$base#$count"
                            }
                        }
                        HorizontalPager(
                            state = pagerState,
                            key = { index -> tabKeys[index] },
                        ) { index ->
                            TopBarScrollPage(pagerState.currentPage == index) {
                                TopicContentScreen(
                                    refreshState = refreshState,
                                    resetRefreshState = { refreshState = false },
                                    paddingValues = listPadding,
                                    listModifier = listModifier,
                                    entityType = viewModel.entityType,
                                    id = viewModel.id,
                                    tabKey = tabKeys[index],
                                    url = tabList[index].url.orEmpty(),
                                    title = tabList[index].title.orEmpty(),
                                    productTitle = viewModel.title,
                                    productLogo = viewModel.productLogo,
                                    productConfigRows = viewModel.productConfigRows,
                                    productSheetTopPadding = with(density) { titleBarHeight.toDp() },
                                    onViewUser = onViewUser,
                                    onViewFeed = onViewFeed,
                                    onOpenLink = onOpenLink,
                                    onCopyText = onCopyText,
                                    onReport = onReport,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRatings && ratings != null && topicData != null) {
        ProductRatingSheet(
            title = topicData.title.orEmpty(),
            state = ratings,
            onDismiss = { showRatings = false },
            onViewUser = onViewUser,
            onViewFeed = { onViewFeed(it, false) },
        )
    }

    viewModel.toastText?.let {
        context.makeToast(it)
        viewModel.resetToastText()
    }
}
