package com.example.c001apk.compose.ui.component.cards

import com.example.c001apk.compose.ui.contentfilter.FilteredContentNotice
import com.example.c001apk.compose.ui.contentfilter.rememberContentFilter
import com.example.c001apk.compose.logic.filter.FilterScope
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.core.text.htmlEncode
import com.example.c001apk.compose.R
import com.example.c001apk.compose.constant.Constants.EMPTY_STRING
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.providable.userDisplayName
import com.example.c001apk.compose.ui.base.LikeType
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.IconText
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.LinkText
import com.example.c001apk.compose.ui.component.MiuixMenu as DropdownMenu
import com.example.c001apk.compose.ui.component.MiuixMenuItem as DropdownMenuItem
import com.example.c001apk.compose.ui.component.MiuixMoreMenu
import com.example.c001apk.compose.ui.component.NineImageView
import com.example.c001apk.compose.ui.component.rememberHapticClick
import com.example.c001apk.compose.ui.feed.isTopLevelReply
import com.example.c001apk.compose.ui.feed.resolveReplyCardLink
import com.example.c001apk.compose.ui.theme.cardBg
import com.example.c001apk.compose.util.CookieUtil
import com.example.c001apk.compose.util.CookieUtil.isLogin
import com.example.c001apk.compose.util.DateUtils.fromToday
import com.example.c001apk.compose.util.ReportType
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

val LocalDetailComments = staticCompositionLocalOf { false }

internal val LocalDetailReplyHorizontalPadding = staticCompositionLocalOf<Dp?> { null }

internal val FEED_REPLY_HORIZONTAL_PADDING = 16.dp
internal val FEED_REPLY_AVATAR_SIZE = 30.dp
internal val FEED_REPLY_AVATAR_GAP = 10.dp
internal val FEED_REPLY_VERTICAL_PADDING = 12.dp

data class ReplyThreadCorners(val first: Boolean, val last: Boolean)

val LocalReplyThreadCorners = staticCompositionLocalOf<ReplyThreadCorners?> { null }

