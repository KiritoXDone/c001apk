package com.example.c001apk.compose.ui.feed

import com.example.c001apk.compose.ui.contentfilter.rememberContentFilter
import com.example.c001apk.compose.ui.contentfilter.FilterNotice
import com.example.c001apk.compose.ui.contentfilter.ContentFilterViewModel
import com.example.c001apk.compose.ui.component.ReadingSidebarButton
import com.example.c001apk.compose.logic.filter.FilterScope
import android.app.Activity.RESULT_OK
import android.content.Intent
import android.os.Build.VERSION.SDK_INT
import android.os.Parcelable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.R
import com.example.c001apk.compose.constant.Constants.EMPTY_STRING
import com.example.c001apk.compose.logic.filter.CoinReplyFilter
import com.example.c001apk.compose.logic.filter.ContentFilterEngine
import com.example.c001apk.compose.logic.model.AnswerSort
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.GalleryThumbnailRegistry
import com.example.c001apk.compose.ui.component.ReadingLayout
import com.example.c001apk.compose.ui.component.FooterCard
import com.example.c001apk.compose.ui.component.ItemCard
import com.example.c001apk.compose.ui.component.LocalMarkdownRaw
import com.example.c001apk.compose.ui.component.LocalFeedPreview
import com.example.c001apk.compose.ui.component.pullToRefreshTexts
import com.example.c001apk.compose.ui.component.MiuixAlertDialog
import com.example.c001apk.compose.ui.component.MiuixDialogButton
import com.example.c001apk.compose.ui.component.MiuixToolbarIconButton
import com.example.c001apk.compose.ui.component.MiuixMenuBox
import com.example.c001apk.compose.ui.component.MiuixMenu as DropdownMenu
import com.example.c001apk.compose.ui.component.MiuixMenuItem as DropdownMenuItem
import com.example.c001apk.compose.ui.component.MiuixScaffold as Scaffold
import com.example.c001apk.compose.ui.component.cards.FEED_CONTENT_HORIZONTAL_PADDING
import com.example.c001apk.compose.ui.component.cards.FEED_REPLY_HORIZONTAL_PADDING
import com.example.c001apk.compose.ui.component.cards.FeedReplyCard
import com.example.c001apk.compose.ui.component.cards.FeedReplySortCard
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.ui.component.cards.LocalDetailReplyHorizontalPadding
import com.example.c001apk.compose.ui.component.cards.SkeletonCard
import com.example.c001apk.compose.ui.component.cards.SkeletonType
import com.example.c001apk.compose.ui.component.rememberHapticClick
import com.example.c001apk.compose.ui.component.TopBarScrollEffect
import com.example.c001apk.compose.ui.feed.reply.AnswerTarget
import com.example.c001apk.compose.ui.feed.reply.EditFeedTarget
import com.example.c001apk.compose.ui.feed.reply.ReplyActivity
import com.example.c001apk.compose.ui.feed.reply.VoteCommentTarget
import com.example.c001apk.compose.util.CookieUtil
import com.example.c001apk.compose.util.CookieUtil.isLogin
import com.example.c001apk.compose.util.CoolapkLinkTarget
import com.example.c001apk.compose.util.ReportType
import com.example.c001apk.compose.util.ShareType
import com.example.c001apk.compose.util.copyText
import com.example.c001apk.compose.util.makeToast
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.ceil
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Created by bggRGjQaUbCoE on 2024/6/4 */
@Composable
fun FeedScreen(
    modifier: Modifier = Modifier,
    isCompat: Boolean = true,
    onBackClick: () -> Unit,
    id: String,
    isViewReply: Boolean,
    targetReplyId: String? = null,
    onViewEditHistory: () -> Unit,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    openLink: (String, String?) -> CoolapkLinkTarget,
    onCopyText: (String?) -> Unit,
    onReport: (String, ReportType) -> Unit,
    onToggleSidebar: (() -> Unit)? = null,
    sidebarHidden: Boolean = false,
) = BoxWithConstraints(modifier.fillMaxSize()) {
    val split = ReadingLayout.columns(maxWidth.value, LocalDensity.current.fontScale) >= 2
    val viewModel =
        hiltViewModel<FeedViewModel, FeedViewModel.ViewModelFactory>(
            key = if (isCompat) id else "KEY",
        ) { factory ->
            factory.create(id, targetReplyId)
        }

    var rawMarkdown by rememberSaveable(id) { mutableStateOf(false) }
    val context = LocalContext.current
    val onOpenLink: (String, String?) -> Unit = { url, title -> openLink(url, title) }
    val resources = LocalResources.current
    val layoutDirection = LocalLayoutDirection.current
    val showEntrySkeletons = !LocalNavTransitionScope.current.isRunning
    val initialPreview = LocalFeedPreview.current?.takeIf { it.data.id == id && !isViewReply }
    var hasLoadedDetails by rememberSaveable(id) { mutableStateOf(false) }
    val entryPreview = initialPreview.takeUnless { hasLoadedDetails }
    val feedLoaded = viewModel.feedState is LoadingState.Success
    LaunchedEffect(id, initialPreview, feedLoaded) {
        if (feedLoaded) {
            hasLoadedDetails = true
            initialPreview?.onConsumed?.invoke()
        }
    }
    val combinedListState = key(id) { rememberLazyListState() }
    val postListState = key(id) { rememberLazyListState() }
    val separateReplyState = key(id) { rememberLazyListState() }
    val replyListState = if (split) separateReplyState else combinedListState
    val replyStartIndex = if (split) 0 else viewModel.itemSize
    key(id) {
        SyncFeedDetailScroll(
            split, combinedListState, postListState, separateReplyState,
            postItemCount = viewModel.itemSize, enteredFromReply = isViewReply,
        )
    }
    var initialScrollApplied by rememberSaveable(id, targetReplyId) { mutableStateOf(false) }
    var replyAnchorApplied by rememberSaveable(id, targetReplyId) { mutableStateOf(false) }
    var dropdownMenuExpanded by remember(id) { mutableStateOf(false) }
    var menuHeld by remember(id) { mutableStateOf(false) }
    var confirmDelete by remember(id) { mutableStateOf(false) }
    val ownFeed =
        isLogin && (viewModel.feedState as? LoadingState.Success)?.response?.uid == CookieUtil.uid
    val canEditFeed =
        isLogin &&
            (viewModel.feedState as? LoadingState.Success)?.let { state ->
                !state.isPublic && state.response.isOwnEditableFeed(true, CookieUtil.uid)
            } == true
    val localFavoriteClick = rememberHapticClick {
        dropdownMenuExpanded = false
        viewModel.toggleLocalFavorite()
    }
    val favoriteReplyIds by viewModel.favoriteReplyIds.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel.deletedFeedId) {
        if (viewModel.deletedFeedId == id) {
            confirmDelete = false
            viewModel.consumeFeedDeletion()
            onBackClick()
        }
    }

    val scope = rememberCoroutineScope()
    var viewReply by remember { mutableStateOf(false) }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val shouldShowSortCard by remember(replyListState, replyStartIndex) {
        derivedStateOf { replyListState.firstVisibleItemIndex >= replyStartIndex }
    }

    fun onShowTotalReply(id: String, uid: String, frid: String?) {
        viewModel.openReplyThread(id, uid, frid)
    }

    fun setReplyType(index: Int) {
        selected = index
        viewModel.resetCoinReplies()
        viewModel.listType =
            when (index) {
                0 -> "lastupdate_desc"
                1 -> "dateline_desc"
                2 -> "popular"
                else -> EMPTY_STRING
            }
        viewModel.fromFeedAuthor = if (index == 3) 1 else 0
    }

    LaunchedEffect(id, targetReplyId) {
        if (id != viewModel.id || targetReplyId != viewModel.targetReplyId) {
            viewReply = false
            setReplyType(0)
            viewModel.refresh(id, targetReplyId)
        }
    }

    val articleList = remember(key1 = viewModel.feedState) { viewModel.articleList }
    val articleThumbnails = remember(id) { GalleryThumbnailRegistry() }

    val replyLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            result: ActivityResult ->
            if (result.resultCode == RESULT_OK) {
                if (result.data?.let { EditFeedTarget.fromIntent(it) } != null) {
                    return@rememberLauncherForActivityResult
                }
                result.data?.let { AnswerTarget.fromIntent(it) }?.let { target ->
                    viewModel.onAnswerPublished(target)
                    context.makeToast(resources.getString(R.string.question_answer_published))
                    return@rememberLauncherForActivityResult
                }
                result.data?.let { VoteCommentTarget.fromIntent(it) }?.let { target ->
                    viewModel.onVoteCommentPublished(target)
                    context.makeToast(resources.getString(R.string.feed_comment_published))
                    return@rememberLauncherForActivityResult
                }
                val data =
                    result.data?.getParcelableExtraCompat<HomeFeedResponse.Data>("response_data")
                data?.let {
                    viewModel.updateReply(it)
                    context.makeToast(resources.getString(R.string.feed_reply_published))
                    if (viewModel.replyType == "feed" && shouldShowSortCard) {
                        scope.launch {
                            replyListState.scrollToItem(replyStartIndex)
                        }
                    }
                }
            }
        }

    fun launchEditor(intent: Intent) {
        val options =
            ActivityOptionsCompat.makeCustomAnimation(
                context,
                R.anim.anim_bottom_sheet_slide_up,
                R.anim.anim_bottom_sheet_slide_down,
            )
        replyLauncher.launch(intent, options)
    }

    fun launchReply() {
        launchEditor(
            Intent(context, ReplyActivity::class.java)
                .putExtra("type", viewModel.replyType)
                .putExtra("rid", viewModel.replyId)
                .putExtra("username", viewModel.replyName),
        )
    }

    val filterData = (viewModel.feedState as? LoadingState.Success)?.response
    var contentRevealed by rememberSaveable(id) { mutableStateOf(false) }
    val contentFilter = rememberContentFilter()
    val filterMatch = filterData?.let { contentFilter.match(it, FilterScope.FEED) }
    if (filterMatch != null && !contentRevealed) {
        val filters: ContentFilterViewModel = hiltViewModel()
        Scaffold(topBar = {
            com.example.c001apk.compose.ui.component.MiuixTopBar(
                title = stringResource(R.string.feed_filtered), navigationIcon = { BackButton(onBackClick) },
                actions = { ReadingSidebarButton(sidebarHidden, onToggleSidebar) },
            )
        }) { padding ->
            FilterNotice(
                reason = filterMatch.reason,
                onReveal = { contentRevealed = true },
                onDisable = { filters.disableRule(filterMatch.ruleId) },
                modifier = Modifier.padding(padding),
                error = filters.error,
            )
        }
        return@BoxWithConstraints
    }

    val currentPreferences = LocalUserPreferences.current
    val feedReady = filterData != null && viewModel.id == id && viewModel.targetReplyId == targetReplyId
    val loadedReplies = (viewModel.loadingState as? LoadingState.Success)?.response.orEmpty()
    val normalizedTargetReplyId = remember(targetReplyId) {
        targetReplyId?.trim()?.takeIf { it.isNotEmpty() && it != "0" }
    }
    val showCoinReplies = viewModel.showCoinReplies
    var pendingPinReplaceReply by remember(id, currentPreferences.accountRevision) {
        mutableStateOf<HomeFeedResponse.Data?>(null)
    }
    val isQuestion = filterData?.isQuestionFeed == true
    val foldCoinRepliesEnabled = currentPreferences.foldCoinReplies && !isQuestion && filterData?.isVoteFeed != true
    val visibleTopReply = filterData?.topReplyRows?.firstOrNull()
        ?.takeUnless { contentFilter.shouldHide(it, FilterScope.COMMENT) }
    val rawVisibleReplyMe = filterData?.replyMeRows?.firstOrNull()
        ?.takeUnless { contentFilter.shouldHide(it, FilterScope.COMMENT) }
    val replyMeMatchesTop = visibleTopReply != null &&
        rawVisibleReplyMe != null &&
        rawVisibleReplyMe.id != null &&
        rawVisibleReplyMe.id == visibleTopReply.id
    val visibleReplyMe = rawVisibleReplyMe.takeUnless { replyMeMatchesTop }
    // 单次遍历同时完成内容隐藏与酷币折叠，避免重复执行过滤规则。
    val (coinReplyCount, visibleReplies) = remember(
        loadedReplies,
        foldCoinRepliesEnabled,
        isQuestion,
        showCoinReplies,
        viewModel.topId,
        normalizedTargetReplyId,
        contentFilter,
    ) {
        var coinCount = 0
        val visible = ArrayList<HomeFeedResponse.Data>(loadedReplies.size)
        for (reply in loadedReplies) {
            if (contentFilter.shouldHide(reply, if (isQuestion) FilterScope.FEED else FilterScope.COMMENT)) {
                continue
            }
            val isTarget = normalizedTargetReplyId != null && replyContainsTarget(reply, normalizedTargetReplyId)
            val foldableCoin = foldCoinRepliesEnabled &&
                reply.id != viewModel.topId &&
                !isTarget &&
                CoinReplyFilter.isCoinOnlyReply(reply)
            if (foldableCoin) {
                coinCount++
                if (showCoinReplies) visible.add(reply)
            } else {
                visible.add(reply)
            }
        }
        coinCount to visible
    }
    val displayedLoadingState = when (val listState = viewModel.loadingState) {
        is LoadingState.Success -> LoadingState.Success(visibleReplies)
        else -> listState
    }
    val replyAnchor = remember(
        replyStartIndex,
        isViewReply,
        targetReplyId,
        viewModel.listType,
        visibleTopReply,
        visibleReplyMe,
        visibleReplies,
        coinReplyCount,
        replyMeMatchesTop,
    ) {
        resolveReplyScrollAnchor(
            itemSize = replyStartIndex,
            isViewReply = isViewReply,
            targetReplyId = targetReplyId,
            listType = viewModel.listType,
            topReply = visibleTopReply,
            replyMe = visibleReplyMe,
            replies = visibleReplies,
            leadingHeaderCount = if (coinReplyCount > 0) 1 else 0,
            replyMeMatchesTop = replyMeMatchesTop,
        )
    }
    LaunchedEffect(id, targetReplyId, feedReady, showEntrySkeletons, initialPreview) {
        if (feedReady && showEntrySkeletons && !initialScrollApplied) {
            // 预览补全后保留用户滚动，评论入口仍按原有锚点首次定位。
            if (initialPreview == null || !targetReplyId.isNullOrBlank()) {
                val targetIndex = replyAnchor?.listIndex ?: if (isViewReply) replyStartIndex else 0
                replyListState.requestScrollToItem(targetIndex)
            }
            initialScrollApplied = true
            if (!targetReplyId.isNullOrBlank() && replyAnchor != null) {
                replyAnchorApplied = true
                replyAnchor.threadToExpand?.let { root ->
                    viewModel.openReplyThread(
                        id = root.id.orEmpty(),
                        uid = root.uid.orEmpty(),
                        frid = null,
                        focusReplyId = targetReplyId,
                    )
                }
            }
        }
    }
    LaunchedEffect(id, targetReplyId, feedReady, showEntrySkeletons, replyAnchor) {
        if (
            !targetReplyId.isNullOrBlank() &&
            feedReady &&
            showEntrySkeletons &&
            initialScrollApplied &&
            !replyAnchorApplied &&
            replyAnchor != null
        ) {
            replyListState.requestScrollToItem(replyAnchor.listIndex)
            replyAnchorApplied = true
            replyAnchor.threadToExpand?.let { root ->
                viewModel.openReplyThread(
                    id = root.id.orEmpty(),
                    uid = root.uid.orEmpty(),
                    frid = null,
                    focusReplyId = targetReplyId,
                )
            }
        }
    }

    CompositionLocalProvider(
        LocalMarkdownRaw provides rawMarkdown,
        com.example.c001apk.compose.ui.component.cards.LocalDetailComments provides true,
        LocalDetailReplyHorizontalPadding provides
            if (articleList.isNullOrEmpty() && filterData?.isVoteFeed != true) {
                FEED_CONTENT_HORIZONTAL_PADDING
            } else null,
    ) {
        LaunchedEffect(
            viewModel.feedState,
            currentPreferences.isLogin,
            currentPreferences.enableAiSummary,
            currentPreferences.useOfficialAiAssistant,
        ) {
            viewModel.syncAiSummaryPlan(
                enableAiSummary = currentPreferences.enableAiSummary,
                useOfficialAiAssistant = currentPreferences.useOfficialAiAssistant,
                isLogin = currentPreferences.isLogin,
            )
        }
        val replySkeletonCount = ceil(maxHeight.value / 142f).toInt()
        FeedDetailScaffold(
            feed = filterData.takeIf { feedReady },
            onReply = {
                viewModel.prepareFeedReply()
                launchReply()
            },
            topBar = { replyButton ->
                FeedTopBar(
                    onTitleClick = {
                        scope.launch {
                            if (split) postListState.scrollToItem(0)
                            replyListState.scrollToItem(
                                if (shouldShowSortCard || viewReply) {
                                    viewReply = false
                                    0
                                } else {
                                    viewReply = true
                                    replyStartIndex
                                },
                            )
                        }
                    },
                    windowInsets =
                        WindowInsets.systemBars.only(
                            WindowInsetsSides.Top +
                                if (isCompat) WindowInsetsSides.Start
                                else WindowInsetsSides.End,
                        ),
                    navigationIcon = {
                        BackButton {
                            if (!isCompat) {
                                viewModel.resetState()
                            }
                            onBackClick()
                        }
                    },
                    title =
                        viewModel.feedTypeName.ifBlank { stringResource(R.string.label_feed) } +
                            if (
                                (viewModel.feedState as? LoadingState.Success)?.isPublic == true
                            )
                                stringResource(R.string.feed_public_suffix)
                            else "",
                    actions = {
                        ReadingSidebarButton(sidebarHidden, onToggleSidebar)
                        replyButton()
                        if (viewModel.feedState is LoadingState.Success) {
                            val feed = (viewModel.feedState as LoadingState.Success).response
                            val exportModel = hiltViewModel<FeedExportViewModel>(key = "export-${feed.id}")
                            var chooseExport by remember(feed.id) { mutableStateOf(false) }
                            FeedExportDialogs(feed, articleList, exportModel, chooseExport) { chooseExport = it }
                            val bodyLinks = rememberFeedBodyLinks(feed, articleList)
                            var chooseLink by remember(bodyLinks) { mutableStateOf(false) }
                            if (bodyLinks.size > 1) {
                                FeedBodyLinksDialog(chooseLink, bodyLinks) { chooseLink = false }
                            }
                            MiuixMenuBox(Modifier.wrapContentSize(Alignment.TopEnd)) {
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
                                    FeedExportMenuItem(
                                        enabled = !exportModel.busy && !exportModel.awaitingFile,
                                        onDismissMenu = { dropdownMenuExpanded = false },
                                        onChoose = { chooseExport = true },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(if (rawMarkdown) R.string.feed_format_body else R.string.feed_original_body)) },
                                        onClick = {
                                            dropdownMenuExpanded = false
                                            rawMarkdown = !rawMarkdown
                                        },
                                    )
                                    if ((feed.changeCount ?: 0) > 0) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.feed_edit_history)) },
                                            onClick = {
                                                dropdownMenuExpanded = false
                                                onViewEditHistory()
                                            },
                                        )
                                    }
                                    if (bodyLinks.isNotEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.feed_copy_body_link)) },
                                            onClick = {
                                                dropdownMenuExpanded = false
                                                if (bodyLinks.size == 1) context.copyText(bodyLinks.single().url)
                                                else chooseLink = true
                                            },
                                        )
                                    }
                                    com.example.c001apk.compose.ui.component
                                        .ContentShareMenuItems(
                                            type = ShareType.FEED,
                                            id = id,
                                            title =
                                                (viewModel.feedState as LoadingState.Success)
                                                    .response
                                                    .messageTitle,
                                            message =
                                                (viewModel.feedState as LoadingState.Success)
                                                    .response
                                                    .message,
                                            dismiss = { dropdownMenuExpanded = false },
                                        )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(if (viewModel.isAccountCollected) R.string.feed_uncollect else R.string.feed_collect)) },
                                        onClick = {
                                            dropdownMenuExpanded = false
                                            viewModel.collections.open(id)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(if (viewModel.isFav) R.string.feed_remove_local else R.string.feed_save_local)) },
                                        onClick = localFavoriteClick,
                                    )
                                    if (canEditFeed) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_edit)) },
                                            enabled = !viewModel.deletingFeed,
                                            onClick = {
                                                dropdownMenuExpanded = false
                                                launchEditor(
                                                    EditFeedTarget(
                                                        feedId = id,
                                                        accountRevision = CookieUtil.accountSession.revision,
                                                    ).editorIntent(context),
                                                )
                                            },
                                        )
                                    }
                                    if (ownFeed) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_delete)) },
                                            textColor = MiuixTheme.colorScheme.error,
                                            enabled = !viewModel.deletingFeed,
                                            onClick = {
                                                dropdownMenuExpanded = false
                                                confirmDelete = true
                                            },
                                        )
                                    } else {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (viewModel.isBlocked) {
                                                        stringResource(
                                                            id = R.string.menu_unblock,
                                                        )
                                                    } else {
                                                        stringResource(R.string.menu_block)
                                                    },
                                                )
                                            },
                                            onClick = {
                                                dropdownMenuExpanded = false
                                                viewModel.blockUser()
                                            },
                                        )
                                        if (isLogin) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        stringResource(
                                                            id = R.string.menu_report,
                                                        ),
                                                    )
                                                },
                                                onClick = {
                                                    dropdownMenuExpanded = false
                                                    onReport(id, ReportType.FEED)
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
        ) { paddingValues, replyBottomSpacing ->
            top.yukonga.miuix.kmp.basic.PullToRefresh(
                refreshTexts = pullToRefreshTexts(),
                modifier =
                    Modifier.padding(
                        end =
                            if (isCompat) 0.dp
                            else paddingValues.calculateRightPadding(layoutDirection),
                        start =
                            if (isCompat) paddingValues.calculateLeftPadding(layoutDirection)
                            else 0.dp,
                    ),
                contentPadding = PaddingValues(top = paddingValues.calculateTopPadding()),
                isRefreshing = viewModel.isRefreshing,
                onRefresh = {
                    viewModel.isPull = true
                    viewModel.refresh()
                },
            ) {
                TopBarScrollEffect {
                    viewReply = false
                    coroutineScope {
                        if (split) launch { postListState.animateScrollToItem(0) }
                        replyListState.animateScrollToItem(0)
                    }
                }
                FeedDetailLists(
                    split = split,
                    postState = postListState,
                    replyState = replyListState,
                    padding = paddingValues,
                    replyBottomSpacing = replyBottomSpacing,
                    hideUntilReplyPositioned = isViewReply && feedReady && !initialScrollApplied,
                    postItems = {
                        when (val state = viewModel.feedState) {
                            LoadingState.Loading -> {
                                if (entryPreview != null) {
                                    item(key = "header") {
                                        FeedDetailAuthor(data = entryPreview.data, onViewUser = onViewUser)
                                    }
                                    item(key = "feed") {
                                        FeedEntryPreview(
                                            data = entryPreview.data,
                                            onOpenLink = onOpenLink,
                                            onCopyText = onCopyText,
                                        )
                                    }
                                }
                                if (showEntrySkeletons && entryPreview == null && (split || !isViewReply)) {
                                    item(key = "feedSkeleton", contentType = "skeleton") {
                                        SkeletonCard(modifier = Modifier.padding(bottom = 10.dp), type = SkeletonType.DETAIL)
                                    }
                                }
                            }
                            LoadingState.Empty,
                            is LoadingState.Error -> {
                                item(key = "feedState") {
                                    Box(modifier = Modifier.fillParentMaxSize()) {
                                        LoadingCard(
                                            modifier = Modifier.align(Alignment.Center),
                                            state = viewModel.feedState,
                                            onClick = viewModel::refresh,
                                            isFeed = true,
                                        )
                                    }
                                }
                            }

                            is LoadingState.Success -> feedPostItems(
                                state = state,
                                onViewEditHistory = onViewEditHistory,
                                articleList = articleList,
                                articleThumbnails = articleThumbnails,
                                viewModel = viewModel,
                                onViewUser = onViewUser,
                                onViewFeed = onViewFeed,
                                onOpenLink = onOpenLink,
                                onCopyText = onCopyText,
                                onReport = onReport,
                                onComments = { scope.launch { replyListState.animateScrollToItem(replyStartIndex) } },
                                onWriteAnswer = { target -> launchEditor(target.editorIntent(context)) },
                            )
                        }
                    },
                ) {
                    if (viewModel.feedState == LoadingState.Loading && showEntrySkeletons) {
                        if (split || isViewReply) {
                            item(key = "sort") {
                                FeedReplySortCard(
                                    replyCount = viewModel.replyCount,
                                    selected = selected,
                                    enabled = false,
                                    updateSortReply = ::setReplyType,
                                )
                            }
                        }
                        repeat(replySkeletonCount) { index ->
                            item(key = "replySkeleton:$index", contentType = "skeleton") {
                                SkeletonCard(modifier = Modifier.padding(bottom = 10.dp), type = SkeletonType.REPLY)
                            }
                        }
                    }
                    val state = viewModel.feedState
                    if (state is LoadingState.Success) {
                        val response = state.response
                        // 排序随评论区滚动，避免吸顶到状态栏下方并被顶栏重复采样。
                        item(key = "sort") {
                            if (response.isVoteFeed) {
                                val preferences = LocalUserPreferences.current
                                val vote = response.vote
                                val target = if (preferences.isLogin && !state.isPublic) {
                                    vote?.commentTarget(id, preferences.accountRevision)
                                } else null
                                VoteCommentsHeader(
                                    count = viewModel.replyCount,
                                    onWriteComment = target?.let { destination ->
                                        {
                                            if (vote?.commentTarget(id, destination.accountRevision) == destination) {
                                                launchEditor(destination.editorIntent(context))
                                            }
                                        }
                                    },
                                )
                            } else FeedReplySortCard(
                                replyCount = viewModel.replyCount,
                                selected = if (isQuestion) viewModel.answerSort.ordinal else selected,
                                isQuestion = isQuestion,
                                updateSortReply = { index ->
                                    if (shouldShowSortCard) {
                                        replyListState.requestScrollToItem(replyStartIndex)
                                    }
                                    if (isQuestion) {
                                        viewModel.changeAnswerSort(AnswerSort.entries[index])
                                    } else {
                                        setReplyType(index)
                                        viewModel.refresh()
                                    }
                                },
                            )
                        }

                        val isFavoriteReply: (HomeFeedResponse.Data) -> Boolean = { reply ->
                            !reply.id.isNullOrBlank() && reply.id in favoriteReplyIds
                        }

                        val canPinReply =
                            currentPreferences.isLogin &&
                                !state.isPublic &&
                                !response.isVoteFeed &&
                                !response.isQuestionFeed &&
                                response.uid == currentPreferences.uid
                        val onToggleReplyTop: ((HomeFeedResponse.Data) -> Unit)? = if (canPinReply) {
                            { reply ->
                                if (!viewModel.updatingReplyTop) {
                                    if (viewModel.hasOtherPinnedReply(reply.id)) {
                                        pendingPinReplaceReply = reply
                                    } else {
                                        viewModel.toggleReplyTop(reply)
                                    }
                                }
                            }
                        } else {
                            null
                        }

                        if (viewModel.listType == "lastupdate_desc") {
                            visibleTopReply?.let { reply ->
                                item(key = "topReplyRows") {
                                    FeedReplyCard(
                                        data = reply,
                                        isPinned = reply.id != null && reply.id == viewModel.topId,
                                        onViewUser = onViewUser,
                                        onShowTotalReply = ::onShowTotalReply,
                                        onOpenLink = onOpenLink,
                                        onCopyText = onCopyText,
                                        onReport = onReport,
                                        onLike = viewModel::onLike,
                                        onDelete = { id, deleteType, frid ->
                                            viewModel.onDelete(id, deleteType, frid)
                                        },
                                        onBlockUser = { uid, frid ->
                                            viewModel.frid = frid
                                            viewModel.onBlockUser(uid)
                                        },
                                        onReply = { rid, uid, username, frid ->
                                            viewModel.replyId = rid
                                            viewModel.replyUid = uid
                                            viewModel.replyName = username
                                            viewModel.frid = frid
                                            viewModel.replyType = "reply"
                                            launchReply()
                                        },
                                        onToggleTop = onToggleReplyTop?.let { toggle -> { toggle(reply) } },
                                        isFavoriteReply = isFavoriteReply,
                                        onToggleReplyFavorite = viewModel::toggleReplyFavorite,
                                    )
                                }
                            }

                            visibleReplyMe?.let { reply ->
                                item(key = "replyMeRows") {
                                    FeedReplyCard(
                                        data = reply,
                                        isPinned = reply.id != null && reply.id == viewModel.topId,
                                        onViewUser = onViewUser,
                                        onShowTotalReply = ::onShowTotalReply,
                                        onOpenLink = onOpenLink,
                                        onCopyText = onCopyText,
                                        onReport = onReport,
                                        onLike = viewModel::onLike,
                                        onDelete = { id, deleteType, frid ->
                                            viewModel.onDelete(id, deleteType, frid)
                                        },
                                        onBlockUser = { uid, frid ->
                                            viewModel.frid = frid
                                            viewModel.onBlockUser(uid)
                                        },
                                        onReply = { rid, uid, username, frid ->
                                            viewModel.replyId = rid
                                            viewModel.replyUid = uid
                                            viewModel.replyName = username
                                            viewModel.frid = frid
                                            viewModel.replyType = "reply"
                                            launchReply()
                                        },
                                        onToggleTop = onToggleReplyTop?.let { toggle -> { toggle(reply) } },
                                        isFavoriteReply = isFavoriteReply,
                                        onToggleReplyFavorite = viewModel::toggleReplyFavorite,
                                    )
                                }
                            }
                        }

                        if (coinReplyCount > 0) {
                            item(key = "coinReplyFoldBar") {
                                CoinReplyFoldBar(
                                    count = coinReplyCount,
                                    expanded = showCoinReplies,
                                    onToggle = rememberHapticClick { viewModel.toggleCoinReplies() },
                                )
                            }
                        }

                        ItemCard(
                            loadingState = displayedLoadingState,
                            loadMore = viewModel::loadMore,
                            isEnd = viewModel.stopAutomaticLoading,
                            isVoteCommentList = response.isVoteFeed,
                            showLoadingSkeletons = showEntrySkeletons,
                            loadingSkeletonCount = replySkeletonCount,
                            contentFilter = ContentFilterEngine.EMPTY,
                            isPinnedReply = { it.id != null && it.id == viewModel.topId },
                            onToggleReplyTop = onToggleReplyTop,
                            isFavoriteReply = isFavoriteReply,
                            onToggleReplyFavorite = viewModel::toggleReplyFavorite,
                            onViewUser = onViewUser,
                            onViewFeed = onViewFeed,
                            onOpenLink = onOpenLink,
                            onCopyText = onCopyText,
                            onShowTotalReply = ::onShowTotalReply,
                            onReport = onReport,
                            onLike = viewModel::onLike,
                            onDelete = { id, deleteType, frid ->
                                viewModel.onDelete(id, deleteType, frid)
                            },
                            onBlockUser = { uid, frid ->
                                viewModel.frid = frid
                                viewModel.onBlockUser(uid)
                            },
                            onFollowUser = viewModel::onFollowUser,
                            onReply = { rid, uid, username, frid ->
                                viewModel.replyId = rid
                                viewModel.replyUid = uid
                                viewModel.replyName = username
                                viewModel.frid = frid
                                viewModel.replyType = "reply"
                                launchReply()
                            },
                        )

                        FooterCard(
                            footerState = viewModel.footerState,
                            loadMore = viewModel::loadMore,
                            isFeed = true,
                        )
                    }
                }
            }
        }

        viewModel.replyThreadId?.let { threadId ->
            FeedReplySheet(
                viewModel = viewModel,
                threadId = threadId,
                onDismiss = viewModel::closeReplyThread,
                onViewUser = onViewUser,
                onViewFeed = onViewFeed,
                onOpenLink = openLink,
                onReport = onReport,
                onLaunchReply = ::launchReply,
            )
        }
    }
    FeedCollectionDialog(viewModel.collections)
    if (confirmDelete && ownFeed) {
        MiuixAlertDialog(
            onDismissRequest = { confirmDelete = false },
            dismissEnabled = !viewModel.deletingFeed,
            title = { Text(stringResource(R.string.feed_delete_title)) },
            text = { Text(stringResource(R.string.feed_delete_summary)) },
            dismissButton = {
                MiuixDialogButton(
                    onClick = { confirmDelete = false },
                    enabled = !viewModel.deletingFeed,
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                MiuixDialogButton(
                    onClick = viewModel::deleteOwnFeed,
                    dismissOnClick = false,
                    enabled = !viewModel.deletingFeed,
                    destructive = true,
                ) {
                    Text(stringResource(if (viewModel.deletingFeed) R.string.status_deleting else R.string.menu_delete))
                }
            },
        )
    }
    pendingPinReplaceReply?.let { pendingReply ->
        MiuixAlertDialog(
            onDismissRequest = { pendingPinReplaceReply = null },
            dismissEnabled = !viewModel.updatingReplyTop,
            title = { Text(stringResource(R.string.feed_reply_pin_replace_title)) },
            text = { Text(stringResource(R.string.feed_reply_pin_replace_summary)) },
            dismissButton = {
                MiuixDialogButton(
                    onClick = { pendingPinReplaceReply = null },
                    enabled = !viewModel.updatingReplyTop,
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                MiuixDialogButton(
                    onClick = {
                        pendingPinReplaceReply = null
                        viewModel.toggleReplyTop(pendingReply)
                    },
                    enabled = !viewModel.updatingReplyTop,
                ) {
                    Text(stringResource(R.string.action_confirm))
                }
            },
        )
    }
    viewModel.toastText?.let {
        viewModel.resetToastText()
        context.makeToast(it)
    }
}

@Composable
private fun CoinReplyFoldBar(
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val horizontal = LocalDetailReplyHorizontalPadding.current ?: FEED_REPLY_HORIZONTAL_PADDING
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .squircleClip(20.dp)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(horizontal = horizontal, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = MiuixIconVectors.collapseList,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Text(
            text = pluralStringResource(
                id = if (expanded) R.plurals.feed_coin_replies_expanded else R.plurals.feed_coin_replies_folded,
                count = count,
                count,
            ),
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Text(
            text = stringResource(if (expanded) R.string.action_collapse else R.string.action_expand),
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.primary,
        )
    }
}

private inline fun <reified T : Parcelable> Intent.getParcelableExtraCompat(key: String): T? {
    return if (SDK_INT >= 33) {
        getParcelableExtra(key, T::class.java)
    } else {
        @Suppress("DEPRECATION") getParcelableExtra(key)
    }
}
