package com.example.c001apk.compose.ui.feed.reply

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.model.RecentAtUser
import com.example.c001apk.compose.logic.providable.userDisplayName
import com.example.c001apk.compose.logic.state.FooterState
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.MiuixActionButton
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.cards.AppCard
import com.example.c001apk.compose.ui.component.cards.AppCardType
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.ui.ffflist.FFFContentViewModel
import com.example.c001apk.compose.ui.theme.cardBg
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal data class AtUser(val username: String, val avatar: String)

internal fun HomeFeedResponse.Data.asAtUser(): AtUser? {
    val contacts = entityType == "contacts"
    val name = if (contacts) {
        userInfo?.username ?: fUserInfo?.username ?: username
    } else {
        username ?: userInfo?.username ?: fUserInfo?.username
    }
    if (name.isNullOrBlank()) return null
    val avatar = if (contacts) {
        userInfo?.userAvatar ?: fUserInfo?.userAvatar ?: userAvatar
    } else {
        userAvatar ?: userInfo?.userAvatar ?: fUserInfo?.userAvatar
    }
    return AtUser(name, avatar.orEmpty())
}

@Composable
internal fun FollowUserList(
    uid: String?,
    recentUsers: List<RecentAtUser>,
    contentPadding: PaddingValues = PaddingValues(),
    listModifier: Modifier = Modifier,
    onSelectUser: (AtUser) -> Unit,
) {
    val viewModel =
        hiltViewModel<FFFContentViewModel, FFFContentViewModel.ViewModelFactory>(
            key = "at_follow_user_$uid",
        ) { factory ->
            factory.create(
                url = "/v6/user/followList",
                uid = uid,
                id = null,
                showDefault = null,
            )
        }
    AtUserSuggestions(
        recentUsers = recentUsers,
        state = viewModel.loadingState,
        footerState = viewModel.footerState,
        stopAutomaticLoading = viewModel.stopAutomaticLoading,
        onLoadMore = viewModel::loadMore,
        onSelectUser = onSelectUser,
        contentPadding = contentPadding,
        listModifier = listModifier,
    )
}

@Composable
internal fun AtUserSuggestions(
    recentUsers: List<RecentAtUser>,
    state: LoadingState<List<HomeFeedResponse.Data>>,
    footerState: FooterState,
    stopAutomaticLoading: Boolean,
    onLoadMore: () -> Unit,
    onSelectUser: (AtUser) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    listModifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    val visibleRecentUsers = recentUsers.take(5)
    // 最近提及只保存公开昵称。名单去重时复用关注关系的 UID，不把备注写进历史。
    val recentUids = visibleRecentUsers.associateTo(mutableMapOf<String, String?>()) { it.username to null }
    val followedUsers = buildList {
        for (item in (state as? LoadingState.Success)?.response.orEmpty()) {
            if (item.entityType != "user" && item.entityType != "contacts") continue
            val name = item.asAtUser()?.username ?: continue
            if (name in recentUids) {
                recentUids[name] = if (item.entityType == "contacts") item.userInfo?.uid ?: item.fUserInfo?.uid else item.uid
            } else add(item)
        }
    }
    val showFollowSection = visibleRecentUsers.isEmpty() || state !is LoadingState.Success ||
        followedUsers.isNotEmpty() || !stopAutomaticLoading || footerState is FooterState.Error

    LazyColumn(
        modifier = Modifier.fillMaxSize().then(listModifier),
        contentPadding = PaddingValues(
            start = contentPadding.calculateLeftPadding(layoutDirection),
            end = contentPadding.calculateRightPadding(layoutDirection),
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 12.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (visibleRecentUsers.isNotEmpty()) {
            item(key = "recent_title") {
                UserSectionTitle(
                    title = stringResource(R.string.mention_recent),
                    icon = MiuixIconVectors.recent,
                )
            }
            items(visibleRecentUsers, key = { "recent_user:${it.username}" }) { user ->
                RecentAtUserRow(user, recentUids[user.username]) {
                    onSelectUser(AtUser(user.username, user.avatar))
                }
            }
        }
        if (showFollowSection) {
            item(key = "follow_title") {
                UserSectionTitle(
                    title = stringResource(R.string.mention_following),
                    icon = MiuixIconVectors.contactsCircle,
                )
            }
            when (state) {
                is LoadingState.Success -> {
                    itemsIndexed(followedUsers) { index, item ->
                        val user = item.asAtUser()
                        val cardType = if (item.entityType == "contacts") AppCardType.CONTACTS else AppCardType.USER
                        AppCard(
                            data = item,
                            onOpenLink = { _, _ -> user?.let(onSelectUser) },
                            appCardType = cardType,
                            onViewUser = { user?.let(onSelectUser) },
                            onFollowUser = null,
                        )
                        if (index == followedUsers.lastIndex && !stopAutomaticLoading) {
                            LaunchedEffect(state.response.size) { onLoadMore() }
                        }
                    }
                    if (followedUsers.isEmpty() && stopAutomaticLoading && footerState !is FooterState.Error) {
                        item(key = "follow_empty") { LoadingCard(state = LoadingState.Empty) }
                    }
                    if (followedUsers.isEmpty() && !stopAutomaticLoading && footerState == FooterState.Success) {
                        item(key = "follow_more") {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                MiuixActionButton(onClick = onLoadMore) { Text(stringResource(R.string.action_load_more)) }
                            }
                        }
                    }
                    item(key = "follow_footer") {
                        LoadingCard(
                            state = footerState,
                            onClick = if (footerState is FooterState.Error) onLoadMore else null,
                        )
                    }
                }
                else -> item(key = "follow_state") {
                    LoadingCard(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        state = state,
                        onClick = if (state is LoadingState.Loading) null else onLoadMore,
                    )
                }
            }
        }
    }
}

@Composable
private fun UserSectionTitle(title: String, @Suppress("UNUSED_PARAMETER") icon: ImageVector) {
    Text(
        text = title,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
        style = MiuixTheme.textStyles.title4.copy(fontWeight = FontWeight.SemiBold),
        color = MiuixTheme.colorScheme.onSurface,
    )
}

@Composable
private fun RecentAtUserRow(user: RecentAtUser, uid: String?, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .squircleClip(16.dp)
            .background(cardBg())
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val avatarModifier = Modifier.size(42.dp).squircleClip(12.dp)
        if (user.avatar.isBlank()) {
            Box(
                modifier = avatarModifier.background(colors.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MiuixIconVectors.contactsCircle,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = colors.onSurfaceVariantSummary,
                )
            }
        } else {
            CoilLoader(modifier = avatarModifier, url = user.avatar)
        }
        Text(
            text = userDisplayName(uid, user.username),
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.body1.copy(fontWeight = FontWeight.Medium),
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = MiuixIconVectors.chevronForward,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = colors.onSurfaceVariantSummary,
        )
    }
}
