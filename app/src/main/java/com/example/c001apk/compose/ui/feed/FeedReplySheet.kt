package com.example.c001apk.compose.ui.feed

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.ui.component.FeedListEntry
import com.example.c001apk.compose.ui.component.MiuixNavigationSheet
import com.example.c001apk.compose.ui.component.cards.LocalDetailReplyHorizontalPadding
import com.example.c001apk.compose.util.CoolapkLinkTarget
import com.example.c001apk.compose.util.ReportType
import com.example.c001apk.compose.util.Utils.richToString
import com.example.c001apk.compose.util.copyText
import com.example.c001apk.compose.util.getAllLinkAndText

@Composable
internal fun FeedReplySheet(
    viewModel: FeedViewModel,
    threadId: String,
    onDismiss: () -> Unit,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> CoolapkLinkTarget,
    onReport: (String, ReportType) -> Unit,
    onLaunchReply: () -> Unit,
) {
    val context = LocalContext.current
    val horizontalPadding = LocalDetailReplyHorizontalPadding.current
    val favoriteReplyIds by viewModel.favoriteReplyIds.collectAsStateWithLifecycle()
    MiuixNavigationSheet(onDismissRequest = onDismiss) { dismiss ->
        ReplyThreadContent(
            state = viewModel.replyLoadingState,
            rootId = viewModel.replyRootId,
            threadKey = threadId,
            targetReplyId = viewModel.replyFocusId,
            footerState = viewModel.replyFooterState,
            isEnd = viewModel.stopReplyAutomaticLoading,
            onLoadMore = viewModel::loadMoreReply,
            onDismiss = dismiss,
            detailHorizontalPadding = horizontalPadding,
        ) { reply, index ->
            FeedListEntry(
                item = reply,
                index = index,
                onViewUser = onViewUser,
                onViewFeed = { id, isViewReply ->
                    onDismiss()
                    onViewFeed(id, isViewReply)
                },
                onOpenLink = { url, title ->
                    if (onOpenLink(url, title) !is CoolapkLinkTarget.User) onDismiss()
                },
                onCopyText = {
                    context.copyText(it?.getAllLinkAndText?.richToString())
                },
                onReport = { id, type ->
                    onDismiss()
                    onReport(id, type)
                },
                isTotalReply = true,
                onLike = viewModel::onLike,
                onDelete = { id, deleteType, _ ->
                    viewModel.onDeleteRely(id, deleteType)
                },
                onBlockUser = { uid, _ ->
                    viewModel.onBlockReplyUser(uid)
                },
                isReply2Reply = index == 0 && viewModel.sheetHasParent,
                onShowTotalReply = { id, uid, frid -> viewModel.openReplyThread(id, uid, frid) },
                onReply = { rid, uid, username, _ ->
                    viewModel.prepareSheetReply(rid, uid, username)
                    onLaunchReply()
                },
                isFavoriteReply = { !it.id.isNullOrBlank() && it.id in favoriteReplyIds },
                onToggleReplyFavorite = viewModel::toggleReplyFavorite,
            )
        }
    }
}
