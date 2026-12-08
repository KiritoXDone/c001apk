package com.example.c001apk.compose.ui.component.cards

import com.example.c001apk.compose.ui.contentfilter.FilteredContentNotice
import com.example.c001apk.compose.logic.filter.FilterScope
import com.example.c001apk.compose.logic.filter.filterInput

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import com.example.c001apk.compose.R
import com.example.c001apk.compose.constant.Constants.EMPTY_STRING
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.model.feedPriceDisplay
import com.example.c001apk.compose.logic.model.tradeLink
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.util.openInBrowser
import com.example.c001apk.compose.ui.base.LikeType
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.IconText
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.LinkText
import com.example.c001apk.compose.ui.component.MiuixMenuItem as DropdownMenuItem
import com.example.c001apk.compose.ui.component.MiuixMoreMenu
import com.example.c001apk.compose.ui.component.NineImageView
import com.example.c001apk.compose.ui.component.RichPostText
import com.example.c001apk.compose.ui.component.rememberFeedCardExpansion
import com.example.c001apk.compose.ui.theme.cardBg
import com.example.c001apk.compose.util.CookieUtil
import com.example.c001apk.compose.util.CookieUtil.isLogin
import com.example.c001apk.compose.util.DateUtils.fromToday
import com.example.c001apk.compose.util.ReportType
import com.example.c001apk.compose.util.ShareType
import com.example.c001apk.compose.util.Utils.richToString
import com.example.c001apk.compose.util.copyText
import com.example.c001apk.compose.util.getShareText
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val FEED_CONTENT_HORIZONTAL_PADDING = 12.dp
internal val FEED_DETAIL_AUTHOR_HORIZONTAL_PADDING = 16.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FeedCard(
    modifier: Modifier = Modifier,
    isFeedContent: Boolean,
    isFeedTop: Boolean = false,
    data: HomeFeedResponse.Data,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onReport: ((String, ReportType) -> Unit)? = null,
    onLike: ((String, Int, LikeType) -> Unit)? = null,
    onRemoveFromCollection: (() -> Unit)? = null,
    removingFromCollection: Boolean = false,
    onDelete: ((String, LikeType, String?) -> Unit)? = null,
    onBlockUser: (String) -> Unit,
    showTradeLinkHint: Boolean = false,
    onDismissTradeLinkHint: () -> Unit = {},
    afterTitle: (@Composable () -> Unit)? = null,
    afterMessage: (@Composable () -> Unit)? = null,
) {
    val horizontal = FEED_CONTENT_HORIZONTAL_PADDING
    val expansion = if (isFeedContent) null else rememberFeedCardExpansion(data) {
        onViewFeed(data.id.orEmpty(), false)
    }
    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .then(expansion?.modifier ?: Modifier)
                .then(
                    if (isFeedContent) Modifier.squircleClip(0.dp, 0.dp, 20.dp, 20.dp)
                    else Modifier,
                ),
        cornerRadius = if (isFeedContent) 0.dp else 16.dp,
        onClick = if (isFeedContent) null else expansion?.onOpen ?: ({ onViewFeed(data.id.orEmpty(), false) }),
        onLongPress = { onCopyText(data.message) },
        showIndication = !isFeedContent,
    ) {
        if (!isFeedContent) {
            FeedVisibilityNotice(data.publishStatus)
            FeedHeader(
                modifier = Modifier.padding(start = horizontal),
                data = data,
                onViewUser = onViewUser,
                isFeedContent = false,
                onReport = onReport,
                isFeedTop = isFeedTop,
                onDelete = onDelete,
                onRemoveFromCollection = onRemoveFromCollection,
                removingFromCollection = removingFromCollection,
                onBlockUser = onBlockUser,
            )
        }
        FeedMessage(
            modifier = Modifier.padding(horizontal = horizontal).fillMaxWidth(),
            data = data,
            onOpenLink = onOpenLink,
            isFeedContent = isFeedContent,
            onViewFeed = onViewFeed,
            onCopyText = onCopyText,
            showTradeLinkHint = showTradeLinkHint,
            onDismissTradeLinkHint = onDismissTradeLinkHint,
            afterTitle = afterTitle,
            largeImageModifier = Modifier.fillMaxWidth(),
        )
        if (afterMessage != null) {
            Column(Modifier.fillMaxWidth().padding(horizontal = horizontal)) { afterMessage() }
        }
        FeedBottomInfo(
            modifier =
                Modifier.padding(horizontal = horizontal)
                    .padding(
                        bottom =
                            if (data.targetRow == null && data.relationRows.isNullOrEmpty()) 12.dp
                            else 0.dp,
                    ),
            isFeedContent = isFeedContent,
            ip = data.ipLocation.orEmpty(),
            dateline = data.dateline ?: 0,
            replyNum = data.vote?.totalCommentNum?.toString() ?: data.replynum.orEmpty(),
            likeNum = data.likenum.orEmpty(),
            onViewFeed = {
                onViewFeed(data.id.orEmpty(), true)
            },
            onLike = {
                if (isLogin) {
                    onLike?.let {
                        it(data.id.orEmpty(), data.userAction?.like ?: 0, LikeType.FEED)
                    }
                }
            },
            like = data.userAction?.like,
        )
        FeedRows(
            modifier = Modifier.padding(bottom = if (isFeedContent) 6.dp else 10.dp),
            isFeedContent = isFeedContent,
            relationRows = data.relationRows,
            targetRow = data.targetRow,
            onOpenLink = onOpenLink,
        )
    }
}

