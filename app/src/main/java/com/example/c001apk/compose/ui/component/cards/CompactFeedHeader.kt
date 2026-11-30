package com.example.c001apk.compose.ui.component.cards

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.util.DateUtils.fromToday
import com.example.c001apk.compose.util.Utils.richToString
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.ContactsCircle
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CompactFeedHeader(
    data: HomeFeedResponse.Data,
    onViewUser: (String) -> Unit,
    actions: @Composable () -> Unit,
) {
    val uid = data.uid.orEmpty()
    val username = data.username.orEmpty()
    val profileLabel = if (username.isBlank()) stringResource(R.string.user_view_profile)
        else stringResource(R.string.user_view_named_profile, username)
    val metadata = listOfNotNull(
        data.dateline?.takeIf { it > 0 }?.let { fromToday(it) },
        data.infoHtml?.richToString()?.takeIf { it.isNotBlank() },
        data.deviceTitle?.richToString()?.takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(44.dp)
                .clickable(enabled = uid.isNotBlank(), role = Role.Button) { onViewUser(uid) }
                .semantics { contentDescription = profileLabel },
            contentAlignment = Alignment.Center,
        ) {
            val avatar = Modifier.size(34.dp).clip(CircleShape)
            if (data.userAvatar.isNullOrBlank()) {
                Icon(MiuixIcons.Glass.ContactsCircle, null, avatar)
            } else {
                Box(avatar) { CoilLoader(url = data.userAvatar, modifier = Modifier.fillMaxSize()) }
            }
        }
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = username,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MiuixTheme.textStyles.headline2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (data.isStickTop == 1) {
                    Text(
                        stringResource(R.string.action_pin),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }
            }
            if (metadata.isNotEmpty()) {
                Text(
                    metadata,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        actions()
    }
}
