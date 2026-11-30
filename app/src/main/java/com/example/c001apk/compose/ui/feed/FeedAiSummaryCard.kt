package com.example.c001apk.compose.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.FeedAiSummaryState
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.AiWriting
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun FeedAiSummaryCard(
    state: FeedAiSummaryState,
    modifier: Modifier = Modifier,
) {
    val modelName =
        when (state) {
            FeedAiSummaryState.Hidden -> return
            is FeedAiSummaryState.Loading -> state.modelName
            is FeedAiSummaryState.Success -> state.modelName
        }
    val colors = MiuixTheme.colorScheme

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .squircleClip(16.dp)
                .background(colors.surfaceContainerHigh)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("feed_ai_summary_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = MiuixIcons.Glass.AiWriting,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.feed_ai_summary_title),
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.Medium,
                color = colors.primary,
            )
            Spacer(Modifier.weight(1f))
            if (!modelName.isNullOrBlank()) {
                Text(
                    text = modelName,
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }

        when (state) {
            FeedAiSummaryState.Hidden -> Unit

            is FeedAiSummaryState.Loading -> {
                if (state.text.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        InfiniteProgressIndicator(Modifier.size(14.dp))
                        Text(
                            text =
                                stringResource(
                                    if (state.isPreparingContext) R.string.feed_ai_summary_preparing
                                    else R.string.feed_ai_summary_generating,
                                ),
                            style = MiuixTheme.textStyles.body2,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                } else {
                    Text(
                        text = state.text,
                        style = MiuixTheme.textStyles.body2,
                        lineHeight = 22.sp,
                        color = colors.onSurface,
                        modifier = Modifier.fillMaxWidth().testTag("feed_ai_summary_text"),
                    )
                }
            }

            is FeedAiSummaryState.Success -> {
                Text(
                    text = state.text,
                    style = MiuixTheme.textStyles.body2,
                    lineHeight = 22.sp,
                    color = colors.onSurface,
                    modifier = Modifier.fillMaxWidth().testTag("feed_ai_summary_text"),
                )
            }
        }

        Text(
            text = stringResource(R.string.feed_ai_summary_disclaimer),
            fontSize = 11.sp,
            color = colors.onSurfaceVariantSummary,
        )
    }
}