@Composable
fun FeedRows(
    modifier: Modifier = Modifier,
    isFeedContent: Boolean,
    relationRows: List<HomeFeedResponse.RelationRows>?,
    targetRow: HomeFeedResponse.TargetRow?,
    onOpenLink: (String, String?) -> Unit,
) {
    val dataList =
        remember(relationRows, targetRow) {
            buildList((relationRows?.size ?: 0) + if (targetRow != null) 1 else 0) {
                targetRow?.let {
                    add(
                        HomeFeedResponse.RelationRows(
                            it.id.orEmpty(),
                            it.logo,
                            it.title,
                            it.url,
                            it.targetType.toString(),
                        ),
                    )
                }
                relationRows?.let(::addAll)
            }
        }

    if (dataList.isNotEmpty()) {
        LazyRow(
            modifier = modifier.fillMaxWidth().padding(top = if (isFeedContent) 4.dp else 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = if (isFeedContent) 16.dp else 10.dp),
        ) {
            dataList.forEach {
                item(key = it.url, contentType = "relationRow") {
                    IconMiniScrollCardItem(
                        isFeedContent = false,
                        logoUrl = it.logo.orEmpty(),
                        linkUrl = it.url.orEmpty(),
                        titleText = it.title.orEmpty(),
                        onOpenLink = onOpenLink,
                    )
                }
            }
        }
    }
}

