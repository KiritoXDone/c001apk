package com.example.c001apk.compose.ui.component.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.markdown.MarkdownContent
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.base.LikeType
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.OutlineLike
import com.example.c001apk.compose.ui.component.rememberHapticClick
import com.example.c001apk.compose.ui.feed.resolveReplyCardLink
import com.example.c001apk.compose.util.DateUtils.fromToday
import com.example.c001apk.compose.util.ReportType
import com.example.c001apk.compose.util.largeImagePreviewUrl
import org.jsoup.Jsoup
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.LikeSelected
import top.yukonga.miuix.kmp.icon.glass.LockFill
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun LikedContentPreviewCard(
    data: HomeFeedResponse.Data,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onLike: ((String, Int, LikeType) -> Unit)?,
    onReport: ((String, ReportType) -> Unit)?,
    onDelete: ((String, LikeType, String?) -> Unit)?,
    onBlockUser: (String) -> Unit,
) {
    val isReply = data.entityType == "feed_reply"
    val id = data.id?.takeIf(String::isNotBlank)
    val url = if (isReply) {
        resolveReplyCardLink(data.url, data.fid ?: data.feed?.id, id, data.rid)
    } else {
        data.url.orEmpty()
    }
    val onOpen = when {
        !isReply && id != null -> { { onViewFeed(id, false) } }
        url.isNotBlank() -> { { onOpenLink(url, null) } }
        else -> null
    }
    val title = remember(data.messageTitle, data.vote?.messageTitle) {
        plainActivityText(data.messageTitle).ifBlank { plainActivityText(data.vote?.messageTitle) }
    }
    val summary = remember(data.message, data.extraTitle, data.extraUrl) {
        val source = data.message.orEmpty()
        val markdown = MarkdownContent.parse(source)
        val text = if (markdown.isMarkdown) markdown.preview else source
        val preview = plainActivityText(text)
            .ifBlank { plainActivityText(data.extraTitle).ifBlank { data.extraUrl.orEmpty() } }
        if (preview.length > 240) preview.take(240).trimEnd() + "…" else preview
    }
    val thumbnail = data.pic?.takeIf(String::isNotBlank)
        ?: data.picArr?.firstOrNull(String::isNotBlank)
        ?: data.messageCover?.takeIf(String::isNotBlank)
        ?: data.extraPic?.takeIf(String::isNotBlank)
    val openLabel = stringResource(if (isReply) R.string.action_view_replies else R.string.notice_view_post)
    val colors = MiuixTheme.colorScheme
    val like = data.userAction?.like
    val isLogin = LocalUserPreferences.current.isLogin

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            .testTag("liked_content_preview_card_${id ?: data.entityId}")
            .semantics { if (onOpen != null) onClick(label = openLabel, action = null) },
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        onClick = onOpen,
        onLongPress = data.message?.takeIf(String::isNotBlank)?.let { { onCopyText(it) } },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ActivityCardAuthor(data, onViewUser, Modifier.weight(1f))
            if (data.publishStatus == 1) {
                Icon(
                    MiuixIcons.Glass.LockFill,
                    contentDescription = stringResource(R.string.label_private),
                    modifier = Modifier.size(16.dp),
                    tint = colors.onSurfaceVariantSummary,
                )
            }
            if (isLogin && onLike != null && id != null && like != null) {
                val liked = like == 1
                IconButton(
                    modifier = Modifier.size(44.dp),
                    onClick = rememberHapticClick {
                        onLike(id, like, if (isReply) LikeType.REPLY else LikeType.FEED)
                    },
                ) {
                    Icon(
                        if (liked) MiuixIcons.Glass.LikeSelected else MiuixIcons.Glass.OutlineLike,
                        contentDescription = stringResource(if (liked) R.string.action_unlike else R.string.action_like),
                        modifier = Modifier.size(18.dp),
                        tint = if (liked) colors.primary else colors.onSurfaceVariantSummary,
                    )
                }
            }
            if (!isReply && id != null) {
                FeedOverflowMenu(data, onReport = onReport, onDelete = onDelete, onBlockUser = onBlockUser)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (title.isNotEmpty()) {
                    Text(
                        title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MiuixTheme.textStyles.headline2,
                    )
                }
                if (summary.isNotEmpty() || title.isEmpty()) {
                    Text(
                        summary.ifEmpty { openLabel },
                        maxLines = if (title.isEmpty()) 3 else 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MiuixTheme.textStyles.body2,
                        color = if (title.isEmpty()) colors.onSurface else colors.onSurfaceVariantSummary,
                    )
                }
            }
            thumbnail?.let {
                CoilLoader(
                    url = largeImagePreviewUrl(it),
                    modifier = Modifier.size(68.dp).squircleClip(10.dp).background(colors.secondaryContainer),
                )
            }
        }
    }
}

@Composable
internal fun ActivityCardAuthor(
    data: HomeFeedResponse.Data,
    onViewUser: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = data.username?.takeIf(String::isNotBlank) ?: data.userInfo?.username
    val uid = data.uid?.takeIf(String::isNotBlank) ?: data.userInfo?.uid
    val profileLabel = if (name.isNullOrBlank()) {
        stringResource(R.string.user_view_profile)
    } else {
        stringResource(R.string.user_view_named_profile, name)
    }
    Row(
        modifier = modifier.heightIn(min = 44.dp).then(
            if (!uid.isNullOrBlank() && uid != "0") {
                Modifier.clickable(role = Role.Button, onClickLabel = profileLabel) { onViewUser(uid) }
            } else {
                Modifier
            },
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ActivityCardAvatar(data.userAvatar?.takeIf(String::isNotBlank) ?: data.userInfo?.userAvatar)
        Column {
            Text(
                name?.takeIf(String::isNotBlank) ?: stringResource(R.string.label_user),
                style = MiuixTheme.textStyles.body2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ActivityCardTimestamp(data.dateline)
        }
    }
}

@Composable
internal fun ActivityCardAvatar(url: String?) {
    CoilLoader(
        url = url,
        modifier = Modifier.size(28.dp).clip(CircleShape)
            .background(MiuixTheme.colorScheme.secondaryContainer),
    )
}

@Composable
internal fun ActivityCardTimestamp(timestamp: Long?) {
    timestamp?.takeIf { it > 0 }?.let {
        Text(
            fromToday(it),
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal fun plainActivityText(source: String?): String =
    Jsoup.parseBodyFragment(source.orEmpty()).text()
