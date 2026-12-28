package com.example.c001apk.compose.ui.home.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.providable.userDisplayName
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.MiuixBottomSheet
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.currentWindowSize
import com.example.c001apk.compose.ui.theme.cardBg
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun RecentFollowUpdatesRow(card: HomeFeedResponse.Data, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            .squircleSurface(cardBg(), 16.dp)
            .testTag("follow_recent_updates")
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.follow_recent_updates),
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.body2,
        )
        Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
            card.entities.orEmpty().take(3).forEach { UpdateAvatar(it, 26.dp) }
        }
        Spacer(Modifier.width(8.dp))
        ForwardChevron()
    }
}

@Composable
internal fun RecentFollowUpdatesSheet(
    card: HomeFeedResponse.Data,
    onDismiss: () -> Unit,
    onOpenLink: (String, String?) -> Unit,
) {
    val title = stringResource(R.string.follow_recent_updates)
    var selection by remember { mutableStateOf<Pair<String, String>?>(null) }
    MiuixBottomSheet(onDismissRequest = {
        onDismiss()
        selection?.let { (url, name) -> onOpenLink(url, name) }
    }) { dismiss ->
        Column(
            Modifier.fillMaxWidth()
                .heightIn(max = currentWindowSize().height * 0.45f)
                .testTag("follow_recent_updates_sheet"),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, modifier = Modifier.weight(1f), style = MiuixTheme.textStyles.title3)
                IconButton(onClick = dismiss) {
                    Icon(MiuixIconVectors.close1, stringResource(R.string.action_close), Modifier.size(20.dp))
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false).testTag("follow_recent_updates_list"),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                items(card.entities.orEmpty()) { entity ->
                    val isUser = entity.entityType == "user"
                    val name = if (isUser) {
                        entity.displayUsername ?: entity.username ?: entity.userInfo?.displayUsername
                            ?: entity.userInfo?.username ?: entity.title
                    } else entity.title
                    val url = entity.url?.takeIf(String::isNotBlank)
                        ?: entity.uid?.takeIf { isUser && it.isNotBlank() }?.let { "/u/$it" }
                    Row(
                        Modifier.fillMaxWidth().clickable(enabled = url != null, role = Role.Button) {
                            if (url != null) {
                                selection = url to name.orEmpty()
                                dismiss()
                            }
                        }.heightIn(min = 52.dp).padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        UpdateAvatar(entity, 36.dp)
                        Row(
                            Modifier.weight(1f).padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (isUser) userDisplayName(entity.uid ?: entity.userInfo?.uid, name) else name.orEmpty(),
                                modifier = Modifier.weight(1f, fill = false),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isUser && entity.isSpecialFollow) {
                                Icon(
                                    MiuixIconVectors.favoritesFill,
                                    stringResource(R.string.follow_special),
                                    Modifier.padding(start = 4.dp).size(14.dp),
                                    tint = Color(0xFFFFB300),
                                )
                            }
                        }
                        if (url != null) ForwardChevron()
                    }
                }
                if (!card.url.isNullOrBlank() && card.entities.orEmpty().size >= 6) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().clickable(role = Role.Button) {
                                selection = card.url to title
                                dismiss()
                            }.heightIn(min = 48.dp).padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.follow_updates_view_all), modifier = Modifier.weight(1f))
                            ForwardChevron()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateAvatar(entity: HomeFeedResponse.Entities, size: Dp) {
    val isUser = entity.entityType == "user"
    val image = if (isUser) entity.userAvatar ?: entity.userInfo?.userAvatar else entity.pic ?: entity.logo
    val shape = if (isUser) CircleShape else RoundedCornerShape(6.dp)
    Box(
        Modifier.size(size).clip(shape).background(MiuixTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (image.isNullOrBlank()) {
            Icon(
                if (isUser) MiuixIconVectors.contactsCircle else MiuixIconVectors.image,
                contentDescription = null,
                modifier = Modifier.size(size * 0.7f),
            )
        } else {
            CoilLoader(
                url = image,
                modifier = Modifier.fillMaxSize(),
                contentScale = if (isUser) ContentScale.Crop else ContentScale.Fit,
            )
        }
    }
}

@Composable
private fun ForwardChevron() {
    Icon(
        MiuixIconVectors.chevronForward,
        contentDescription = null,
        modifier = Modifier.size(14.dp),
        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
}
