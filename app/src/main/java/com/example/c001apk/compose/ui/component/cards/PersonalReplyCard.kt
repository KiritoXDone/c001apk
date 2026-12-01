package com.example.c001apk.compose.ui.component.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.filter.FilterScope
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.base.LikeType
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.IconText
import com.example.c001apk.compose.ui.component.LinkText
import com.example.c001apk.compose.ui.component.MiuixMenuItem
import com.example.c001apk.compose.ui.component.MiuixMoreMenu
import com.example.c001apk.compose.ui.component.OutlineLike
import com.example.c001apk.compose.ui.contentfilter.FilteredContentNotice
import com.example.c001apk.compose.ui.feed.resolveReplyCardLink
import com.example.c001apk.compose.util.CookieUtil
import com.example.c001apk.compose.util.ImageShowUtil
import com.example.c001apk.compose.util.ReportType
import com.example.c001apk.compose.util.largeImagePreviewUrl
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.LikeSelected
import top.yukonga.miuix.kmp.icon.glass.Reply
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PersonalReplyCard(
    data: HomeFeedResponse.Data,
    isSent: Boolean,
    onViewUser: (String) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onReport: ((String, ReportType) -> Unit)?,
    onLike: ((String, Int, LikeType) -> Unit)?,
    onDelete: ((String, LikeType, String?) -> Unit)?,
    onBlockUser: (String) -> Unit,
) {
    if (FilteredContentNotice(data, FilterScope.COMMENT)) return

    val id = data.id?.takeIf(String::isNotBlank)
    val link = resolveReplyCardLink(data.url, data.fid ?: data.feed?.id, id, data.rid)
    val onOpen = link.takeIf(String::isNotBlank)?.let { { onOpenLink(it, null) } }
    val openLabel = stringResource(R.string.action_view_replies)
    val recipient = data.rusername?.takeIf(String::isNotBlank)
    val recipientId = data.ruid?.takeIf { it.isNotBlank() && it != "0" }
    val pictures = remember(data.picArr, data.pic) {
        data.picArr.orEmpty().filter(String::isNotBlank)
            .ifEmpty { listOfNotNull(data.pic?.takeIf(String::isNotBlank)) }
    }
    val preferences = LocalUserPreferences.current
    val like = data.userAction?.like ?: 0

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            .testTag("personal_reply_card_${id ?: data.entityId}")
            .semantics { if (onOpen != null) onClick(label = openLabel, action = null) },
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        onClick = onOpen,
        onLongPress = data.message?.takeIf(String::isNotBlank)?.let { { onCopyText(it) } },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isSent && recipient != null && recipientId != null) {
                    val authorId = data.uid?.takeIf { it.isNotBlank() && it != "0" } ?: preferences.uid
                    val ownProfileLabel = stringResource(R.string.user_view_profile)
                    val avatarModifier = if (authorId.isNotBlank() && authorId != "0") {
                        Modifier.clickable(role = Role.Button) { onViewUser(authorId) }
                            .semantics { contentDescription = ownProfileLabel }
                    } else {
                        Modifier
                    }
                    Box(
                        modifier = Modifier.heightIn(min = 44.dp).then(avatarModifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        ActivityCardAvatar(
                            data.userAvatar?.takeIf(String::isNotBlank)
                                ?: data.userInfo?.userAvatar?.takeIf(String::isNotBlank)
                                ?: preferences.userAvatar.takeIf(String::isNotBlank),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp).clickable(
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.user_view_named_profile, recipient),
                        ) { onViewUser(recipientId) },
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            stringResource(R.string.feed_reply_to, "@$recipient"),
                            style = MiuixTheme.textStyles.body2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        ActivityCardTimestamp(data.dateline)
                    }
                } else {
                    ActivityCardAuthor(data, onViewUser, Modifier.weight(1f))
                }
                PersonalReplyMenu(
                    data = data,
                    isSent = isSent,
                    onCopyText = onCopyText,
                    onReport = onReport,
                    onDelete = onDelete,
                    onBlockUser = onBlockUser,
                )
            }
            if (!data.message.isNullOrBlank()) {
                val prefix = if (!isSent && recipient != null && recipientId != null &&
                    !data.message.startsWith("<a class=\"feed-link-reply")
                ) {
                    val mention = "<a class=\"feed-link-uname\" href=\"/u/$recipientId\">$recipient</a>"
                    stringResource(R.string.feed_reply_to, mention) + " "
                } else {
                    ""
                }
                LinkText(
                    modifier = Modifier.fillMaxWidth(),
                    text = prefix + data.message,
                    lineSpacingMultiplier = 1.25f,
                    onOpenLink = onOpenLink,
                )
            }
            if (pictures.isNotEmpty()) ReplyCardPictures(pictures)
            data.feed?.let { ReplyCardSource(it, onOpenLink) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconText(
                    modifier = Modifier.padding(vertical = 10.dp),
                    imageVector = MiuixIcons.Glass.Reply,
                    title = data.replynum ?: "0",
                    contentDescription = openLabel,
                    onClick = onOpen,
                )
                IconText(
                    modifier = Modifier.padding(vertical = 10.dp),
                    imageVector = if (like == 1) MiuixIcons.Glass.LikeSelected else MiuixIcons.Glass.OutlineLike,
                    title = data.likenum ?: "0",
                    contentDescription = stringResource(if (like == 1) R.string.action_unlike else R.string.action_like),
                    onClick = if (preferences.isLogin && onLike != null && id != null) {
                        { onLike(id, like, LikeType.REPLY) }
                    } else {
                        null
                    },
                    isLike = like == 1,
                )
            }
        }
    }
}