/** Created by bggRGjQaUbCoE on 2024/6/6 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FeedReplyCard(
    modifier: Modifier = Modifier,
    data: HomeFeedResponse.Data,
    onViewUser: (String) -> Unit,
    onShowTotalReply: ((String, String, String?) -> Unit)? = null, // rid, uid, frid?
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onReport: ((String, ReportType) -> Unit)? = null,
    isTotalReply: Boolean = false,
    isTopReply: Boolean = false,
    isPinned: Boolean = false,
    isReply2Reply: Boolean = false,
    onLike: ((String, Int, LikeType) -> Unit)? = null,
    onDelete: ((String, LikeType, String?) -> Unit)? = null,
    onBlockUser: (String, String?) -> Unit,
    onReply: ((String, String, String, String?) -> Unit)? = null, // rid, uid/fuid, uname, frid?
    onToggleTop: (() -> Unit)? = null,
    isFavoriteReply: (HomeFeedResponse.Data) -> Boolean = { false },
    onToggleReplyFavorite: ((HomeFeedResponse.Data) -> Unit)? = null,
) {

    if (FilteredContentNotice(data, FilterScope.COMMENT, modifier)) return
    var dropdownMenuExpanded by remember { mutableStateOf(false) }
    val performHapticClick = rememberHapticClick {}

    val isFeedReply = data.fetchType == "feed_reply"
    val isLikeReply = data.likeUserInfo != null
    val detailComments = LocalDetailComments.current
    val threadCorners = LocalReplyThreadCorners.current
    val detailHorizontal = LocalDetailReplyHorizontalPadding.current
    val horizontal = detailHorizontal ?: if (isFeedReply) FEED_REPLY_HORIZONTAL_PADDING else 10.dp
    val vertical = if (isFeedReply) FEED_REPLY_VERTICAL_PADDING else 10.dp
    val defaultCorner = if (detailComments) 20.dp else if (isFeedReply) 0.dp else 16.dp
    val topCorner = threadCorners?.let { if (it.first) 20.dp else 0.dp } ?: defaultCorner
    val bottomCorner = threadCorners?.let { if (it.last) 20.dp else 0.dp } ?: defaultCorner

    ConstraintLayout(
        modifier =
            modifier
                .padding(horizontal = if (detailComments || isFeedReply) 0.dp else 10.dp)
                .padding(bottom = if (detailComments && threadCorners == null) 10.dp else 0.dp)
                .fillMaxWidth()
                .squircleClip(topCorner, topCorner, bottomCorner, bottomCorner)
                .background(
                    if (detailComments) MiuixTheme.colorScheme.surfaceContainer
                    else if ((isTotalReply && !isTopReply) || !isFeedReply) cardBg()
                    else Color.Transparent,
                )
                .combinedClickable(
                    onClick = {
                        if (isLikeReply) {
                            // no action
                        } else if (isFeedReply) {
                            if (isLogin) {
                                performHapticClick()
                                onReply?.let {
                                    it(
                                        data.id.orEmpty(),
                                        data.uid.orEmpty(),
                                        data.userInfo?.username.orEmpty(),
                                        null,
                                    )
                                }
                            }
                        } else {
                            onOpenLink(
                                resolveReplyCardLink(
                                    url = data.url,
                                    feedId = data.fid ?: data.feed?.id,
                                    replyId = data.id,
                                    parentReplyId = data.rid,
                                ),
                                null,
                            )
                        }
                    },
                    onLongClick = {
                        onCopyText(data.message)
                    },
                )
                .padding(start = horizontal, bottom = vertical),
    ) {
        val (
            avatar,
            username,
            expand,
            message,
            image,
            dateLine,
            reply,
            like,
            replyRows,
            likeReply,
            feed) =
            createRefs()

        CoilLoader(
            url = data.likeUserInfo?.userAvatar ?: data.userAvatar,
            modifier =
                Modifier.padding(top = vertical)
                    .size(FEED_REPLY_AVATAR_SIZE)
                    .then(
                        if (threadCorners != null) Modifier.squircleClip(10.dp)
                        else Modifier.clip(CircleShape),
                    )
                    .constrainAs(avatar) {
                        start.linkTo(parent.start)
                        top.linkTo(parent.top)
                    }
                    .clickable {
                        onViewUser(data.likeUserInfo?.uid ?: data.uid.orEmpty())
                    },
        )

        val usernameText = data.likeUserInfo?.username ?: data.username.orEmpty()
        val displayName = userDisplayName(data.likeUserInfo?.uid ?: data.uid, usernameText)
        LinkText(
            text = if (usernameText == displayName) usernameText else displayName.htmlEncode(),
            modifier =
                Modifier.padding(start = FEED_REPLY_AVATAR_GAP, top = vertical).constrainAs(username) {
                    start.linkTo(avatar.end)
                    top.linkTo(avatar.top)
                    end.linkTo(if (!isLikeReply) expand.start else dateLine.start)
                    width = Dimension.fillToConstraints
                    if (isLikeReply || data.feed != null) bottom.linkTo(avatar.bottom)
                },
            maxLines = if (!isFeedReply) 1 else if (data.replyRows == null) null else 1,
            onOpenLink = onOpenLink,
        )

        LinkText(
            text =
                if (isReply2Reply)
                    stripGeneratedReplyHeader(data.message)
                else if (isLikeReply) stringResource(R.string.feed_liked_your, data.infoHtml.orEmpty())
                else if (!isFeedReply) {
                    if (data.ruid == "0") data.message.orEmpty()
                    else
                        stringResource(
                            R.string.feed_reply_to,
                            "<a class=\"feed-link-uname\" href=\"/u/${data.ruid}\">${data.rusername}</a>",
                        ) + ": " + data.message
                } else data.message.orEmpty(),
            modifier =
                Modifier.padding(
                        start = if (!isLikeReply && data.feed == null) FEED_REPLY_AVATAR_GAP else 0.dp,
                        top = if (!isLikeReply && data.feed == null) 5.dp else 10.dp,
                        end = horizontal,
                    )
                    .constrainAs(message) {
                        start.linkTo(
                            if (!isLikeReply && data.feed == null) avatar.end else parent.start,
                        )
                        top.linkTo(
                            if (!isLikeReply && data.feed == null) username.bottom
                            else avatar.bottom,
                        )
                        end.linkTo(parent.end)
                        width = Dimension.fillToConstraints
                    },
            lineSpacingMultiplier = 1.2f,
            onOpenLink = onOpenLink,
        )

        Text(
            text = fromToday(if (isLikeReply) (data.likeTime ?: 0) else (data.dateline ?: 0)),
            modifier =
                Modifier.padding(
                        start = if (isLikeReply || data.feed != null) 0.dp else FEED_REPLY_AVATAR_GAP,
                        top = 10.dp,
                        end = if (isLikeReply) 10.dp else 0.dp,
                    )
                    .constrainAs(dateLine) {
                        if (!isLikeReply && data.feed != null) start.linkTo(parent.start)
                        else if (isFeedReply) start.linkTo(avatar.end)
                        top.linkTo(
                            if (isLikeReply) parent.top
                            else {
                                if (data.feed != null) feed.bottom
                                else if (!data.picArr.isNullOrEmpty()) image.bottom
                                else message.bottom
                            },
                        )
                        if (isLikeReply) end.linkTo(parent.end)
                    },
            style = MiuixTheme.textStyles.body2.copy(fontSize = 14.sp),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )

        if (isLikeReply) {
            ConstraintLayout(
                modifier =
                    Modifier.padding(top = 10.dp, end = 10.dp)
                        .squircleClip(16.dp)
                        .background(MiuixTheme.colorScheme.surface)
                        .constrainAs(likeReply) {
                            start.linkTo(parent.start)
                            top.linkTo(message.bottom)
                            end.linkTo(parent.end)
                            width = Dimension.fillToConstraints
                        }
                        .clickable {
                            onOpenLink(data.url.orEmpty(), null)
                        }
                        .padding(10.dp),
            ) {
                val (pic, name, msg) = createRefs()
                if (!data.pic.isNullOrEmpty()) {
                    CoilLoader(
                        url = data.pic,
                        modifier =
                            Modifier.clip(RoundedCornerShape(8.dp)).aspectRatio(1f).constrainAs(
                                pic,
                            ) {
                                start.linkTo(parent.start)
                                top.linkTo(parent.top)
                                bottom.linkTo(parent.bottom)
                                height = Dimension.fillToConstraints
                            },
                    )
                }

                Text(
                    text = "@${data.username}",
                    modifier =
                        Modifier.padding(start = if (data.pic.isNullOrEmpty()) 0.dp else 10.dp)
                            .constrainAs(name) {
                                top.linkTo(parent.top)
                                start.linkTo(
                                    if (data.pic.isNullOrEmpty()) parent.start else pic.end,
                                )
                                end.linkTo(parent.end)
                                width = Dimension.fillToConstraints
                            },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MiuixTheme.textStyles.body1.copy(fontSize = 13.sp),
                )

                LinkText(
                    text = data.message.orEmpty(),
                    onOpenLink = onOpenLink,
                    textSize = 12f,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary.toArgb(),
                    maxLines = 1,
                    modifier =
                        Modifier.padding(start = if (data.pic.isNullOrEmpty()) 0.dp else 10.dp)
                            .constrainAs(msg) {
                                top.linkTo(name.bottom)
                                start.linkTo(
                                    if (data.pic.isNullOrEmpty()) parent.start else pic.end,
                                )
                                end.linkTo(parent.end)
                                width = Dimension.fillToConstraints
                            },
                )
            }
        }

        if (!isLikeReply) {
            if (!data.picArr.isNullOrEmpty()) {
                NineImageView(
                    pic = data.pic,
                    picArr = data.picArr,
                    feedType = data.feedType,
                    modifier =
                        Modifier.padding(
                                start = if (data.feed != null) 0.dp else FEED_REPLY_AVATAR_GAP,
                                top = 10.dp,
                                end = horizontal,
                            )
                            .squircleClip(16.dp)
                            .constrainAs(image) {
                                start.linkTo(if (data.feed != null) parent.start else avatar.end)
                                top.linkTo(message.bottom)
                                end.linkTo(parent.end)
                                width = Dimension.fillToConstraints
                            },
                )
            }

            if (data.feed != null) {
                ConstraintLayout(
                    modifier =
                        Modifier.padding(top = 10.dp, end = 10.dp)
                            .squircleClip(16.dp)
                            .background(MiuixTheme.colorScheme.surface)
                            .constrainAs(feed) {
                                start.linkTo(parent.start)
                                top.linkTo(
                                    if (data.picArr.isNullOrEmpty()) message.bottom
                                    else image.bottom,
                                )
                                end.linkTo(parent.end)
                                width = Dimension.fillToConstraints
                            }
                            .clickable {
                                onOpenLink(data.feed.url.orEmpty(), null)
                            }
                            .padding(10.dp),
                ) {
                    val (pic, name, msg) = createRefs()
                    if (!data.feed.pic.isNullOrEmpty()) {
                        CoilLoader(
                            url = data.feed.pic,
                            modifier =
                                Modifier.clip(RoundedCornerShape(8.dp)).aspectRatio(1f).constrainAs(
                                    pic,
                                ) {
                                    start.linkTo(parent.start)
                                    top.linkTo(parent.top)
                                    bottom.linkTo(parent.bottom)
                                    height = Dimension.fillToConstraints
                                },
                        )
                    }

                    Text(
                        text = "@${data.feed.username}",
                        modifier =
                            Modifier.padding(
                                    start = if (data.feed.pic.isNullOrEmpty()) 0.dp else 10.dp,
                                )
                                .constrainAs(name) {
                                    top.linkTo(parent.top)
                                    start.linkTo(
                                        if (data.feed.pic.isNullOrEmpty()) parent.start
                                        else pic.end,
                                    )
                                    end.linkTo(parent.end)
                                    width = Dimension.fillToConstraints
                                },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MiuixTheme.textStyles.body1.copy(fontSize = 13.sp),
                    )

                    LinkText(
                        text = data.feed.message.orEmpty(),
                        onOpenLink = onOpenLink,
                        textSize = 12f,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary.toArgb(),
                        maxLines = 1,
                        modifier =
                            Modifier.padding(
                                    start = if (data.feed.pic.isNullOrEmpty()) 0.dp else 10.dp,
                                )
                                .constrainAs(msg) {
                                    top.linkTo(name.bottom)
                                    start.linkTo(
                                        if (data.feed.pic.isNullOrEmpty()) parent.start
                                        else pic.end,
                                    )
                                    end.linkTo(parent.end)
                                    width = Dimension.fillToConstraints
                                },
                    )
                }
            }

            IconText(
                modifier =
                    Modifier.padding(end = 10.dp, top = 10.dp).constrainAs(reply) {
                        top.linkTo(
                            if (data.feed != null) feed.bottom
                            else if (!data.picArr.isNullOrEmpty()) image.bottom else message.bottom,
                        )
                        end.linkTo(like.start)
                    },
                imageVector = MiuixIconVectors.reply,
                title = data.replynum.orEmpty(),
                contentDescription = stringResource(R.string.action_view_replies),
            )

            IconText(
                modifier =
                    Modifier.padding(top = 10.dp, end = horizontal).constrainAs(like) {
                        top.linkTo(
                            if (data.feed != null) feed.bottom
                            else if (!data.picArr.isNullOrEmpty()) image.bottom else message.bottom,
                        )
                        end.linkTo(parent.end)
                    },
                imageVector = if (data.userAction?.like == 1) MiuixIconVectors.likeSelected else MiuixIconVectors.like,
                title = data.likenum.orEmpty(),
                contentDescription = stringResource(if (data.userAction?.like == 1) R.string.action_unlike else R.string.action_like),
                onClick = {
                    if (isLogin) {
                        onLike?.let {
                            it(data.id.orEmpty(), data.userAction?.like ?: 0, LikeType.REPLY)
                        }
                    }
                },
                isLike = data.userAction?.like == 1,
            )

            MiuixMoreMenu(
                expanded = dropdownMenuExpanded,
                onExpandedChange = { dropdownMenuExpanded = it },
                modifier =
                    Modifier.constrainAs(expand) {
                        top.linkTo(parent.top)
                        end.linkTo(parent.end)
                    },
            ) {
                listOf(stringResource(R.string.menu_block), stringResource(R.string.action_show_replies)).forEachIndexed { index, menu ->
                    DropdownMenuItem(
                        text = { Text(menu) },
                        onClick = {
                            dropdownMenuExpanded = false
                            when (index) {
                                0 -> onBlockUser(data.uid.orEmpty(), null)

                                1 ->
                                    onShowTotalReply?.let {
                                        it(
                                            data.id.orEmpty(),
                                            data.uid.orEmpty(),
                                            null,
                                        )
                                    }
                            }
                        },
                    )
                }
                if (onToggleReplyFavorite != null && !data.id.isNullOrBlank()) {
                    val isFavorited = isFavoriteReply(data)
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (isFavorited) R.string.action_unfavorite_reply
                                    else R.string.action_favorite_reply,
                                ),
                            )
                        },
                        onClick = {
                            dropdownMenuExpanded = false
                            onToggleReplyFavorite(data)
                        },
                    )
                }
                if (isFeedReply && !isReply2Reply && !isTotalReply && data.isTopLevelReply() && onToggleTop != null) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (isPinned) R.string.action_unpin else R.string.action_pin,
                                ),
                            )
                        },
                        onClick = {
                            dropdownMenuExpanded = false
                            onToggleTop()
                        },
                    )
                }
                if (isLogin) {
                    DropdownMenuItem(
                        text = { Text(stringResource(id = R.string.menu_report)) },
                        onClick = {
                            dropdownMenuExpanded = false
                            onReport?.let { it(data.id.orEmpty(), ReportType.REPLY) }
                        },
                    )
                }
                if (data.uid == CookieUtil.uid) {
                    DropdownMenuItem(
                        text = { Text(stringResource(id = R.string.menu_delete)) },
                        onClick = {
                            dropdownMenuExpanded = false
                            onDelete?.let {
                                it(data.id.orEmpty(), LikeType.REPLY, null)
                            }
                        },
                    )
                }
            }

            val contentFilter = rememberContentFilter()
            val visibleReplyRows = remember(data.replyRows, contentFilter) {
                val rows = data.replyRows.orEmpty()
                if (contentFilter.shouldHideFiltered) {
                    rows.filterNot { contentFilter.shouldHide(it, FilterScope.COMMENT) }
                } else {
                    rows
                }
            }
            if (
                !isTotalReply && (visibleReplyRows.isNotEmpty() || (data.replyRowsMore ?: 0) > 0)
            ) {
                ReplyRows(
                    modifier =
                        Modifier.padding(
                            start = FEED_REPLY_AVATAR_GAP,
                            top = 10.dp,
                            end = detailHorizontal ?: FEED_REPLY_HORIZONTAL_PADDING,
                        )
                            .squircleSurface(MiuixTheme.colorScheme.surface, 16.dp)
                            .padding(vertical = 6.dp)
                            .constrainAs(replyRows) {
                                top.linkTo(dateLine.bottom)
                                start.linkTo(avatar.end)
                                end.linkTo(parent.end)
                                width = Dimension.fillToConstraints
                            },
                    data = visibleReplyRows,
                    replyRowsMore = data.replyRowsMore ?: 0,
                    replyNum = data.replynum ?: EMPTY_STRING,
                    onShowTotalReply = { id ->
                        onShowTotalReply?.let {
                            it(
                                id ?: data.id.orEmpty(),
                                data.uid.orEmpty(),
                                if (!id.isNullOrEmpty()) data.id.orEmpty() else null,
                            )
                        }
                    },
                    onOpenLink = onOpenLink,
                    onCopyText = onCopyText,
                    onReport = onReport,
                    onBlockUser = { uid ->
                        onBlockUser(uid, if (data.uid == uid) null else data.id.orEmpty())
                    },
                    onDelete = { id, likeType ->
                        onDelete?.let {
                            it(id, likeType, data.id.orEmpty())
                        }
                    },
                    onReply = { rid, runame ->
                        onReply?.let {
                            it(rid, data.uid.orEmpty(), runame, data.id.orEmpty())
                        }
                    },
                    isFavoriteReply = isFavoriteReply,
                    onToggleReplyFavorite = onToggleReplyFavorite,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReplyRows(
    modifier: Modifier = Modifier,
    data: List<HomeFeedResponse.Data>?,
    replyRowsMore: Int,
    replyNum: String,
    onShowTotalReply: (String?) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onReport: ((String, ReportType) -> Unit)? = null,
    onBlockUser: (String) -> Unit,
    onDelete: ((String, LikeType) -> Unit)? = null,
    onReply: (String, String) -> Unit,
    isFavoriteReply: (HomeFeedResponse.Data) -> Boolean = { false },
    onToggleReplyFavorite: ((HomeFeedResponse.Data) -> Unit)? = null,
) {

    var dropdownMenuExpanded by remember { mutableIntStateOf(-1) }
    val performHapticClick = rememberHapticClick {}

    Column(
        modifier = modifier,
    ) {
        data?.forEachIndexed { index, reply ->
            if (FilteredContentNotice(reply, FilterScope.COMMENT)) return@forEachIndexed
            Box {
                LinkText(
                    text = reply.message.orEmpty(),
                    lineSpacingMultiplier = 1.2f,
                    textSize = 14f,
                    onOpenLink = onOpenLink,
                    isReply = true,
                    onShowTotalReply = {
                        onShowTotalReply(null)
                    },
                    imgList = reply.picArr,
                    modifier =
                        Modifier.fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    if (isLogin) {
                                        performHapticClick()
                                        onReply(
                                            reply.id.orEmpty(),
                                            reply.username.orEmpty(),
                                        )
                                    }
                                },
                                onLongClick = {
                                    dropdownMenuExpanded = index
                                },
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                )
                DropdownMenu(
                    expanded = dropdownMenuExpanded == index,
                    onDismissRequest = { dropdownMenuExpanded = -1 },
                    alignment = PopupPositionProvider.Align.Start,
                    enableWindowDim = false,
                ) {
                    listOf(
                            stringResource(R.string.action_copy),
                            stringResource(R.string.menu_block),
                            stringResource(R.string.action_show_replies),
                        )
                        .forEachIndexed { index, menu ->
                            DropdownMenuItem(
                                text = { Text(menu) },
                                onClick = {
                                    dropdownMenuExpanded = -1
                                    when (index) {
                                        0 -> onCopyText(reply.message)

                                        1 -> onBlockUser(reply.uid.orEmpty())

                                        2 -> onShowTotalReply(reply.id.orEmpty())
                                    }
                                },
                            )
                        }
                    if (onToggleReplyFavorite != null && !reply.id.isNullOrBlank()) {
                        val isFavorited = isFavoriteReply(reply)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(
                                        if (isFavorited) R.string.action_unfavorite_reply
                                        else R.string.action_favorite_reply,
                                    ),
                                )
                            },
                            onClick = {
                                dropdownMenuExpanded = -1
                                onToggleReplyFavorite(reply)
                            },
                        )
                    }
                    if (isLogin) {
                        DropdownMenuItem(
                            text = { Text(stringResource(id = R.string.menu_report)) },
                            onClick = {
                                dropdownMenuExpanded = -1
                                onReport?.let { it(reply.id.orEmpty(), ReportType.REPLY) }
                            },
                        )
                    }
                    if (reply.uid == CookieUtil.uid) {
                        DropdownMenuItem(
                            text = { Text(stringResource(id = R.string.menu_delete)) },
                            onClick = {
                                dropdownMenuExpanded = -1
                                onDelete?.let { it(reply.id.orEmpty(), LikeType.REPLY) }
                            },
                        )
                    }
                }
            }
        }
        if (replyRowsMore != 0) {
            LinkText(
                text = stringResource(R.string.feed_view_more_replies, replyNum),
                modifier =
                    Modifier.fillMaxWidth()
                        .clickable {
                            onShowTotalReply(null)
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                color = MiuixTheme.colorScheme.primary.toArgb(),
                textSize = 14f,
                onOpenLink = onOpenLink,
            )
        }
    }
}

private fun stripGeneratedReplyHeader(message: String?): String? {
    if (message.isNullOrEmpty() || !message.startsWith("<a class=\"feed-link-uname\"")) return message
    val colonIndex = message.indexOf("</a>:")
    if (colonIndex >= 0) return message.substring(colonIndex + 5).trimStart()
    return message
}
