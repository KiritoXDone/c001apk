package com.example.c001apk.compose.ui.feed

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import com.example.c001apk.compose.logic.model.FeedAiSummaryState
import com.example.c001apk.compose.logic.model.FeedArticleContentBean
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.base.LikeType
import com.example.c001apk.compose.ui.component.ArticleItem
import com.example.c001apk.compose.ui.component.GalleryThumbnailRegistry
import com.example.c001apk.compose.ui.component.cards.FeedCard
import com.example.c001apk.compose.ui.feed.reply.AnswerTarget
import com.example.c001apk.compose.util.CookieUtil.isLogin
import com.example.c001apk.compose.util.ReportType

internal fun LazyListScope.feedPostItems(
    state: LoadingState.Success<HomeFeedResponse.Data>,
    articleList: List<FeedArticleContentBean>?,
    articleThumbnails: GalleryThumbnailRegistry,
    viewModel: FeedViewModel,
    onViewUser: (String) -> Unit,
    onViewEditHistory: () -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onReport: (String, ReportType) -> Unit,
    onComments: () -> Unit,
    onWriteAnswer: (AnswerTarget) -> Unit,
) {
    val response = state.response
    val questionId = response.questionIdOrNull()
    val questionActions: (@Composable () -> Unit)? = if (questionId != null) {
        {
            QuestionActions(
                feed = response,
                questionId = questionId,
                isPublic = state.isPublic,
                updatingFollow = viewModel.updatingQuestionFollow,
                onToggleFollow = viewModel::toggleQuestionFollow,
                onViewFeed = onViewFeed,
                onWriteAnswer = onWriteAnswer,
            )
        }
    } else null
    val aiSummaryState = viewModel.aiSummaryState
    val aiSummaryContent: (@Composable () -> Unit)? =
        if (aiSummaryState !is FeedAiSummaryState.Hidden) {
            {
                FeedAiSummaryCard(state = aiSummaryState)
            }
        } else null
    val voteContent: (@Composable () -> Unit)? = if (response.isVoteFeed) {
        {
            val preferences = LocalUserPreferences.current
            key(preferences.accountRevision, response.id) {
                FeedVoteContent(
                    vote = response.vote,
                    title = response.vote?.messageTitle?.takeIf {
                        it.isNotBlank() && it != response.messageTitle && it != response.title
                    },
                    canVote = preferences.isLogin && !state.isPublic,
                    submitting = viewModel.submittingVote,
                    refreshing = viewModel.isRefreshing,
                    error = viewModel.voteError,
                    onSubmit = viewModel::submitVote,
                )
            }
        }
    } else null
    val afterTitle: (@Composable () -> Unit)? = if (questionActions != null && !response.isQuestionFeed) {
        {
            questionActions()
            aiSummaryContent?.invoke()
        }
    } else aiSummaryContent
    val afterMessage = if (response.isQuestionFeed) questionActions else voteContent
    if (!articleList.isNullOrEmpty()) {
        ArticleItem(
            response = response,
            onViewEditHistory = onViewEditHistory,
            articleList = articleList,
            onOpenLink = onOpenLink,
            onCopyText = onCopyText,
            onLike = {
                if (isLogin) {
                    viewModel.onLike(
                        response.id.orEmpty(),
                        response.userAction?.like ?: 0,
                        LikeType.FEED,
                    )
                }
            },
            onViewUser = onViewUser,
            onComments = onComments,
            afterTitle = afterTitle,
            afterMessage = afterMessage,
            galleryThumbnailAt = articleThumbnails.lookup,
            onGalleryThumbnailChange = articleThumbnails.listener,
        )
    } else {
        item(key = "header") {
            FeedDetailAuthor(data = response, onViewUser = onViewUser, onViewEditHistory = onViewEditHistory)
        }
        item(key = "feed") {
            FeedCard(
                isFeedContent = true,
                showTradeLinkHint = !LocalUserPreferences.current.hideTradeLinkHint,
                onDismissTradeLinkHint = viewModel::dismissTradeLinkHint,
                data = response,
                onViewUser = onViewUser,
                onViewFeed = { targetId, replies ->
                    if (targetId == response.id && replies) onComments() else onViewFeed(targetId, replies)
                },
                onOpenLink = onOpenLink,
                onCopyText = onCopyText,
                onReport = onReport,
                onLike = viewModel::onLike,
                onDelete = { id, deleteType, frid ->
                    viewModel.frid = frid
                    viewModel.onDelete(id, deleteType)
                },
                onBlockUser = {},
                afterTitle = afterTitle,
                afterMessage = afterMessage,
            )
        }
    }
}