@Composable
fun FeedBottomInfo(
    modifier: Modifier = Modifier,
    isFeedContent: Boolean,
    ip: String,
    dateline: Long,
    replyNum: String,
    likeNum: String,
    onViewFeed: () -> Unit,
    onLike: () -> Unit,
    like: Int?,
) {

    Row(
        modifier = modifier.fillMaxWidth().padding(top = 10.dp),
    ) {
        val bottomTimeLabel = remember(dateline) { fromToday(dateline) }
        Text(
            modifier = Modifier.weight(1f),
            text =
                if (isFeedContent) {
                    if (ip.isNotEmpty()) stringResource(R.string.feed_posted_at, ip) else EMPTY_STRING
                } else bottomTimeLabel,
            style = MiuixTheme.textStyles.body2.copy(fontSize = 14.sp),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )

        IconText(
            imageVector = MiuixIconVectors.reply,
            title = replyNum,
            contentDescription = stringResource(R.string.action_view_replies),
            onClick = onViewFeed,
        )

        IconText(
            modifier = Modifier.padding(start = 10.dp),
            imageVector = if (like == 1) MiuixIconVectors.likeSelected else MiuixIconVectors.outlineLike,
            title = likeNum,
            contentDescription = stringResource(if (like == 1) R.string.action_unlike else R.string.action_like),
            onClick = onLike,
            isLike = like == 1,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FeedMessage(
    modifier: Modifier = Modifier,
    data: HomeFeedResponse.Data,
    onOpenLink: (String, String?) -> Unit,
    isFeedContent: Boolean,
    onViewFeed: (String, Boolean) -> Unit,
    onCopyText: (String?) -> Unit,
    showTradeLinkHint: Boolean = false,
    onDismissTradeLinkHint: () -> Unit = {},
    afterTitle: (@Composable () -> Unit)? = null,
    largeImageModifier: Modifier = modifier,
) {
    val price = remember(data.subTabId, data.purchasePrice, data.secondHandInfo, data.feedType) {
        data.feedPriceDisplay()
    }
    val tradeLink = remember(data.secondHandInfo, data.feedType) { data.tradeLink() }
    val context = androidx.compose.ui.platform.LocalContext.current
    FeedProductInfo(
        price, tradeLink, isFeedContent, context::openInBrowser, modifier.padding(top = 8.dp),
        showLinkHint = showTradeLinkHint,
        onDismissLinkHint = onDismissTradeLinkHint,
    )

    if (!data.messageTitle.isNullOrEmpty()) {
        LinkText(
            text = data.messageTitle,
            textSize = if (isFeedContent) 20f else 16f,
            isBold = true,
            lineSpacingMultiplier = 1.3f,
            modifier = modifier.padding(top = 10.dp),
            onOpenLink = onOpenLink,
        )
    }
    val largeImages = if (
        isFeedContent && data.isLargeImageFeed && LocalUserPreferences.current.useLargeFeedDetailImages
    ) {
        remember(data.picArr, data.pic) {
            data.picArr.orEmpty().filter(String::isNotBlank)
                .ifEmpty { listOfNotNull(data.pic?.takeIf(String::isNotBlank)) }
        }
    } else emptyList()
    if (largeImages.isNotEmpty()) {
        key(data.id) {
            FeedPhotoPager(largeImages, largeImageModifier.padding(start = 6.dp, top = 10.dp, end = 6.dp))
        }
    }
    if (isFeedContent && afterTitle != null) {
        Column(modifier.padding(top = 10.dp)) { afterTitle() }
    }
    if (!data.message.isNullOrEmpty()) {
        RichPostText(
            preview = !isFeedContent,
            text = data.message,
            textSize = 16f,
            lineSpacingMultiplier = if (isFeedContent) 1.45f else 1.3f,
            modifier = modifier.padding(top = 10.dp),
            onOpenLink = onOpenLink,
        )
    }

    if (largeImages.isEmpty() && !data.picArr.isNullOrEmpty()) {
        NineImageView(
            modifier = modifier.padding(top = 10.dp),
            pic = data.pic,
            picArr = data.picArr,
            feedType = data.feedType,
        )
    }

    if (!data.forwardSourceType.isNullOrEmpty()) {
        if (data.forwardSourceFeed == null) {
            Text(
                text = stringResource(R.string.feed_deleted),
                style = MiuixTheme.textStyles.headline2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier =
                    modifier
                        .padding(top = 10.dp)
                        .squircleClip(16.dp)
                        .background(
                            if (isFeedContent) cardBg() else MiuixTheme.colorScheme.surface,
                        )
                        .padding(10.dp),
            )
        } else if (!FilteredContentNotice(data.forwardSourceFeed.filterInput())) {
            Column(
                modifier =
                    modifier
                        .padding(top = 10.dp)
                        .squircleClip(16.dp)
                        .background(
                            if (isFeedContent) cardBg() else MiuixTheme.colorScheme.surface,
                        )
                        .combinedClickable(
                            onClick = {
                                onOpenLink(data.forwardSourceFeed.url.orEmpty(), null)
                            },
                            onLongClick = {
                                onCopyText(data.forwardSourceFeed.message)
                            },
                        )
                        .padding(10.dp),
            ) {
                if (!data.forwardSourceFeed.messageTitle.isNullOrEmpty()) {
                    RichPostText(
                        preview = true,
                        text =
                            """<a class="feed-link-uname" href="/u/${data.forwardSourceFeed.uid}">@${data.forwardSourceFeed.username}</a>: ${data.forwardSourceFeed.messageTitle}""",
                        onOpenLink = onOpenLink,
                        lineSpacingMultiplier = 1.2f,
                    )
                    if (!data.forwardSourceFeed.message.isNullOrEmpty())
                        RichPostText(
                            preview = true,
                            text = data.forwardSourceFeed.message,
                            onOpenLink = onOpenLink,
                            lineSpacingMultiplier = 1.2f,
                        )
                } else {
                    RichPostText(
                        preview = true,
                        text =
                            """<a class="feed-link-uname" href="/u/${data.forwardSourceFeed.uid}">@${data.forwardSourceFeed.username}</a>: ${data.forwardSourceFeed.message}""",
                        onOpenLink = onOpenLink,
                        lineSpacingMultiplier = 1.2f,
                    )
                }
                if (!data.forwardSourceFeed.picArr.isNullOrEmpty()) {
                    NineImageView(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        pic = data.forwardSourceFeed.pic,
                        picArr = data.forwardSourceFeed.picArr,
                        feedType = data.forwardSourceFeed.feedType,
                    )
                }
            }
        }
    }

    if (!data.replyRows.isNullOrEmpty()) {
        val reply = data.replyRows?.getOrNull(0)
        if (reply != null && !FilteredContentNotice(reply, FilterScope.COMMENT)) {
            val replyPic =
                when (reply.pic) {
                    EMPTY_STRING -> EMPTY_STRING
                    else ->
                        " <a class=\"feed-forward-pic\" href=" +
                            reply.pic +
                            ">" +
                            stringResource(R.string.feed_view_images, reply.picArr?.size ?: 0) +
                            "</a>"
                }
            LinkText(
                text =
                    """<a class="feed-link-uname" href="/u/${reply.uid}">${reply.username}</a>: ${reply.message}$replyPic""",
                onOpenLink = onOpenLink,
                lineSpacingMultiplier = 1.2f,
                imgList = reply.picArr,
                textSize = 14f,
                modifier =
                    modifier
                        .padding(top = 10.dp)
                        .fillMaxWidth()
                        .squircleClip(16.dp)
                        .background(MiuixTheme.colorScheme.surface)
                        .combinedClickable(
                            onClick = {
                                onViewFeed(data.id.orEmpty(), true)
                            },
                            onLongClick = {
                                onCopyText(reply.message)
                            },
                        )
                        .padding(10.dp),
            )
        }
    }

    if (!data.extraUrl.isNullOrEmpty()) {
        ConstraintLayout(
            modifier =
                modifier
                    .padding(top = 10.dp)
                    .fillMaxWidth()
                    .squircleClip(16.dp)
                    .background(
                        if (isFeedContent) cardBg() else MiuixTheme.colorScheme.surface,
                    )
                    .clickable {
                        onOpenLink(data.extraUrl, data.extraTitle)
                    }
                    .padding(10.dp),
        ) {
            val (pic, title, url) = createRefs()

            if (!data.extraPic.isNullOrEmpty()) {
                CoilLoader(
                    url = data.extraPic,
                    modifier =
                        Modifier.aspectRatio(1f).clip(RoundedCornerShape(8.dp)).constrainAs(pic) {
                            top.linkTo(parent.top)
                            bottom.linkTo(parent.bottom)
                            start.linkTo(parent.start)
                            height = Dimension.fillToConstraints
                        },
                )
            } else {
                Box(
                    modifier =
                        Modifier.aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .constrainAs(pic) {
                                top.linkTo(parent.top)
                                bottom.linkTo(parent.bottom)
                                start.linkTo(parent.start)
                                height = Dimension.fillToConstraints
                            }
                            .background(MiuixTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        imageVector = MiuixIconVectors.link,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(MiuixTheme.colorScheme.onPrimary),
                    )
                }
            }

            if (!data.extraTitle.isNullOrEmpty()) {
                Text(
                    text = data.extraTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MiuixTheme.textStyles.headline2.copy(fontSize = 13.sp),
                    modifier =
                        Modifier.padding(start = 10.dp).constrainAs(title) {
                            start.linkTo(pic.end)
                            top.linkTo(parent.top)
                            end.linkTo(parent.end)
                            width = Dimension.fillToConstraints
                        },
                )
            }

            Text(
                text = data.extraUrl,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MiuixTheme.textStyles.headline2.copy(fontSize = 13.sp),
                modifier =
                    Modifier.padding(start = 10.dp).constrainAs(url) {
                        start.linkTo(pic.end)
                        top.linkTo(
                            if (!data.extraTitle.isNullOrEmpty()) title.bottom else parent.top,
                        )
                        end.linkTo(parent.end)
                        width = Dimension.fillToConstraints
                    },
            )
        }
    }

    /*if (!data.picArr.isNullOrEmpty()) {

        val imageWidth = (minOf(screenWidth, screenHeight) - 46 * density) / 3f / density

        val column = when (data.picArr.size) {
            in 1..3 -> 1
            in 4..6 -> 2
            in 7..9 -> 3
            else -> 0
        }

        val context = LocalContext.current
        LazyVerticalGrid(
            modifier = Modifier
                .padding(top = 10.dp)
                .height((column * imageWidth).dp + 3.dp * (column - 1)),
            columns = GridCells.Fixed(3)
        ) {
            itemsIndexed(data.picArr) { index, item ->

                val startPadding = if (index % 3 == 0) 0.dp else 3.dp
                val topPadding = if (index > 2) 3.dp else 0.dp

                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data("$item$SUFFIX_THUMBNAIL")
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .padding(start = startPadding, top = topPadding)
                        .squircleClip(16.dp)
                        .size(imageWidth.dp)
                )
            }
        }
    }*/
}

@Composable
fun FeedHeader(
    modifier: Modifier = Modifier,
    data: HomeFeedResponse.Data,
    onViewUser: (String) -> Unit,
    isFeedContent: Boolean,
    isFeedTop: Boolean,
    onReport: ((String, ReportType) -> Unit)? = null,
    onRemoveFromCollection: (() -> Unit)? = null,
    removingFromCollection: Boolean = false,
    onDelete: ((String, LikeType, String?) -> Unit)? = null,
    onBlockUser: ((String) -> Unit)? = null,
) {

    val vertical = if (isFeedContent) 12.dp else 10.dp
    ConstraintLayout(
        modifier = modifier.fillMaxWidth().wrapContentHeight(),
    ) {
        val (avatar, username, from, device, expand, stickTop) = createRefs()

        CoilLoader(
            url = data.userAvatar,
            modifier =
                Modifier.padding(top = vertical)
                    .clip(CircleShape)
                    .aspectRatio(1f, false)
                    .constrainAs(avatar) {
                        top.linkTo(username.top)
                        bottom.linkTo(device.bottom)
                        start.linkTo(parent.start)
                        height = Dimension.fillToConstraints
                    }
                    .clickable {
                        onViewUser(data.uid.orEmpty())
                    },
        )

        Text(
            modifier =
                Modifier.padding(
                        start = 10.dp,
                        top = vertical,
                        end = if (isFeedTop) 0.dp else if (!isFeedContent) 10.dp else 16.dp,
                    )
                    .constrainAs(username) {
                        start.linkTo(avatar.end)
                        top.linkTo(parent.top)
                        end.linkTo(
                            if (isFeedContent) parent.end
                            else if (data.isStickTop == 1) stickTop.start else expand.start,
                        )
                        width = Dimension.fillToConstraints
                    },
            text = data.username.orEmpty(),
            style = MiuixTheme.textStyles.headline2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (!isFeedContent && data.isStickTop == 1) {
            Text(
                text = stringResource(R.string.action_pin),
                modifier =
                    Modifier.padding(top = 10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MiuixTheme.colorScheme.surface)
                        .border(1.dp, MiuixTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                        .constrainAs(stickTop) {
                            top.linkTo(username.top)
                            bottom.linkTo(username.bottom)
                            end.linkTo(expand.start)
                        }
                        .padding(horizontal = 6.dp),
                color = MiuixTheme.colorScheme.primary,
                style = MiuixTheme.textStyles.headline2.copy(fontSize = 10.sp),
            )
        }

        if (isFeedContent || !data.infoHtml.isNullOrEmpty()) {
            val fromLabel =
                remember(isFeedContent, data.dateline, data.infoHtml) {
                    if (isFeedContent) fromToday(data.dateline ?: 0)
                    else data.infoHtml.orEmpty().richToString()
                }
            Text(
                modifier =
                    Modifier.padding(start = 10.dp).constrainAs(from) {
                        start.linkTo(avatar.end)
                        top.linkTo(username.bottom)
                    },
                text = fromLabel,
                style = MiuixTheme.textStyles.body2.copy(fontSize = 13.sp),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val deviceLabel = remember(data.deviceTitle) { data.deviceTitle?.richToString().orEmpty() }
        IconText(
            modifier =
                Modifier.padding(
                        start = 10.dp,
                        end = if (isFeedTop) 0.dp else if (!isFeedContent) 10.dp else 16.dp,
                    )
                    .constrainAs(device) {
                        start.linkTo(
                            if (isFeedContent || !data.infoHtml.isNullOrEmpty()) from.end
                            else avatar.end,
                        )
                        if (isFeedContent || !data.infoHtml.isNullOrEmpty())
                            bottom.linkTo(from.bottom)
                        else top.linkTo(username.bottom)
                        end.linkTo(parent.end)
                        width = Dimension.fillToConstraints
                    },
            imageVector = MiuixIconVectors.myDevice,
            title = deviceLabel,
            textSize = 13f,
        )

        if (!isFeedContent) {
            FeedOverflowMenu(
                data = data,
                onReport = onReport,
                onRemoveFromCollection = onRemoveFromCollection,
                removingFromCollection = removingFromCollection,
                onDelete = onDelete,
                onBlockUser = onBlockUser,
                modifier = Modifier.aspectRatio(1f, false).constrainAs(expand) {
                    top.linkTo(parent.top)
                    end.linkTo(parent.end)
                    bottom.linkTo(device.bottom)
                    height = Dimension.fillToConstraints
                },
            )
        }
    }
}

@Composable
internal fun FeedOverflowMenu(
    data: HomeFeedResponse.Data,
    modifier: Modifier = Modifier,
    onReport: ((String, ReportType) -> Unit)? = null,
    onRemoveFromCollection: (() -> Unit)? = null,
    removingFromCollection: Boolean = false,
    onDelete: ((String, LikeType, String?) -> Unit)? = null,
    onBlockUser: ((String) -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    MiuixMoreMenu(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_copy)) },
            onClick = {
                expanded = false
                context.copyText(getShareText(ShareType.FEED, data.id.orEmpty()))
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.menu_block)) },
            onClick = {
                expanded = false
                onBlockUser?.invoke(data.uid.orEmpty())
            },
        )
        if (isLogin) {
            DropdownMenuItem(
                text = { Text(stringResource(id = R.string.menu_report)) },
                onClick = {
                    expanded = false
                    onReport?.invoke(data.id.orEmpty(), ReportType.FEED)
                },
            )
        }
        onRemoveFromCollection?.let { remove ->
            DropdownMenuItem(
                text = { Text(stringResource(if (removingFromCollection) R.string.feed_uncollecting else R.string.feed_uncollect)) },
                textColor = MiuixTheme.colorScheme.error,
                enabled = !removingFromCollection,
                onClick = { expanded = false; remove() },
            )
        }
        if (data.uid == CookieUtil.uid) {
            DropdownMenuItem(
                text = { Text(stringResource(id = R.string.menu_delete)) },
                textColor = MiuixTheme.colorScheme.error,
                onClick = {
                    expanded = false
                    onDelete?.invoke(data.id.orEmpty(), LikeType.FEED, null)
                },
            )
        }
    }
}
