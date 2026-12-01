package com.example.c001apk.compose.ui.message

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.OutlineLike
import com.example.c001apk.compose.ui.ffflist.FFFListType
import com.example.c001apk.compose.ui.notification.NoticeType
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Email
import top.yukonga.miuix.kmp.icon.glass.FavoriteOutline
import top.yukonga.miuix.kmp.icon.glass.MapAlbum
import top.yukonga.miuix.kmp.icon.glass.NotificationOutline
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ProfileDashboard(
    account: ProfileAccount?,
    statistics: List<String>,
    counts: Map<NoticeType, Int?>,
    onOpenAccount: () -> Unit,
    onOpenStatistic: (FFFListType) -> Unit,
    onViewNotice: (NoticeType) -> Unit,
    onOpenRecent: () -> Unit,
) {
    val gap = 12.dp
    val growth: @Composable (Modifier) -> Unit = { modifier ->
        ProfileGrowthCard(account, statistics, onOpenAccount, onOpenStatistic, modifier)
    }
    val message: @Composable (MessageEntry, Modifier, Boolean, Boolean) -> Unit =
        { entry, modifier, accent, centered ->
            val icon = when (entry) {
                MessageEntry.NOTICES -> MiuixIcons.Glass.NotificationOutline
                MessageEntry.LIKES -> MiuixIcons.Glass.OutlineLike
                MessageEntry.FOLLOWS -> MiuixIcons.Glass.FavoriteOutline
                MessageEntry.MESSAGES -> MiuixIcons.Glass.Email
            }
            ProfileShortcut(
                label = stringResource(entry.titleRes),
                icon = icon,
                count = entry.unreadCount(counts),
                modifier = modifier,
                tag = "profile_message_${entry.name}",
                isAccented = accent,
                isCentered = centered,
                onClick = { onViewNotice(entry.destination) },
            )
        }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val canShowColumns = maxWidth >= 300.dp * LocalDensity.current.fontScale
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            if (canShowColumns) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    growth(Modifier.weight(1.35f).fillMaxHeight())
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        message(MessageEntry.NOTICES, Modifier.weight(1f).fillMaxWidth(), true, false)
                        message(MessageEntry.MESSAGES, Modifier.weight(1f).fillMaxWidth(), false, false)
                    }
                }
            } else {
                growth(Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    message(MessageEntry.NOTICES, Modifier.weight(1f).fillMaxHeight(), true, false)
                    message(MessageEntry.MESSAGES, Modifier.weight(1f).fillMaxHeight(), false, false)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                message(MessageEntry.LIKES, Modifier.weight(1f).fillMaxHeight(), false, true)
                message(MessageEntry.FOLLOWS, Modifier.weight(1f).fillMaxHeight(), false, true)
                ProfileShortcut(
                    label = stringResource(R.string.profile_recent),
                    icon = MiuixIcons.Glass.MapAlbum,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    tag = "profile_tool_RECENT",
                    isCentered = true,
                    onClick = onOpenRecent,
                )
            }
        }
    }
}

@Composable
private fun ProfileShortcut(
    label: String,
    icon: ImageVector,
    modifier: Modifier,
    tag: String,
    count: Int = 0,
    isAccented: Boolean = false,
    isCentered: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val foreground = if (isAccented) colors.primary else colors.onSurface
    val accentAlpha = if (LocalUserPreferences.current.isDarkMode()) 0.16f else 0.11f
    val background = if (isAccented) colors.primary.copy(alpha = accentAlpha).compositeOver(colors.surface)
        else colors.surfaceContainer
    val description = if (count > 0) stringResource(R.string.unread_description, label, count.toString()) else label
    Card(
        modifier = modifier.heightIn(min = if (isCentered) 68.dp else 72.dp),
        colors = CardDefaults.defaultColors(color = background, contentColor = foreground),
        cornerRadius = if (isCentered) 20.dp else 22.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f).testTag(tag)
                .semantics { contentDescription = description }
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = if (isCentered) 6.dp else 14.dp, vertical = 10.dp),
            horizontalAlignment = if (isCentered) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = if (isCentered) Arrangement.spacedBy(5.dp, Alignment.CenterVertically)
                else Arrangement.spacedBy(5.dp, Alignment.Bottom),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
                horizontalArrangement = if (isCentered) Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                    else Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = foreground)
                if (count > 0) {
                    val displayedCount = if (count > 99) "99+" else count.toString()
                    Text(
                        text = if (isAccented) stringResource(R.string.profile_unread_count, displayedCount) else displayedCount,
                        modifier = Modifier.padding(start = 2.dp).squircleBackground(colors.primary, 8.dp)
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onPrimary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Text(
                text = label,
                modifier = Modifier.clearAndSetSemantics {},
                style = if (isCentered) MiuixTheme.textStyles.footnote1 else MiuixTheme.textStyles.body2,
                color = foreground,
                fontWeight = FontWeight.SemiBold,
                textAlign = if (isCentered) TextAlign.Center else TextAlign.Start,
            )
        }
    }
}
