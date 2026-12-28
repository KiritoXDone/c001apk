package com.example.c001apk.compose.ui.component

import com.example.c001apk.compose.ui.contentfilter.FilteredContentNotice
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed as listItemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.*
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed as gridItemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.logic.filter.ContentFilterEngine
import com.example.c001apk.compose.logic.filter.FilterScope
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.model.purchasePriceSummary
import com.example.c001apk.compose.logic.model.receivedLike
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.base.LikeType
import com.example.c001apk.compose.ui.component.cards.AppCard
import com.example.c001apk.compose.ui.component.cards.AppCardType
import com.example.c001apk.compose.ui.component.cards.CarouselCard
import com.example.c001apk.compose.ui.component.cards.CollectionCard
import com.example.c001apk.compose.ui.component.cards.FeedCard
import com.example.c001apk.compose.ui.component.cards.FeedReplyCard
import com.example.c001apk.compose.ui.component.cards.HeadCard
import com.example.c001apk.compose.ui.component.cards.IconLinkGridCard
import com.example.c001apk.compose.ui.component.cards.IconMiniGridCard
import com.example.c001apk.compose.ui.component.cards.IconMiniScrollCard
import com.example.c001apk.compose.ui.component.cards.IconScrollCard
import com.example.c001apk.compose.ui.component.cards.ImageSquareScrollCard
import com.example.c001apk.compose.ui.component.cards.ImageTextGridCard
import com.example.c001apk.compose.ui.component.cards.ImageTextScrollCard
import com.example.c001apk.compose.ui.component.cards.LikedContentPreviewCard
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.ui.component.cards.LocalDetailComments
import com.example.c001apk.compose.ui.component.cards.SkeletonCard
import com.example.c001apk.compose.ui.component.cards.SkeletonType
import com.example.c001apk.compose.ui.component.cards.MessageCard
import com.example.c001apk.compose.ui.component.cards.NotificationCard
import com.example.c001apk.compose.ui.component.cards.PersonalReplyCard
import com.example.c001apk.compose.ui.component.cards.ProductConfigListCard
import com.example.c001apk.compose.ui.component.cards.ProductListCard
import com.example.c001apk.compose.ui.component.cards.PurchasePriceSummaryCard
import com.example.c001apk.compose.ui.component.cards.ReceivedLikeCard
import com.example.c001apk.compose.ui.component.cards.TextCard
import com.example.c001apk.compose.ui.component.cards.TitleCard
import com.example.c001apk.compose.ui.component.cards.VoteCommentCard
import com.example.c001apk.compose.util.ReportType
import top.yukonga.miuix.kmp.basic.HorizontalDivider

enum class FeedListCardStyle {
    DEFAULT,
    SENT_REPLIES,
    RECEIVED_REPLIES,
    LIKED_PREVIEWS,
}

