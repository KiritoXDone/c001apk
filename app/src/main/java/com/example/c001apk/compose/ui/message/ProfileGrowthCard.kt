package com.example.c001apk.compose.ui.message

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.component.UserLevelBadge
import com.example.c001apk.compose.ui.ffflist.FFFListType
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

internal data class ProfileAccount(
    val name: String,
    val avatar: String,
    val level: String,
    val experience: String,
    val nextLevelExperience: String,
)

@Composable
internal fun ProfileGrowthCard(
    account: ProfileAccount?,
    statistics: List<String>,
    onOpenAccount: () -> Unit,
    onOpenStatistic: (FFFListType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth().testTag("profile_growth"),
        onClick = onOpenAccount.takeIf { account == null },
        showIndication = account == null,
    ) {
        if (account == null) {
            ProfileGuestBanner(onOpenAccount)
        } else {
            ProfileIdentityHeader(account, onOpenAccount)
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            ProfileStatistics(statistics, onOpenStatistic)
        }
    }
}

@Composable
private fun ProfileGuestBanner(onLogin: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileAvatar(url = "", size = 60.dp)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = stringResource(R.string.profile_login),
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.profile_login_summary),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Button(
            onClick = onLogin,
            colors = ButtonDefaults.buttonColorsPrimary(),
            minHeight = 34.dp,
            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 7.dp),
        ) {
            Text(
                text = stringResource(R.string.login_title),
                style = MiuixTheme.textStyles.body2,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun ProfileIdentityHeader(account: ProfileAccount, onOpenAccount: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val textStyles = MiuixTheme.textStyles
    val name = account.name.takeIf(String::isNotBlank) ?: stringResource(R.string.accounts_default_name)
    val current = account.experience.toLongOrNull()?.takeIf { it >= 0 }
    val required = account.nextLevelExperience.toLongOrNull()?.takeIf { it > 0 }
    val progress = if (current != null && required != null) {
        (current.toDouble() / required).coerceIn(0.0, 1.0).toFloat()
    } else null

    Row(
        modifier = Modifier.fillMaxWidth().testTag("profile_growth_details")
            .clickable(
                onClickLabel = stringResource(R.string.profile_view_own),
                role = Role.Button,
                onClick = onOpenAccount,
            )
            .padding(start = 16.dp, top = 18.dp, end = 16.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileAvatar(url = account.avatar, size = 60.dp)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = name,
                    modifier = Modifier.weight(1f, fill = false),
                    style = textStyles.headline1,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                account.level.takeIf(String::isNotBlank)?.let { level ->
                    UserLevelBadge(level = level, modifier = Modifier.testTag("profile_level"))
                }
            }
            if (current != null && required != null) {
                Text(
                    text = if (current < required) {
                        stringResource(R.string.profile_experience_to_go, required - current)
                    } else {
                        stringResource(R.string.profile_experience, account.experience, account.nextLevelExperience)
                    },
                    modifier = Modifier.testTag("profile_experience"),
                    style = textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (progress != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LinearProgressIndicator(
                        progress = progress,
                        modifier = Modifier.weight(1f),
                        height = 3.5.dp,
                    )
                    Text(
                        text = stringResource(R.string.profile_growth_percent, (progress * 100).roundToInt()),
                        style = textStyles.footnote1.copy(fontFeatureSettings = "tnum"),
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                    )
                }
            }
        }
        Icon(
            imageVector = MiuixIcons.Glass.ChevronForward,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = colors.onSurfaceVariantSummary.copy(alpha = 0.65f),
        )
    }
}

@Composable
private fun ProfileStatistics(values: List<String>, onOpen: (FFFListType) -> Unit) {
    val entries = listOf(
        FFFListType.FEED to R.string.label_feed,
        FFFListType.FOLLOW to R.string.follow,
        FFFListType.FAN to R.string.label_followers,
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
    ) {
        for ((index, entry) in entries.withIndex()) {
            val (type, label) = entry
            Column(
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    .squircleClip(12.dp)
                    .testTag("profile_statistic_${type.name}")
                    .clickable(role = Role.Button) { onOpen(type) }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            ) {
                Text(
                    text = values.getOrNull(index)?.takeIf(String::isNotBlank) ?: "—",
                    style = MiuixTheme.textStyles.headline2.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(label),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
