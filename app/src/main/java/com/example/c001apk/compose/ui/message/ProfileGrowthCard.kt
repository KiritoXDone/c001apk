package com.example.c001apk.compose.ui.message

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.ffflist.FFFListType
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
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
        modifier = modifier.heightIn(min = 156.dp).testTag("profile_growth"),
        cornerRadius = 22.dp,
        onClick = onOpenAccount.takeIf { account == null },
        showIndication = account == null,
    ) {
        if (account == null) {
            Column(
                Modifier.fillMaxWidth().heightIn(min = 156.dp).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                Text(
                    stringResource(R.string.profile_login),
                    style = MiuixTheme.textStyles.title4,
                    color = MiuixTheme.colorScheme.primary,
                )
                Text(
                    stringResource(R.string.profile_login_summary),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        } else {
            ProfileGrowth(account, onOpenAccount)
            Spacer(Modifier.weight(1f))
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            ProfileStatistics(statistics, onOpenStatistic)
        }
    }
}

@Composable
private fun ProfileGrowth(account: ProfileAccount, onOpenAccount: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val textStyles = MiuixTheme.textStyles
    val current = account.experience.toLongOrNull()?.takeIf { it >= 0 }
    val required = account.nextLevelExperience.toLongOrNull()?.takeIf { it > 0 }
    val progress = if (current != null && required != null) {
        (current.toDouble() / required).coerceIn(0.0, 1.0).toFloat()
    } else null
    val nextLevel = account.level.toIntOrNull()?.takeIf { it in 0 until Int.MAX_VALUE }?.plus(1)
    val title = if (progress != null && progress < 1f && nextLevel != null) {
        stringResource(R.string.profile_growth_level_range, account.level, nextLevel)
    } else {
        stringResource(R.string.profile_growth)
    }

    Column(
        modifier = Modifier.fillMaxWidth().testTag("profile_growth_details")
            .clickable(
                onClickLabel = stringResource(R.string.profile_view_own),
                role = Role.Button,
                onClick = onOpenAccount,
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = textStyles.footnote1,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
            )
            if (progress != null) {
                Text(
                    text = stringResource(R.string.profile_growth_percent, (progress * 100).roundToInt()),
                    style = textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }
        if (progress != null && current != null && required != null) {
            LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth(), height = 5.dp)
            Text(
                text = if (current < required) stringResource(R.string.profile_experience_to_go, required - current)
                    else stringResource(R.string.profile_experience, account.experience, account.nextLevelExperience),
                modifier = Modifier.testTag("profile_experience"),
                style = textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun ProfileStatistics(values: List<String>, onOpen: (FFFListType) -> Unit) {
    val entries = listOf(
        FFFListType.FEED to R.string.label_feed,
        FFFListType.FOLLOW to R.string.follow,
        FFFListType.FAN to R.string.label_followers,
    )
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        for ((index, entry) in entries.withIndex()) {
            val (type, label) = entry
            Column(
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("profile_statistic_${type.name}")
                    .clickable(role = Role.Button) { onOpen(type) }.padding(horizontal = 4.dp, vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            ) {
                Text(
                    text = values.getOrNull(index)?.takeIf(String::isNotBlank) ?: "—",
                    style = MiuixTheme.textStyles.headline2,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(label),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