/** Created by bggRGjQaUbCoE on 2024/6/10 */
fun LazyListScope.ItemCard(
    loadingState: LoadingState<List<HomeFeedResponse.Data>>,
    loadMore: () -> Unit,
    isEnd: Boolean,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onShowTotalReply: ((String, String, String?) -> Unit)? = null,
    isHomeFeed: Boolean = false,
    onReport: ((String, ReportType) -> Unit)? = null,
    isTotalReply: Boolean = false,
    isReply2Reply: Boolean = false,
    onViewFFFList: ((String?, String, String?, String?) -> Unit)? = null,
    onLike: ((String, Int, LikeType) -> Unit)? = null,
    onRemoveFromCollection: ((String) -> Unit)? = null,
    removingFromCollection: Set<String> = emptySet(),
    onDelete: ((String, LikeType, String?) -> Unit)? = null,
    onBlockUser: (String, String?) -> Unit,
    onFollowUser: ((String, Int) -> Unit)? = null,
    onHandleRecent: ((String, String, String, Int) -> Unit)? = null,
    onHandleMessage: ((String, Int) -> Unit)? = null,
    onViewChat: ((String, String, String) -> Unit)? = null,
    onDeleteNotice: ((String) -> Unit)? = null,
    onReply: ((String, String, String, String?) -> Unit)? = null,
    isPinnedReply: (HomeFeedResponse.Data) -> Boolean = { false },
    onToggleReplyTop: ((HomeFeedResponse.Data) -> Unit)? = null,
    isFavoriteReply: (HomeFeedResponse.Data) -> Boolean = { false },
    onToggleReplyFavorite: ((HomeFeedResponse.Data) -> Unit)? = null,
    productConfigRows: List<HomeFeedResponse.ProductConfig> = emptyList(),
    selectedProductConfigIds: Set<String> = emptySet(),
    onViewProductConfig: ((HomeFeedResponse.ProductConfig) -> Unit)? = null,
    onToggleProductConfigComparison: ((HomeFeedResponse.ProductConfig) -> Unit)? = null,
    onShowProductConfigComparison: (() -> Unit)? = null,
    onShowGlobalProductComparison: (() -> Unit)? = null,
    onToggleProductEntityComparison: ((HomeFeedResponse.Entities) -> Unit)? = null,
    isVoteCommentList: Boolean = false,
    showLoadingSkeletons: Boolean = true,
    loadingSkeletonCount: Int = 4,
    contentFilter: ContentFilterEngine = ContentFilterEngine.EMPTY,
) {

    when (loadingState) {
        LoadingState.Loading -> {
            if (showLoadingSkeletons) {
                repeat(loadingSkeletonCount) { index ->
                    item(key = "loadingSkeleton:$index", contentType = "skeleton") {
                        val isDetail = LocalDetailComments.current
                        val isReply = isDetail || isTotalReply || isReply2Reply || onReply != null || isVoteCommentList
                        SkeletonCard(
                            modifier = Modifier
                                .padding(horizontal = if (isDetail) 0.dp else 12.dp)
                                .padding(bottom = 10.dp),
                            type = if (isReply) SkeletonType.REPLY else SkeletonType.FEED,
                        )
                    }
                }
            }
        }
        LoadingState.Empty,
        is LoadingState.Error -> {
            item(key = "loadingState") {
                Box(modifier = Modifier.fillParentMaxSize()) {
                    LoadingCard(
                        modifier = Modifier.align(Alignment.Center).padding(horizontal = 12.dp),
                        state = loadingState,
                        onClick = loadMore,
                    )
                }
            }
        }

        is LoadingState.Success -> {
            val entries =
                if (contentFilter.shouldHideFiltered) {
                    loadingState.response.withIndex().filterNot { (_, item) -> contentFilter.shouldHide(item) }
                } else {
                    loadingState.response.withIndex().toList()
                }
            if (entries.isEmpty()) {
                if (!isEnd) {
                    item(key = "hiddenLoadMore") {
                        LaunchedEffect(entries.size) { loadMore() }
                    }
                }
            } else {
                listItemsIndexed(
                    items = entries,
                    key = { _, entry -> entry.value.entityId + entry.value.dateline + entry.value.fuid + entry.value.likeUid },
                    contentType = { _, entry -> feedItemContentType(entry.value) },
                ) { visibleIndex, entry ->
                    FeedListEntry(
                        item = entry.value,
                        index = entry.index,
                        onViewUser = onViewUser,
                        onViewFeed = onViewFeed,
                        onOpenLink = onOpenLink,
                        onCopyText = onCopyText,
                        onShowTotalReply = onShowTotalReply,
                        isVoteCommentList = isVoteCommentList,
                        isHomeFeed = isHomeFeed,
                        onReport = onReport,
                        isTotalReply = isTotalReply,
                        isReply2Reply = isReply2Reply,
                        onViewFFFList = onViewFFFList,
                        onLike = onLike,
                        onDelete = onDelete,
                        onRemoveFromCollection = onRemoveFromCollection,
                        removingFromCollection = removingFromCollection,
                        onBlockUser = onBlockUser,
                        onFollowUser = onFollowUser,
                        onHandleRecent = onHandleRecent,
                        onHandleMessage = onHandleMessage,
                        onViewChat = onViewChat,
                        onDeleteNotice = onDeleteNotice,
                        onReply = onReply,
                        isPinnedReply = isPinnedReply,
                        onToggleReplyTop = onToggleReplyTop,
                        isFavoriteReply = isFavoriteReply,
                        onToggleReplyFavorite = onToggleReplyFavorite,
                        productConfigRows = productConfigRows,
                        selectedProductConfigIds = selectedProductConfigIds,
                        onViewProductConfig = onViewProductConfig,
                        onToggleProductConfigComparison = onToggleProductConfigComparison,
                        onShowProductConfigComparison = onShowProductConfigComparison,
                        onShowGlobalProductComparison = onShowGlobalProductComparison,
                        onToggleProductEntityComparison = onToggleProductEntityComparison,
                    )
                    if (visibleIndex == entries.lastIndex && !isEnd) {
                        LaunchedEffect(entries.size) { loadMore() }
                    }
                }
            }
        }
    }
}

