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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.R
import com.example.c001apk.compose.constant.Constants.EMPTY_STRING
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.ContentShareMenuItems
import com.example.c001apk.compose.ui.component.MiuixToolbarIconButton
import com.example.c001apk.compose.ui.component.MiuixHeader as TopAppBar
import com.example.c001apk.compose.ui.component.MiuixMenu as DropdownMenu
import com.example.c001apk.compose.ui.component.MiuixMenuItem as DropdownMenuItem
import com.example.c001apk.compose.ui.component.MiuixScaffold as Scaffold
import com.example.c001apk.compose.ui.component.MiuixPagerTabRow
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.ui.component.rememberHapticClick
import com.example.c001apk.compose.ui.component.TopBarScrollPage
import com.example.c001apk.compose.ui.feed.reply.ReplyActivity
import com.example.c001apk.compose.util.CookieUtil.isLogin
import com.example.c001apk.compose.util.ReportType
import com.example.c001apk.compose.util.ShareType
import com.example.c001apk.compose.util.makeToast
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.Search
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.ExpandMore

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
            factory.create(
                url =
                    when {
                        !tag.isNullOrEmpty() -> "/v6/topic/newTagDetail"
                        !id.isNullOrEmpty() -> "/v6/product/detail"
                        else -> throw IllegalArgumentException("empty param")
                    },
                tag = tag,
                id = id,
            )
        }

    val context = LocalContext.current
    val density = LocalDensity.current
    val prefs = LocalUserPreferences.current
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

    Scaffold(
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
                    Text(
                        text =
                            (viewModel.topicState as? LoadingState.Success)?.response?.title
                                ?: EMPTY_STRING,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
                                    MiuixIcons.Basic.Search,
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
                                        ContextCompat.startActivity(context, intent, animationBundle)
                                    },
                                ) {
                                    Icon(MiuixIcons.Edit, contentDescription = stringResource(R.string.feed_publish), modifier = Modifier.size(24.dp))
                                }
                            }
                            Box {
                                MiuixToolbarIconButton(
                                    onClick = {
                                        menuHeld = true
                                        dropdownMenuExpanded = true
                                    },
                                    holdDownState = menuHeld,
                                ) {
                                    Icon(MiuixIcons.ExpandMore, contentDescription = stringResource(R.string.update_more), modifier = Modifier.size(24.dp))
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
                                    if (isLogin) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (viewModel.isFollowed) {
                                                        stringResource(
                                                            id = R.string.menu_unfollow,
                                                        )
                                                    } else {
                                                        stringResource(
                                                            id = R.string.menu_follow,
                                                        )
                                                    },
                                                )
                                            },
                                            onClick = {
                                                dropdownMenuExpanded = false
                                                viewModel.toggleAccountFollow()
                                            },
                                        )
                                    }
                                    val target = viewModel.localFollowTarget
                                    if (target != null && (!prefs.isLogin || prefs.quietFollow)) {
                                        val isFollowed = prefs.localFollowTargets.any { it.key == target.key }
                                        DropdownMenuItem(
                                            modifier = Modifier.testTag("topic_local_follow"),
                                            text = {
                                                Text(
                                                    stringResource(
                                                        when {
                                                            prefs.isLogin && isFollowed -> R.string.user_quietly_followed
                                                            prefs.isLogin -> R.string.user_quiet_follow
                                                            isFollowed -> R.string.user_locally_followed
                                                            else -> R.string.user_local_follow
                                                        },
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
    ) { paddingValues ->
        Box(Modifier.fillMaxSize()) {
            when (val topicState = viewModel.topicState) {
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
                    val target = viewModel.localFollowTarget
                    val isFollowed = if (prefs.isLogin) viewModel.isFollowed
                        else target != null && prefs.localFollowTargets.any { it.key == target.key }
                    val followAction = target?.let {
                        TopicDescriptionFollowAction(
                            label = stringResource(
                                when {
                                    prefs.isLogin && isFollowed -> R.string.user_following
                                    prefs.isLogin -> R.string.menu_follow
                                    isFollowed -> R.string.user_locally_followed
                                    else -> R.string.user_local_follow
                                },
                            ),
                            isFollowed = isFollowed,
                            onClick = {
                                if (prefs.isLogin) viewModel.toggleAccountFollow()
                                else viewModel.setLocalFollow(target, !isFollowed)
                            },
                        )
                    }
                    val listPadding = PaddingValues(bottom = paddingValues.calculateBottomPadding())
                    TopicDetailLayout(
                        modifier = Modifier.padding(top = paddingValues.calculateTopPadding()),
                        descriptionHeader = { modifier ->
                            TopicDescriptionHeader(topicState.response, followAction, modifier)
                        },
                        tabs = {
                            if (pagerState != null && tabList.size > 1) {
                                MiuixPagerTabRow(
                                    tabs = tabList.map { it.title.orEmpty() },
                                    pagerState = pagerState,
                                    onReselect = { refreshState = true },
                                )
                            }
                        },
                    ) { listModifier ->
                        if (pagerState != null) {
                            HorizontalPager(state = pagerState) { index ->
                                TopBarScrollPage(pagerState.currentPage == index) {
                                    TopicContentScreen(
                                        refreshState = refreshState,
                                        resetRefreshState = { refreshState = false },
                                        paddingValues = listPadding,
                                        listModifier = listModifier,
                                        entityType = viewModel.entityType,
                                        id = viewModel.id,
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
    }

    viewModel.toastText?.let {
        context.makeToast(it)
        viewModel.resetToastText()
    }
}
