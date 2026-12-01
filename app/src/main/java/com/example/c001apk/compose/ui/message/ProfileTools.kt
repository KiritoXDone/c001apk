package com.example.c001apk.compose.ui.message

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.component.OutlineLike
import com.example.c001apk.compose.ui.ffflist.FFFListType
import com.example.c001apk.compose.ui.history.HistoryType
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.BookmarkOutline
import top.yukonga.miuix.kmp.icon.glass.ClockOutline
import top.yukonga.miuix.kmp.icon.glass.FolderOutline
import top.yukonga.miuix.kmp.icon.glass.Reply
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ProfileTools(
    onOpenHistory: (HistoryType) -> Unit,
    onOpenAccountList: (FFFListType) -> Unit,
) {
    Column {
        SmallTitle(
            text = stringResource(R.string.profile_collections_and_history),
            insideMargin = PaddingValues(start = 12.dp, top = 4.dp, end = 12.dp, bottom = 6.dp),
            textColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
            ProfileTool(
                type = FFFListType.FAV,
                title = stringResource(R.string.profile_local_favorites),
                icon = MiuixIcons.Glass.BookmarkOutline,
                onClick = { onOpenHistory(HistoryType.FAV) },
            )
            ProfileTool(
                type = FFFListType.COLLECTION,
                title = stringResource(R.string.profile_collections),
                icon = MiuixIcons.Glass.FolderOutline,
                endLabel = stringResource(R.string.login_account),
                onClick = { onOpenAccountList(FFFListType.COLLECTION) },
            )
            ProfileTool(
                type = FFFListType.HISTORY,
                title = stringResource(R.string.profile_history),
                icon = MiuixIcons.Glass.ClockOutline,
                onClick = { onOpenHistory(HistoryType.HISTORY) },
            )
            ProfileTool(
                type = FFFListType.LIKE,
                title = stringResource(R.string.profile_likes),
                icon = MiuixIcons.Glass.OutlineLike,
                onClick = { onOpenAccountList(FFFListType.LIKE) },
            )
            ProfileTool(
                type = FFFListType.REPLY,
                title = stringResource(R.string.profile_replies),
                icon = MiuixIcons.Glass.Reply,
                onClick = { onOpenAccountList(FFFListType.REPLY) },
            )
        }
    }
}

@Composable
private fun ProfileTool(
    type: FFFListType,
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    endLabel: String? = null,
) {
    ArrowPreference(
        title = title,
        modifier = Modifier.testTag("profile_tool_${type.name}"),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        startAction = {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.padding(end = 10.dp).size(20.dp),
                tint = MiuixTheme.colorScheme.onSurface,
            )
        },
        endActions = {
            if (endLabel != null) {
                Text(
                    text = endLabel,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        },
        onClick = onClick,
    )
}
