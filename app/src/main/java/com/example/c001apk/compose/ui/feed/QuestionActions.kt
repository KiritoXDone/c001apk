package com.example.c001apk.compose.ui.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.ANSWER_TYPE
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.model.QuestionReference
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.MiuixActionButton
import com.example.c001apk.compose.ui.component.rememberHapticClick
import com.example.c001apk.compose.ui.feed.reply.AnswerTarget
import com.example.c001apk.compose.util.CoolapkLink
import com.example.c001apk.compose.util.CoolapkLinkTarget
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun HomeFeedResponse.Data.questionIdOrNull(): String? {
    val questionId = when {
        isQuestionFeed -> id
        feedType == ANSWER_TYPE -> {
            val url = (extraData as? QuestionReference)?.questionUrl
            val question = url?.let { CoolapkLink.resolve(it) } as? CoolapkLinkTarget.Feed
            (question?.id ?: fid)?.takeUnless { it == id }
        }
        else -> null
    }
    return questionId?.takeIf { (it.toLongOrNull() ?: 0) > 0 }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuestionActions(
    feed: HomeFeedResponse.Data,
    questionId: String,
    isPublic: Boolean,
    updatingFollow: Boolean,
    onToggleFollow: () -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onWriteAnswer: (AnswerTarget) -> Unit,
) {
    val preferences = LocalUserPreferences.current
    val canWrite = preferences.isLogin && !isPublic
    if (!canWrite && feed.isQuestionFeed && feed.questionFollowers == null) return
    val question = feed.extraData as? QuestionReference
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (feed.isQuestionFeed) {
            feed.questionFollowers?.let { count ->
                Text(
                    text = pluralStringResource(R.plurals.question_followers, count, count),
                    modifier = Modifier.align(Alignment.CenterVertically),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            if (canWrite) {
                MiuixActionButton(
                    modifier = Modifier.testTag("question_follow"),
                    enabled = !updatingFollow,
                    onClick = rememberHapticClick(onClick = onToggleFollow),
                ) {
                    Text(stringResource(if (feed.isQuestionFollowed) R.string.menu_unfollow else R.string.question_follow))
                }
            }
        } else {
            val count = question?.questionAnswerNum ?: 0
            MiuixActionButton(
                modifier = Modifier.testTag("question_view_answers"),
                onClick = rememberHapticClick { onViewFeed(questionId, true) },
            ) {
                Text(
                    if (count > 0) pluralStringResource(R.plurals.question_view_answers, count, count)
                    else stringResource(R.string.question_view),
                )
            }
        }
        if (canWrite) {
            val title = question?.questionTitle?.takeIf { it.isNotBlank() } ?: feed.messageTitle ?: feed.title.orEmpty()
            MiuixActionButton(
                modifier = Modifier.testTag("question_write"),
                onClick = rememberHapticClick {
                    onWriteAnswer(AnswerTarget(questionId, title, preferences.accountRevision))
                },
            ) {
                Text(stringResource(R.string.question_write), color = MiuixTheme.colorScheme.primary)
            }
        }
    }
}
