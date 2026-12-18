package com.example.c001apk.compose.ui.component.cards

import android.text.TextUtils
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.FavoriteReplyEntity
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.LinkText
import com.example.c001apk.compose.ui.component.MiuixMenuItem
import com.example.c001apk.compose.ui.component.MiuixMoreMenu
import com.example.c001apk.compose.util.CookieUtil
import com.example.c001apk.compose.util.DateUtils.fromToday
import com.example.c001apk.compose.util.ImageShowUtil
import com.example.c001apk.compose.util.ReportType
import com.example.c001apk.compose.util.largeImagePreviewUrl
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun FavoriteReplyCard(
    data: FavoriteReplyEntity,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onViewReply: (String, String) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onReport: (String, ReportType) -> Unit,
    onBlockUser: (String) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val openLabel = stringResource(R.string.action_view_replies)
    val pictures = remember(data.pic) { data.pictures }
    val displayTime = if (data.dateline > 0L) data.dateline else data.savedTime / 1000L
    val profileLabel = if (data.username.isBlank()) {
        stringResource(R.string.user_view_profile)
    } else {
        stringResource(R.string.user_view_named_profile, data.username)
    }
    val replyPrefix = if (
        data.replyToUsername.isNotBlank() &&
        data.replyToUid.isNotBlank() &&
        data.replyToUid.all(Char::isDigit) &&
        !data.message.startsWith("<a class=\"feed-link-reply")
    ) {
        val safeName = TextUtils.htmlEncode(data.replyToUsername)
        val mention = "<a class=\"feed-link-uname\" href=\"/u/${data.replyToUid}\">$safeName</a>"
        stringResource(R.string.feed_reply_to, mention) + ": "
    } else {
        ""
    }
    val bodyText = replyPrefix + data.message

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("favorite_reply_card_${data.id}")
            .semantics { onClick(label = openLabel, action = null) },
        cornerRadius = 14.dp,
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        onClick = { onViewReply(data.feedId, data.id) },
        onLongPress = data.message.takeIf(String::isNotBlank)?.let { { onCopyText(it) } },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 32.dp)
                        .then(
                            if (data.uid.isNotBlank() && data.uid != "0") {
                                Modifier.clickable(role = Role.Button, onClickLabel = profileLabel) {
                                    onViewUser(data.uid)
                                }
                            } else {
                                Modifier
                            },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CoilLoader(
                        url = data.userAvatar.takeIf(String::isNotBlank),
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MiuixTheme.colorScheme.secondaryContainer),
                    )
                    Text(
                        text = data.username.ifBlank { stringResource(R.string.label_user) },
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        text = stringResource(R.string.label_comment),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.primary,
                        modifier = Modifier
                            .squircleSurface(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f), 6.dp)
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                        maxLines = 1,
                    )
                    if (displayTime > 0L) {
                        Text(
                            text = fromToday(displayTime),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                FavoriteReplyMenu(
                    data = data,
                    onCopyText = onCopyText,
                    onViewFeed = onViewFeed,
                    onReport = onReport,
                    onBlockUser = onBlockUser,
                    onRemoveFavorite = onRemoveFavorite,
                )
            }

            if (bodyText.isNotBlank()) {
                LinkText(
                    modifier = Modifier.fillMaxWidth(),
                    text = bodyText,
                    textSize = 14f,
                    lineSpacingMultiplier = 1.2f,
                    onOpenLink = onOpenLink,
                )
            }

            if (pictures.isNotEmpty()) {
                FavoriteReplyPictures(pictures)
            }

            if (data.feedPreview.isNotBlank() || data.feedAuthor.isNotBlank()) {
                val postLabel = stringResource(R.string.notice_view_post)
                val sourceSummary = buildString {
                    if (data.feedAuthor.isNotBlank()) {
                        append("@")
                        append(data.feedAuthor)
                        if (data.feedPreview.isNotBlank()) append(": ")
                    }
                    append(data.feedPreview.ifBlank { postLabel })
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .squircleSurface(MiuixTheme.colorScheme.surface, 10.dp)
                        .clickable(role = Role.Button, onClickLabel = postLabel) {
                            onViewFeed(data.feedId, false)
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = sourceSummary,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteReplyMenu(
    data: FavoriteReplyEntity,
    onCopyText: (String?) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onReport: (String, ReportType) -> Unit,
    onBlockUser: (String) -> Unit,
    onRemoveFavorite: (String) -> Unit,
) {
    var expanded by remember(data.id) { mutableStateOf(false) }
    val loggedIn = LocalUserPreferences.current.isLogin
    val isOwnReply = data.uid.isNotBlank() && data.uid == CookieUtil.uid
    MiuixMoreMenu(expanded, onExpandedChange = { expanded = it }) {
        if (data.message.isNotBlank()) {
            MiuixMenuItem(
                text = { Text(stringResource(R.string.action_copy)) },
                onClick = {
                    expanded = false
                    onCopyText(data.message)
                },
            )
        }
        MiuixMenuItem(
            text = { Text(stringResource(R.string.notice_view_post)) },
            onClick = {
                expanded = false
                onViewFeed(data.feedId, false)
            },
        )
        if (!isOwnReply && data.uid.isNotBlank()) {
            MiuixMenuItem(
                text = { Text(stringResource(R.string.menu_block)) },
                onClick = {
                    expanded = false
                    onBlockUser(data.uid)
                },
            )
        }
        if (!isOwnReply && loggedIn) {
            MiuixMenuItem(
                text = { Text(stringResource(R.string.menu_report)) },
                onClick = {
                    expanded = false
                    onReport(data.id, ReportType.REPLY)
                },
            )
        }
        MiuixMenuItem(
            text = { Text(stringResource(R.string.action_unfavorite_reply)) },
            textColor = MiuixTheme.colorScheme.error,
            onClick = {
                expanded = false
                onRemoveFavorite(data.id)
            },
        )
    }
}

@Composable
private fun FavoriteReplyPictures(pictures: List<String>) {
    val context = LocalContext.current
    val userAgent = LocalUserPreferences.current.userAgent
    val openLabel = stringResource(R.string.feed_view_images, pictures.size.toString())
    val visibleCount = minOf(pictures.size, 3)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(visibleCount) { index ->
            Box(
                Modifier
                    .size(52.dp)
                    .squircleClip(8.dp)
                    .background(MiuixTheme.colorScheme.secondaryContainer)
                    .clickable(role = Role.Button, onClickLabel = openLabel) {
                        ImageShowUtil.startBigImgViewSimple(
                            context,
                            pictures,
                            userAgent = userAgent,
                            startingPage = index,
                        )
                    },
            ) {
                CoilLoader(
                    url = largeImagePreviewUrl(pictures[index]),
                    modifier = Modifier.matchParentSize(),
                )
                if (index == visibleCount - 1 && pictures.size > visibleCount) {
                    Text(
                        text = "+${pictures.size - visibleCount}",
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.dp)
                            .squircleSurface(Color.Black.copy(alpha = 0.56f), 5.dp)
                            .padding(horizontal = 4.dp),
                        color = Color.White,
                        style = MiuixTheme.textStyles.footnote1,
                    )
                }
            }
        }
    }
}
