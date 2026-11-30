package com.example.c001apk.compose.ui.topic

import android.icu.text.CompactDecimalFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.MiuixAlertDialog
import com.example.c001apk.compose.ui.component.MiuixDialogButton
import com.example.c001apk.compose.util.Utils.richToString
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal data class TopicDescriptionFollowAction(
    val label: String,
    val isFollowed: Boolean,
    val onClick: () -> Unit,
)

@Composable
internal fun TopicDescriptionCard(
    data: HomeFeedResponse.Data,
    followAction: TopicDescriptionFollowAction?,
    modifier: Modifier = Modifier,
) {
    val description = remember(data.intro, data.description) {
        listOfNotNull(data.intro, data.description)
            .firstNotNullOfOrNull { it.richToString().trim().takeIf(String::isNotEmpty) }
    }
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        CompactDecimalFormat.getInstance(locale, CompactDecimalFormat.CompactStyle.SHORT)
            .apply { maximumFractionDigits = 1 }
    }
    val stats = listOf(
        (data.hotNumTxt?.ifBlank { null } ?: data.hotNum) to R.string.stat_popularity,
        (data.feedCommentNumTxt?.ifBlank { null } ?: data.feedCommentNum ?: data.commentnum) to
            R.string.stat_discussions,
        data.followNum to R.string.stat_followed_by,
    ).mapNotNull { (rawCount, label) ->
        val count = rawCount?.trim()?.takeIf(String::isNotEmpty) ?: return@mapNotNull null
        stringResource(label, count.toLongOrNull()?.let { formatter.format(it) } ?: count)
    }.joinToString(" · ")
    val logo = data.logo?.takeIf(String::isNotBlank)
    if (description == null && stats.isEmpty() && logo == null && followAction == null) return

    val colors = MiuixTheme.colorScheme
    val textStyles = MiuixTheme.textStyles
    Card(
        modifier = modifier.fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("topic_description_card"),
        insideMargin = PaddingValues(16.dp),
        cornerRadius = 20.dp,
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            logo?.let {
                CoilLoader(
                    url = it,
                    contentScale = if (data.entityType == "product") ContentScale.Fit else ContentScale.Crop,
                    modifier = Modifier.size(52.dp).squircleClip(13.dp),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = data.title.orEmpty(),
                        modifier = Modifier.weight(1f),
                        style = textStyles.headline1,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    followAction?.let { action ->
                        Button(
                            onClick = action.onClick,
                            modifier = Modifier.testTag("topic_description_follow"),
                            minHeight = 36.dp,
                            insideMargin = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            colors = if (action.isFollowed) ButtonDefaults.buttonColors()
                                else ButtonDefaults.buttonColors(
                                    color = colors.primaryContainer,
                                    contentColor = colors.onPrimaryContainer,
                                ),
                        ) {
                            Text(action.label, style = textStyles.footnote1)
                        }
                    }
                }
                if (stats.isNotEmpty()) {
                    Text(stats, style = textStyles.footnote1, color = colors.onSurfaceVariantSummary)
                }
                if (description != null) {
                    var showDescription by rememberSaveable(data.id, description) { mutableStateOf(false) }
                    var hasOverflow by remember(description) { mutableStateOf(false) }
                    Text(
                        text = description,
                        style = textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { hasOverflow = it.hasVisualOverflow },
                    )
                    if (hasOverflow) {
                        TextButton(
                            text = stringResource(R.string.topic_expand_description),
                            onClick = { showDescription = true },
                        )
                    }
                    if (showDescription) {
                        MiuixAlertDialog(
                            onDismissRequest = { showDescription = false },
                            title = { Text(data.title.orEmpty()) },
                            text = { Text(description) },
                            confirmButton = {
                                MiuixDialogButton(onClick = { showDescription = false }) {
                                    Text(stringResource(R.string.action_close))
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
