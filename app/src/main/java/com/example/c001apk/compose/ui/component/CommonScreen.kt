package com.example.c001apk.compose.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.isVisible
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.state.FooterState
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.base.BaseViewModel
import com.example.c001apk.compose.ui.contentfilter.rememberContentFilter
import com.example.c001apk.compose.util.ReportType
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/** Created by bggRGjQaUbCoE on 2024/6/10 */
@Composable
fun CommonScreen(
    viewModel: BaseViewModel,
    refreshState: Boolean?,
    resetRefreshState: () -> Unit,
    paddingValues: PaddingValues = PaddingValues(),
    needTopPadding: Boolean = false,
    listHeader: (@Composable () -> Unit)? = null,
    listTopSpacing: Dp = 12.dp,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    isHomeFeed: Boolean = false,
    onReport: ((String, ReportType) -> Unit)? = null,
    onViewFFFList: ((String?, String, String?, String?) -> Unit)? = null,
    onEditRemark: ((String, String) -> Unit)? = null,
    onHandleRecent: ((String, String, String, Int) -> Unit)? = null,
    onHandleMessage: ((String, Int) -> Unit)? = null,
    onViewChat: ((String, String, String) -> Unit)? = null,
    onDeleteNotice: ((String) -> Unit)? = null,
    productConfigRows: List<HomeFeedResponse.ProductConfig> = emptyList(),
    selectedProductConfigIds: Set<String> = emptySet(),
    onViewProductConfig: ((HomeFeedResponse.ProductConfig) -> Unit)? = null,
    onToggleProductConfigComparison: ((HomeFeedResponse.ProductConfig) -> Unit)? = null,
    onShowProductConfigComparison: (() -> Unit)? = null,
    onShowGlobalProductComparison: (() -> Unit)? = null,
    onToggleProductEntityComparison: ((HomeFeedResponse.Entities) -> Unit)? = null,
    listModifier: Modifier = Modifier,
    displayState: LoadingState<List<HomeFeedResponse.Data>> = viewModel.loadingState,
    isReceivedLikeList: Boolean = false,
    cardStyle: FeedListCardStyle = FeedListCardStyle.DEFAULT,
) {

    val view = LocalView.current
    val layoutDirection = LocalLayoutDirection.current
    val contentFilter = rememberContentFilter()
    val contentTopPadding =
        listTopSpacing +
            LocalTabContentPadding.current.calculateTopPadding() +
            if (needTopPadding) paddingValues.calculateTopPadding() else 0.dp
    val lazyListState = rememberLazyStaggeredGridState()
    val hasHeader = listHeader != null
    var hadHeader by remember { mutableStateOf(hasHeader) }
    if (hasHeader != hadHeader) {
        // 页首异步插入内容时保留顶部；已滚动的列表继续由原生布局锚定当前条目。
        val revealHeader = hasHeader && !lazyListState.canScrollBackward
        SideEffect {
            if (revealHeader) lazyListState.requestScrollToItem(0)
            hadHeader = hasHeader
        }
    }
    TopBarScrollEffect { lazyListState.animateScrollToItem(0) }

    LaunchedEffect(refreshState) {
        if (refreshState == true) {
            resetRefreshState()
            if (view.isVisible) {
                viewModel.refresh()
                lazyListState.scrollToItem(0)
            }
        }
    }

    PullToRefresh(
        modifier =
            Modifier.padding(
                start = paddingValues.calculateLeftPadding(layoutDirection),
                end = paddingValues.calculateRightPadding(layoutDirection),
            ),
        isRefreshing = viewModel.isRefreshing,
        onRefresh = viewModel::refresh,
        refreshTexts = pullToRefreshTexts(),
        contentPadding =
            PaddingValues(
                top = contentTopPadding,
            ),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val scale = LocalDensity.current.fontScale.coerceIn(1f, 2f)
            val columns = ReadingLayout.columns(maxWidth.value, scale)
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(columns),
                modifier = listModifier.fillMaxSize()
                    .categoryTabScroll(lazyListState) {
                        !hasHeader || lazyListState.firstVisibleItemIndex > 0
                    }
                    .scrollEndHaptic(),
                contentPadding =
                    PaddingValues(
                        top = contentTopPadding,
                        bottom = 24.dp + paddingValues.calculateBottomPadding(),
                    ),
                verticalItemSpacing = 12.dp,
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                state = lazyListState,
            ) {
                if (listHeader != null) {
                    item(key = "listHeader", contentType = "listHeader", span = StaggeredGridItemSpan.FullLine) { listHeader() }
                }
                GridItemCard(
                    isReceivedLikeList = isReceivedLikeList,
                    cardStyle = cardStyle,
                    loadingState = displayState,
                    loadMore = viewModel::loadMore,
                    isEnd = viewModel.stopAutomaticLoading,
                    onViewUser = onViewUser,
                    onViewFeed = onViewFeed,
                    onOpenLink = onOpenLink,
                    onCopyText = onCopyText,
                    isHomeFeed = isHomeFeed,
                    onReport = onReport,
                    onViewFFFList = onViewFFFList,
                    onLike = viewModel::onLike,
                    onDelete = { id, deleteType, _ ->
                        viewModel.onDelete(id, deleteType)
                    },
                    onBlockUser = { uid, _ ->
                        viewModel.onBlockUser(uid)
                    },
                    onFollowUser = viewModel::onFollowUser,
                    onEditRemark = onEditRemark,
                    onHandleRecent = onHandleRecent,
                    onHandleMessage = onHandleMessage,
                    onViewChat = onViewChat,
                    onDeleteNotice = onDeleteNotice,
                    productConfigRows = productConfigRows,
                    selectedProductConfigIds = selectedProductConfigIds,
                    onViewProductConfig = onViewProductConfig,
                    onToggleProductConfigComparison = onToggleProductConfigComparison,
                    onShowProductConfigComparison = onShowProductConfigComparison,
                    onShowGlobalProductComparison = onShowGlobalProductComparison,
                    onToggleProductEntityComparison = onToggleProductEntityComparison,
                    contentFilter = contentFilter,
                )

                val footer = viewModel.footerState
                if (displayState is LoadingState.Success && footer != FooterState.Success) {
                    item(key = "footer", contentType = "footer", span = StaggeredGridItemSpan.FullLine) {
                        PaginationFooter(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            footerState = footer,
                            loadMore = viewModel::loadMore,
                        )
                    }
                }
            }
        }
    }
}