@Composable
private fun PersonalReplyMenu(
    data: HomeFeedResponse.Data,
    isSent: Boolean,
    onCopyText: (String?) -> Unit,
    onReport: ((String, ReportType) -> Unit)?,
    onDelete: ((String, LikeType, String?) -> Unit)?,
    onBlockUser: (String) -> Unit,
) {
    val canCopy = !data.message.isNullOrBlank()
    val id = data.id?.takeIf(String::isNotBlank)
    val uid = data.uid?.takeIf(String::isNotBlank)
    val isOwnReply = isSent || (uid != null && uid == CookieUtil.uid)
    val canDelete = isOwnReply && onDelete != null && id != null
    val canReport = !isOwnReply && LocalUserPreferences.current.isLogin && onReport != null && id != null
    val canBlock = !isOwnReply && uid != null
    if (!canCopy && !canDelete && !canReport && !canBlock) return

    var expanded by remember { mutableStateOf(false) }
    MiuixMoreMenu(expanded, onExpandedChange = { expanded = it }) {
        if (canCopy) {
            MiuixMenuItem(
                text = { Text(stringResource(R.string.action_copy)) },
                onClick = { expanded = false; onCopyText(data.message) },
            )
        }
        if (canBlock) {
            MiuixMenuItem(
                text = { Text(stringResource(R.string.menu_block)) },
                onClick = { expanded = false; onBlockUser(uid) },
            )
        }
        if (canReport) {
            MiuixMenuItem(
                text = { Text(stringResource(R.string.menu_report)) },
                onClick = { expanded = false; onReport(id, ReportType.REPLY) },
            )
        }
        if (canDelete) {
            MiuixMenuItem(
                text = { Text(stringResource(R.string.menu_delete)) },
                onClick = { expanded = false; onDelete(id, LikeType.REPLY, null) },
                textColor = MiuixTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun ReplyCardPictures(pictures: List<String>) {
    val context = LocalContext.current
    val userAgent = LocalUserPreferences.current.userAgent
    val openLabel = stringResource(R.string.feed_view_images, pictures.size.toString())
    val visibleCount = minOf(pictures.size, 3)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(visibleCount) { index ->
            Box(
                Modifier.size(64.dp).squircleClip(10.dp)
                    .background(MiuixTheme.colorScheme.secondaryContainer)
                    .clickable(role = Role.Button, onClickLabel = openLabel) {
                        ImageShowUtil.startBigImgViewSimple(
                            context, pictures, userAgent = userAgent, startingPage = index,
                        )
                    },
            ) {
                CoilLoader(url = largeImagePreviewUrl(pictures[index]), modifier = Modifier.matchParentSize())
                if (index == visibleCount - 1 && pictures.size > visibleCount) {
                    Text(
                        "+${pictures.size - visibleCount}",
                        modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
                            .squircleSurface(Color.Black.copy(alpha = 0.56f), 6.dp)
                            .padding(horizontal = 4.dp),
                        color = Color.White,
                        style = MiuixTheme.textStyles.footnote1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReplyCardSource(
    feed: HomeFeedResponse.Feed,
    onOpenLink: (String, String?) -> Unit,
) {
    val summary = remember(feed.message) { plainActivityText(feed.message) }
    val url = feed.url?.takeIf(String::isNotBlank)
        ?: feed.id?.takeIf(String::isNotBlank)?.let { "/feed/$it" }
    val openLabel = stringResource(R.string.notice_view_post)
    Row(
        modifier = Modifier.fillMaxWidth().squircleSurface(MiuixTheme.colorScheme.surface, 12.dp)
            .then(
                if (url != null) Modifier.clickable(role = Role.Button, onClickLabel = openLabel) {
                    onOpenLink(url, null)
                } else Modifier,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        feed.pic?.takeIf(String::isNotBlank)?.let {
            CoilLoader(url = largeImagePreviewUrl(it), modifier = Modifier.size(44.dp).squircleClip(8.dp))
        }
        Column(Modifier.weight(1f)) {
            feed.username?.takeIf(String::isNotBlank)?.let {
                Text("@$it", style = MiuixTheme.textStyles.body2, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                summary.ifBlank { openLabel },
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