@Composable
fun FeedListEntry(
    item: HomeFeedResponse.Data,
    index: Int,
    isReceivedLikeList: Boolean = false,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onShowTotalReply: ((String, String, String?) -> Unit)? = null,
    isHomeFeed: Boolean = false,
    onReport: ((String, ReportType) -> Unit)? = null,
    isTotalReply: Boolean = false,
    isReply2Reply: Boolean = false,
    onViewFFFList: ((String?, String, String?, String?) -> Unit)? = null,
    onLike: ((String, Int, LikeType) -> Unit)? = null,
    onRemoveFromCollection: ((String) -> Unit)? = null,
    removingFromCollection: Set<String> = emptySet(),
    onDelete: ((String, LikeType, String?) -> Unit)? = null,
    onBlockUser: (String, String?) -> Unit,
    onFollowUser: ((String, Int) -> Unit)? = null,
    onEditRemark: ((String, String) -> Unit)? = null,
    onHandleRecent: ((String, String, String, Int) -> Unit)? = null,
    onHandleMessage: ((String, Int) -> Unit)? = null,
    onViewChat: ((String, String, String) -> Unit)? = null,
    onDeleteNotice: ((String) -> Unit)? = null,
    onReply: ((String, String, String, String?) -> Unit)? = null,
    isPinnedReply: (HomeFeedResponse.Data) -> Boolean = { false },
    onToggleReplyTop: ((HomeFeedResponse.Data) -> Unit)? = null,
    isFavoriteReply: (HomeFeedResponse.Data) -> Boolean = { false },
    onToggleReplyFavorite: ((HomeFeedResponse.Data) -> Unit)? = null,
    productConfigRows: List<HomeFeedResponse.ProductConfig> = emptyList(),
    selectedProductConfigIds: Set<String> = emptySet(),
    onViewProductConfig: ((HomeFeedResponse.ProductConfig) -> Unit)? = null,
    onToggleProductConfigComparison: ((HomeFeedResponse.ProductConfig) -> Unit)? = null,
    onShowProductConfigComparison: (() -> Unit)? = null,
    onShowGlobalProductComparison: (() -> Unit)? = null,
    onToggleProductEntityComparison: ((HomeFeedResponse.Entities) -> Unit)? = null,
    isVoteCommentList: Boolean = false,
    cardStyle: FeedListCardStyle = FeedListCardStyle.DEFAULT,
) {
    val receivedLike = remember(item, isReceivedLikeList) {
        if (isReceivedLikeList) item.receivedLike() else null
    }
    if ((item.entityType != "feed_reply" || receivedLike != null) &&
        FilteredContentNotice(item)) return
    if (receivedLike != null) {
        ReceivedLikeCard(receivedLike, onViewUser, onOpenLink, onCopyText)
        return
    }
    if (cardStyle == FeedListCardStyle.LIKED_PREVIEWS &&
        (item.entityType == "feed" || item.entityType == "feed_reply")
    ) {
        if (item.entityType == "feed_reply" && FilteredContentNotice(item, FilterScope.COMMENT)) return
        LikedContentPreviewCard(
            data = item,
            onViewUser = onViewUser,
            onViewFeed = onViewFeed,
            onOpenLink = onOpenLink,
            onCopyText = onCopyText,
            onReport = onReport,
            onDelete = onDelete,
            onBlockUser = { onBlockUser(it, null) },
        )
        return
    }
    if (item.entityType == "feed_reply" &&
        (cardStyle == FeedListCardStyle.SENT_REPLIES || cardStyle == FeedListCardStyle.RECEIVED_REPLIES)
    ) {
        PersonalReplyCard(
            data = item,
            isSent = cardStyle == FeedListCardStyle.SENT_REPLIES,
            onViewUser = onViewUser,
            onOpenLink = onOpenLink,
            onCopyText = onCopyText,
            onReport = onReport,
            onLike = onLike,
            onDelete = onDelete,
            onBlockUser = { onBlockUser(it, null) },
        )
        return
    }
    when (val type = item.entityType) {
        "card" ->
            when (item.entityTemplate) {
                "subTabFeedCard6" -> item.purchasePriceSummary()?.let {
                    PurchasePriceSummaryCard(it, onViewFeed, Modifier.padding(horizontal = 12.dp))
                }

                "imageCarouselCard_1" ->
                    CarouselCard(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        entities = item.entities,
                        onOpenLink = onOpenLink,
                    )

                "headCard" ->
                    HeadCard(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        title = item.title.orEmpty(),
                        description = item.description.orEmpty(),
                    )

                "iconLinkGridCard" ->
                    IconLinkGridCard(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        entities = item.entities,
                        onOpenLink = onOpenLink,
                    )

                "iconMiniScrollCard" ->
                    IconMiniScrollCard(
                        data = item,
                        onOpenLink = onOpenLink,
                    )

                "iconMiniGridCard" ->
                    IconMiniGridCard(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        data = item,
                        onOpenLink = onOpenLink,
                    )

                "imageSquareScrollCard" ->
                    ImageSquareScrollCard(
                        entities = item.entities,
                        onOpenLink = onOpenLink,
                    )

                "titleCard" ->
                    TitleCard(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        url = item.url.orEmpty(),
                        title = item.title.orEmpty(),
                        onOpenLink = onOpenLink,
                    )

                "iconScrollCard" ->
                    IconScrollCard(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        data = item,
                        onOpenLink = onOpenLink,
                    )

                "imageTextScrollCard" ->
                    ImageTextScrollCard(
                        data = item,
                        onOpenLink = onOpenLink,
                    )

                "imageTextGridCard" ->
                    ImageTextGridCard(
                        data = item,
                        onOpenLink = onOpenLink,
                    )

                "productConfigList" ->
                    if (productConfigRows.isNotEmpty()) {
                        ProductConfigListCard(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            data = item,
                            configRows = productConfigRows,
                            selectedCompareIds = selectedProductConfigIds,
                            onViewConfig = { onViewProductConfig?.invoke(it) },
                            onToggleCompare = {
                                onToggleProductConfigComparison?.invoke(it)
                            },
                            onShowComparison = {
                                onShowProductConfigComparison?.invoke()
                            },
                            onShowGlobalComparison = {
                                onShowGlobalProductComparison?.invoke()
                            },
                        )
                    }

                "listCard" ->
                    ProductListCard(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        data = item,
                        onOpenLink = onOpenLink,
                        selectedCompareIds = selectedProductConfigIds,
                        onToggleCompare = {
                            onToggleProductEntityComparison?.invoke(it)
                        },
                    )

                "noMoreDataCard" ->
                    TextCard(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        text = item.title.orEmpty(),
                    )
            }

        "feed" -> if (isVoteCommentList) {
            VoteCommentCard(
                data = item,
                onViewUser = onViewUser,
                onViewFeed = onViewFeed,
                onOpenLink = onOpenLink,
                onCopyText = onCopyText,
                onReport = onReport,
                onLike = onLike,
                onDelete = onDelete,
                onBlockUser = { uid -> onBlockUser(uid, null) },
            )
        } else {
            FeedCard(
                modifier = Modifier.padding(horizontal = 12.dp),
                data = item,
                onViewUser = onViewUser,
                onViewFeed = onViewFeed,
                isFeedContent = false,
                onRemoveFromCollection = onRemoveFromCollection?.let { remove -> { remove(item.id.orEmpty()) } },
                removingFromCollection = item.id in removingFromCollection,
                onOpenLink = onOpenLink,
                onCopyText = onCopyText,
                onReport = onReport,
                onLike = onLike,
                onDelete = onDelete,
                onBlockUser = { uid ->
                    onBlockUser(uid, null)
                },
            )
        }

        "feed_reply" -> {
            FeedReplyCard(
                data = item,
                onViewUser = onViewUser,
                onShowTotalReply = onShowTotalReply,
                onOpenLink = onOpenLink,
                onCopyText = onCopyText,
                onReport = onReport,
                isTotalReply = isTotalReply,
                isTopReply = isTotalReply && index == 0,
                isPinned = isPinnedReply(item),
                onLike = onLike,
                onDelete = onDelete,
                onBlockUser = onBlockUser,
                isReply2Reply = if (index == 0) isReply2Reply else false,
                onReply = onReply,
                onToggleTop = onToggleReplyTop?.let { toggle -> { toggle(item) } },
                isFavoriteReply = isFavoriteReply,
                onToggleReplyFavorite = onToggleReplyFavorite,
            )
            if (
                item.fetchType == "feed_reply" &&
                    !com.example.c001apk.compose.ui.component.cards.LocalDetailComments.current
            )
                HorizontalDivider()
        }

        "apk",
        "product",
        "user",
        "topic",
        "contacts",
        "recentHistory" ->
            AppCard(
                data = item,
                onOpenLink = onOpenLink,
                appCardType =
                    when (type) {
                        "apk" -> AppCardType.APP
                        "product" -> AppCardType.PRODUCT
                        "user" -> AppCardType.USER
                        "topic" -> AppCardType.TOPIC
                        "contacts" -> AppCardType.CONTACTS
                        "recentHistory" -> AppCardType.RECENT
                        else -> throw IllegalArgumentException("invalid type: $type")
                    },
                isHomeFeed = isHomeFeed,
                onViewUser = onViewUser,
                onFollowUser = onFollowUser,
                onEditRemark = onEditRemark,
                onHandleRecent = onHandleRecent,
            )

        "notification" ->
            NotificationCard(
                data = item,
                onViewUser = onViewUser,
                onOpenLink = onOpenLink,
                onReport = onReport,
                onDeleteNotice = onDeleteNotice,
            )

        "message" ->
            MessageCard(
                modifier = Modifier.padding(horizontal = 12.dp),
                data = item,
                onOpenLink = onOpenLink,
                onViewUser = onViewUser,
                onHandleMessage = onHandleMessage,
                onViewChat = onViewChat,
            )

        "collection" ->
            CollectionCard(
                modifier = Modifier.padding(horizontal = 12.dp),
                data = item,
                onViewFFFList = onViewFFFList,
            )
    }
}

