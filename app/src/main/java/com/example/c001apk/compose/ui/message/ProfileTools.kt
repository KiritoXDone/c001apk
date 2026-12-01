package com.example.c001apk.compose.ui.message

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.BookmarkOutline
import top.yukonga.miuix.kmp.icon.glass.ClockOutline
import top.yukonga.miuix.kmp.icon.glass.MapAlbum
import top.yukonga.miuix.kmp.icon.glass.Reply
import top.yukonga.miuix.kmp.preference.ArrowPreference

@Composable
internal fun ProfileTools(
    onOpenHistory: (HistoryType) -> Unit,
    onOpenAccountList: (FFFListType) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ProfileSectionTitle(stringResource(R.string.profile_collections_and_history))
            Card(modifier = Modifier.fillMaxWidth()) {
                ProfileToolRow(
                    type = FFFListType.FAV,
                    title = stringResource(R.string.profile_collections),
                    icon = MiuixIcons.Glass.BookmarkOutline,
                    onClick = { onOpenHistory(HistoryType.FAV) },
                )
                ProfileToolRow(
                    type = FFFListType.HISTORY,
                    title = stringResource(R.string.profile_history),
                    icon = MiuixIcons.Glass.ClockOutline,
                    onClick = { onOpenHistory(HistoryType.HISTORY) },
                )
                ProfileToolRow(
                    type = FFFListType.RECENT,
                    title = stringResource(R.string.profile_recent),
                    icon = MiuixIcons.Glass.MapAlbum,
                    onClick = { onOpenAccountList(FFFListType.RECENT) },
                )
            }
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            ProfileSectionTitle(stringResource(R.string.profile_interactions))
            Card(modifier = Modifier.fillMaxWidth()) {
                ProfileToolRow(
                    type = FFFListType.LIKE,
                    title = stringResource(R.string.profile_likes),
                    icon = MiuixIcons.Glass.OutlineLike,
                    onClick = { onOpenAccountList(FFFListType.LIKE) },
                )
                ProfileToolRow(
                    type = FFFListType.REPLY,
                    title = stringResource(R.string.profile_replies),
                    icon = MiuixIcons.Glass.Reply,
                    onClick = { onOpenAccountList(FFFListType.REPLY) },
                )
            }
        }
    }
}

@Composable
private fun ProfileToolRow(
    type: FFFListType,
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    ArrowPreference(
        title = title,
        modifier = Modifier.heightIn(min = 56.dp).testTag("profile_tool_${type.name}"),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        startAction = { ProfileCategoryIcon(icon) },
        onClick = onClick,
    )
}
