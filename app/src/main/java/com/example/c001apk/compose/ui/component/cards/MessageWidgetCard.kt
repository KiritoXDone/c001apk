package com.example.c001apk.compose.ui.component.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.component.OutlineLike
import com.example.c001apk.compose.ui.ffflist.FFFListType
import com.example.c001apk.compose.ui.history.HistoryType
import com.example.c001apk.compose.util.CookieUtil
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.BookmarkOutline
import top.yukonga.miuix.kmp.icon.glass.ClockOutline
import top.yukonga.miuix.kmp.icon.glass.FolderOutline
import top.yukonga.miuix.kmp.icon.glass.MapAlbum
import top.yukonga.miuix.kmp.icon.glass.Reply
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun MessageWidgetCard(
    modifier: Modifier = Modifier,
    onViewFFFList: (String?, String) -> Unit,
    onViewHistory: (String) -> Unit,
) {
    val tools = listOf(
        ProfileTool(stringResource(R.string.profile_local_favorites), MiuixIcons.Glass.BookmarkOutline, FFFListType.FAV),
        ProfileTool(stringResource(R.string.profile_history), MiuixIcons.Glass.ClockOutline, FFFListType.HISTORY),
        ProfileTool(stringResource(R.string.profile_recent), MiuixIcons.Glass.MapAlbum, FFFListType.RECENT),
        ProfileTool(stringResource(R.string.profile_collections), MiuixIcons.Glass.FolderOutline, FFFListType.COLLECTION),
        ProfileTool(stringResource(R.string.profile_likes), MiuixIcons.Glass.OutlineLike, FFFListType.LIKE),
        ProfileTool(stringResource(R.string.profile_replies), MiuixIcons.Glass.Reply, FFFListType.REPLY),
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ProfileLayoutDefaults.ItemSpacing),
    ) {
        tools.chunked(2).forEach { rowTools ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ProfileLayoutDefaults.ItemSpacing),
            ) {
                rowTools.forEach { tool ->
                    Card(Modifier.weight(1f)) {
                        BasicComponent(
                            modifier = Modifier.testTag("profile_tool_${tool.destination.name}"),
                            title = tool.title,
                            role = Role.Button,
                            startAction = {
                                Icon(
                                    tool.icon,
                                    null,
                                    Modifier.size(ProfileLayoutDefaults.LeadingIconSize),
                                    tint = MiuixTheme.colorScheme.onSurface,
                                )
                            },
                            onClick = {
                                when (tool.destination) {
                                    FFFListType.FAV -> onViewHistory(HistoryType.FAV.name)
                                    FFFListType.HISTORY -> onViewHistory(HistoryType.HISTORY.name)
                                    FFFListType.COLLECTION -> {
                                        if (CookieUtil.isLogin) onViewFFFList(null, tool.destination.name)
                                    }
                                    else -> {
                                        if (CookieUtil.isLogin) {
                                            onViewFFFList(CookieUtil.uid, tool.destination.name)
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

private data class ProfileTool(
    val title: String,
    val icon: ImageVector,
    val destination: FFFListType,
)
