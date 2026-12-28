package com.example.c001apk.compose.ui.follow

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.logic.follow.LocalFollowTarget
import com.example.c001apk.compose.logic.follow.LocalFollowTargetType
import com.example.c001apk.compose.logic.follow.LocalFollowUser
import com.example.c001apk.compose.logic.follow.RelationshipList
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.*
import com.example.c001apk.compose.ui.component.settings.PreferenceGroup
import com.example.c001apk.compose.ui.ffflist.RelationshipSearchButton
import com.example.c001apk.compose.util.makeToast
import top.yukonga.miuix.kmp.basic.*
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LocalFollowListScreen(
    onBack: () -> Unit,
    onUser: (String) -> Unit,
    onSearch: () -> Unit,
    onTarget: (LocalFollowTarget) -> Unit,
) {
    val prefs = LocalUserPreferences.current
    val model = hiltViewModel<FollowSettingsViewModel>()
    val context = LocalContext.current
    var confirmRemove by remember { mutableStateOf<(() -> Unit)?>(null) }
    val removeError = stringResource(R.string.error_local_follow)
    LaunchedEffect(model.removeError) {
        if (model.removeError) {
            context.makeToast(removeError)
            model.clearRemoveError()
        }
    }
    MiuixScaffold(
        topBar = {
            MiuixTopBar(
                title = stringResource(R.string.follow_local_title),
                navigationIcon = { BackButton(onBack) },
                actions = { RelationshipSearchButton(RelationshipList.LOCAL, onSearch) },
            )
        },
    ) { padding ->
        val listState = rememberLazyListState()
        val targetsByType = remember(prefs.localFollowTargets) { prefs.localFollowTargets.groupBy { it.type } }
        TopBarScrollEffect { listState.animateScrollToItem(0) }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp),
        ) {
            item(key = "settings", contentType = "settings") {
                PreferenceGroup(title = stringResource(R.string.follow_settings)) {
                    SwitchPreference(
                        title = stringResource(R.string.user_quiet_follow),
                        summary = stringResource(R.string.follow_quiet_add),
                        checked = prefs.quietFollow,
                        onCheckedChange = model::quiet,
                    )
                }
                Text(stringResource(R.string.follow_local_notice),
                    Modifier.padding(horizontal = 28.dp).padding(bottom = 16.dp),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                if (prefs.localFollows.isNotEmpty()) {
                    SmallTitle(stringResource(R.string.follow_local_count, prefs.localFollows.size))
                }
            }
            itemsIndexed(prefs.localFollows, key = { _, user -> user.uid }, contentType = { _, _ -> "user" }) { index, user ->
                GroupedListItem(first = index == 0, last = index == prefs.localFollows.lastIndex) {
                    LocalFollowUserRow(
                        user,
                        onUser = { onUser(user.uid) },
                        onRemove = { confirmRemove = { model.remove(user.uid) } },
                    )
                }
            }
            LocalFollowTargetType.entries.forEach { type ->
                val targets = targetsByType[type].orEmpty()
                if (targets.isNotEmpty()) {
                    item(key = type.name, contentType = "section") {
                        SmallTitle(stringResource(
                            when (type) {
                                LocalFollowTargetType.TOPIC -> R.string.follow_topics
                                LocalFollowTargetType.PRODUCT -> R.string.follow_products
                            },
                        ))
                    }
                    itemsIndexed(targets, key = { _, target -> target.key }, contentType = { _, _ -> "target" }) { index, target ->
                        GroupedListItem(first = index == 0, last = index == targets.lastIndex) {
                            LocalFollowRow(
                                title = target.title,
                                onOpen = { onTarget(target) },
                                onRemove = { confirmRemove = { model.remove(target) } },
                            )
                        }
                    }
                }
            }
            if (!prefs.hasLocalFollows) {
                item(key = "hint", contentType = "hint") {
                    PreferenceGroup {
                        BasicComponent(title = stringResource(R.string.follow_local_empty),
                            summary = stringResource(if (prefs.isLogin) R.string.follow_quiet_hint else R.string.follow_local_hint))
                    }
                }
            }
        }
    }
    confirmRemove?.let { remove ->
        MiuixAlertDialog(
            onDismissRequest = { confirmRemove = null },
            title = { Text(stringResource(R.string.follow_remove_title)) },
            text = { Text(stringResource(R.string.follow_remove_summary)) },
            confirmButton = {
                MiuixDialogButton(
                    destructive = true,
                    onClick = {
                        confirmRemove = null
                        remove()
                    },
                ) {
                    Text(stringResource(R.string.action_remove))
                }
            },
            dismissButton = { MiuixDialogButton(onClick = { confirmRemove = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
internal fun LocalFollowUserRow(user: LocalFollowUser, onUser: () -> Unit, onRemove: () -> Unit) {
    val uid = "UID ${user.uid}"
    LocalFollowRow(
        title = user.name.ifBlank { uid },
        subtitle = uid.takeIf { user.name.isNotBlank() },
        onOpen = onUser,
        onRemove = onRemove,
        startAction = {
            if (user.avatar.isBlank()) Icon(MiuixIconVectors.contactsCircle, null, Modifier.size(40.dp))
            else CoilLoader(url = user.avatar, modifier = Modifier.size(40.dp).clip(CircleShape))
        },
    )
}

@Composable
private fun LocalFollowRow(
    title: String,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    subtitle: String? = null,
    startAction: (@Composable () -> Unit)? = null,
) {
    var menu by remember { mutableStateOf(false) }
    BasicComponent(
        onClick = onOpen,
        startAction = startAction,
        endActions = {
            MiuixMoreMenu(expanded = menu, onExpandedChange = { menu = it }) {
                MiuixMenuItem(text = { Text(stringResource(R.string.follow_remove)) }, onClick = { menu = false; onRemove() })
            }
        },
    ) {
        Text(title, style = MiuixTheme.textStyles.headline2,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (subtitle != null) Text(subtitle, style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}
