package com.example.c001apk.compose.ui.message

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.ffflist.FFFListType
import com.example.c001apk.compose.ui.notification.NoticeType
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Email
import top.yukonga.miuix.kmp.icon.glass.NotificationOutline
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val BadgeRedLight = Color(0xFFF2483F)
private val BadgeRedDark = Color(0xFFFF453A)
private val NoticeIconLight = Color(0xFF3482FF)
private val NoticeIconDark = Color(0xFF2D6EE0)
private val MessageIconLight = Color(0xFF5B6CF9)
private val MessageIconDark = Color(0xFF4D5CE0)

@Composable
internal fun ProfileDashboard(
    account: ProfileAccount?,
    statistics: List<String>,
    counts: Map<NoticeType, Int?>,
    onOpenAccount: () -> Unit,
    onOpenStatistic: (FFFListType) -> Unit,
    onViewNotice: (NoticeType) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ProfileGrowthCard(
            account = account,
            statistics = statistics,
            onOpenAccount = onOpenAccount,
            onOpenStatistic = onOpenStatistic,
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            ProfileSectionTitle(stringResource(R.string.message))
            Card(modifier = Modifier.fillMaxWidth()) {
                for (entry in MessageEntry.entries) {
                    ProfileMessageRow(
                        entry = entry,
                        count = entry.unreadCount(counts),
                        onClick = { onViewNotice(entry.destination) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileMessageRow(
    entry: MessageEntry,
    count: Int,
    onClick: () -> Unit,
) {
    val label = stringResource(entry.titleRes)
    val summary = stringResource(
        if (entry == MessageEntry.NOTICES) R.string.profile_notifications_summary
        else R.string.profile_messages_summary,
    )
    val icon = if (entry == MessageEntry.NOTICES) MiuixIcons.Glass.NotificationOutline else MiuixIcons.Glass.Email
    val lightBg = if (entry == MessageEntry.NOTICES) NoticeIconLight else MessageIconLight
    val darkBg = if (entry == MessageEntry.NOTICES) NoticeIconDark else MessageIconDark
    val description = if (count > 0) {
        stringResource(R.string.unread_description, label, count.toString())
    } else {
        label
    }
    ArrowPreference(
        title = label,
        summary = summary,
        modifier = Modifier.heightIn(min = 56.dp)
            .testTag("profile_message_${entry.name}")
            .semantics { contentDescription = description },
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        startAction = {
            ProfileCategoryIcon(icon = icon, lightColor = lightBg, darkColor = darkBg)
        },
        endActions = {
            if (count > 0) {
                ProfileUnreadBadge(count)
            }
        },
        onClick = onClick,
    )
}

@Composable
private fun ProfileUnreadBadge(count: Int) {
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val displayed = if (count > 99) "99+" else count.toString()
    Box(
        modifier = Modifier.widthIn(min = 18.dp).heightIn(min = 18.dp)
            .clip(CircleShape)
            .background(if (isDark) BadgeRedDark else BadgeRedLight)
            .padding(horizontal = 5.5.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = displayed,
            style = MiuixTheme.textStyles.footnote1.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
internal fun ProfileSectionTitle(text: String) {
    SmallTitle(
        text = text,
        insideMargin = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 6.dp),
        textColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
}

@Composable
internal fun ProfileCategoryIcon(
    icon: ImageVector,
    lightColor: Color,
    darkColor: Color,
) {
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    Box(
        modifier = Modifier.padding(end = 12.dp).size(28.dp)
            .squircleBackground(if (isDark) darkColor else lightColor, 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
            tint = Color.White,
        )
    }
}