fun LazyStaggeredGridScope.GridItemCard(
    loadingState: LoadingState<List<HomeFeedResponse.Data>>,
    isReceivedLikeList: Boolean = false,
    loadMore: () -> Unit,
    isEnd: Boolean,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    isHomeFeed: Boolean = false,
    onReport: ((String, ReportType) -> Unit)? = null,
    onViewFFFList: ((String?, String, String?, String?) -> Unit)? = null,
    onLike: ((String, Int, LikeType) -> Unit)? = null,
    onDelete: ((String, LikeType, String?) -> Unit)? = null,
    onBlockUser: (String, String?) -> Unit,
    onFollowUser: ((String, Int) -> Unit)? = null,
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
    cardStyle: FeedListCardStyle = FeedListCardStyle.DEFAULT,
    contentFilter: ContentFilterEngine = ContentFilterEngine.EMPTY,
) {

    when (loadingState) {
        LoadingState.Loading -> {
            val isReplyList = cardStyle == FeedListCardStyle.SENT_REPLIES ||
                cardStyle == FeedListCardStyle.RECEIVED_REPLIES
            repeat(6) { index ->
                item(
                    key = "loadingSkeleton:$index",
                    contentType = "skeleton",
                    span = if (isReceivedLikeList || isReplyList) {
                        StaggeredGridItemSpan.FullLine
                    } else {
                        StaggeredGridItemSpan.SingleLane
                    },
                ) {
                    SkeletonCard(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        type = if (cardStyle == FeedListCardStyle.DEFAULT) SkeletonType.FEED else SkeletonType.REPLY,
                    )
                }
            }
        }
        LoadingState.Empty,
        is LoadingState.Error -> {
            item(key = "loadingState", span = StaggeredGridItemSpan.FullLine) {
                Box(modifier = Modifier.heightIn(min = 360.dp)) {
                    LoadingCard(
                        modifier = Modifier.align(Alignment.Center).padding(horizontal = 12.dp),
                        state = loadingState,
                        onClick = loadMore,
                    )
                }
            }
        }

        is LoadingState.Success -> {
            val entries =
                if (contentFilter.shouldHideFiltered) {
                    loadingState.response.withIndex().filterNot { (_, item) -> contentFilter.shouldHide(item) }
                } else {
                    loadingState.response.withIndex().toList()
                }
            if (entries.isEmpty()) {
                if (!isEnd) {
                    item(key = "hiddenLoadMore", span = StaggeredGridItemSpan.FullLine) {
                        LaunchedEffect(loadingState.response.size) { loadMore() }
                    }
                }
            } else {
                gridItemsIndexed(
                    items = entries,
                    key = { _, entry -> "${entry.value.entityType}:${entry.value.id ?: entry.value.entityId}:${entry.index}" },
                    contentType = { _, entry -> feedItemContentType(entry.value) },
                    span = { _, entry ->
                        val item = entry.value
                        if (cardStyle == FeedListCardStyle.LIKED_PREVIEWS && item.entityType == "feed_reply") {
                            StaggeredGridItemSpan.SingleLane
                        } else if (isReceivedLikeList) StaggeredGridItemSpan.FullLine
                        else if (item.entityType in SINGLE_LANE_ENTITY_TYPES)
                            StaggeredGridItemSpan.SingleLane
                        else StaggeredGridItemSpan.FullLine
                    },
                ) { visibleIndex, entry ->
                    FeedListEntry(
                        isReceivedLikeList = isReceivedLikeList,
                        cardStyle = cardStyle,
                        item = entry.value,
                        index = entry.index,
                        onViewUser = onViewUser,
                        onViewFeed = onViewFeed,
                        onOpenLink = onOpenLink,
                        onCopyText = onCopyText,
                        isHomeFeed = isHomeFeed,
                        onReport = onReport,
                        onViewFFFList = onViewFFFList,
                        onLike = onLike,
                        onDelete = onDelete,
                        onBlockUser = onBlockUser,
                        onFollowUser = onFollowUser,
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
                    )
                    if (visibleIndex == entries.lastIndex && !isEnd) {
                        LaunchedEffect(loadingState.response.size) { loadMore() }
                    }
                }
            }
        }
    }
}

private val SINGLE_LANE_ENTITY_TYPES =
    setOf(
        "feed",
        "apk",
        "product",
        "user",
        "topic",
        "contacts",
        "recentHistory",
        "collection",
    )

private fun feedItemContentType(item: HomeFeedResponse.Data): Any =
    if (item.entityType == "card") "card:${item.entityTemplate.orEmpty()}"
    else item.entityType.orEmpty()
