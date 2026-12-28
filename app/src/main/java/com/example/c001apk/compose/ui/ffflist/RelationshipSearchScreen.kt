package com.example.c001apk.compose.ui.ffflist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.follow.RelationshipList
import com.example.c001apk.compose.logic.follow.RelationshipResults
import com.example.c001apk.compose.logic.follow.RelationshipUser
import com.example.c001apk.compose.logic.follow.relationshipQuery
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.providable.LocalUserRemarks
import com.example.c001apk.compose.logic.providable.userDisplayName
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.MiuixActionButton
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.MiuixScaffold
import com.example.c001apk.compose.ui.component.MiuixSearchCircleButton
import com.example.c001apk.compose.ui.component.MiuixSearchField
import com.example.c001apk.compose.ui.component.MiuixSearchTopBar
import com.example.c001apk.compose.ui.component.MiuixToolbarIconButton
import com.example.c001apk.compose.ui.contentfilter.FilteredContentNotice
import com.example.c001apk.compose.ui.contentfilter.rememberContentFilter
import com.example.c001apk.compose.ui.user.EditUserRemarkDialog
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val RelationshipList.title: Int
    get() = when (this) {
        RelationshipList.FOLLOWING -> R.string.search_following
        RelationshipList.FOLLOWERS -> R.string.search_followers
        RelationshipList.LOCAL -> R.string.search_local_follows
    }

@Composable
internal fun RelationshipSearchButton(list: RelationshipList, onClick: () -> Unit) {
    MiuixToolbarIconButton(onClick = onClick, modifier = Modifier.testTag("relationship_search")) {
        Icon(MiuixIconVectors.search, stringResource(list.title), Modifier.size(24.dp))
    }
}

@Composable
internal fun RelationshipSearchScreen(
    list: RelationshipList,
    ownerUid: String?,
    onBack: () -> Unit,
    onViewUser: (String) -> Unit,
) {
    val prefs = LocalUserPreferences.current
    val model = hiltViewModel<RelationshipSearchViewModel>(key = "${prefs.accountRevision}:$list:$ownerUid")
    val blocked by model.blockedUsers.collectAsStateWithLifecycle(initialValue = null)
    var query by rememberSaveable(prefs.accountRevision) { mutableStateOf("") }
    var editUid by rememberSaveable(prefs.accountRevision) { mutableStateOf<String?>(null) }
    if (list != RelationshipList.LOCAL && query.relationshipQuery().isNotBlank()) {
        LifecycleResumeEffect(model) {
            model.start(list, ownerUid)
            onPauseOrDispose { model.stop() }
        }
    }
    val results = if (list == RelationshipList.LOCAL) {
        remember(prefs.localFollows) {
            RelationshipResults(
                users = prefs.localFollows.distinctBy { it.uid }.map { RelationshipUser(it.uid, it.name, it.avatar) },
                complete = true,
            )
        }
    } else model.results
    val canEdit = prefs.isLogin && list == RelationshipList.FOLLOWING && prefs.uid == ownerUid
    RelationshipSearchContent(
        list = list,
        query = query,
        onQueryChange = { query = it },
        results = results,
        blocked = blocked,
        isLoading = model.isLoading,
        onLoadMore = model::loadMore,
        onBack = onBack,
        onViewUser = onViewUser,
        onEdit = if (canEdit) ({ editUid = it }) else null,
    )
    if (canEdit && editUid != null) {
        results.users.firstOrNull { it.uid == editUid }?.let { user ->
            EditUserRemarkDialog(user.uid, user.name) { editUid = null }
        }
    }
}

@Composable
internal fun RelationshipSearchContent(
    list: RelationshipList,
    query: String,
    onQueryChange: (String) -> Unit,
    results: RelationshipResults,
    blocked: Set<String>?,
    isLoading: Boolean,
    onLoadMore: () -> Unit,
    onBack: () -> Unit,
    onViewUser: (String) -> Unit,
    onEdit: ((String) -> Unit)?,
) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun dismissInput() {
        focus.clearFocus()
        keyboard?.hide()
    }
    var expanded by remember { mutableStateOf(false) }
    val remarks = LocalUserRemarks.current
    val filter = rememberContentFilter()
    val keyword = query.relationshipQuery()
    val matches = remember(keyword, results.users, remarks, blocked, filter) {
        if (keyword.isBlank() || blocked == null) emptyList()
        else results.users.filter { user ->
            user.uid !in blocked && user.matches(keyword, remarks) && !filter.shouldHide(user.filterInput())
        }
    }
    val hint = stringResource(
        if (LocalUserPreferences.current.isLogin) R.string.search_relationship_hint else R.string.search_relationship_guest_hint,
    )
    MiuixScaffold(
        topBar = {
            MiuixSearchTopBar(
                title = stringResource(list.title),
                trailingAction = {
                    MiuixSearchCircleButton(onClick = { dismissInput(); onBack() }) {
                        Icon(MiuixIconVectors.close1, stringResource(R.string.action_close), Modifier.size(20.dp))
                    }
                },
            ) {
                MiuixSearchField(
                    query = query,
                    onQueryChange = onQueryChange,
                    onSearch = { dismissInput() },
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                    shouldAutoFocus = true,
                    label = hint,
                    modifier = Modifier.fillMaxWidth().testTag("relationship_query")
                        .semantics { contentDescription = hint },
                )
            }
        },
    ) { padding ->
        key(keyword) {
            LazyColumn(modifier = Modifier.fillMaxSize().imePadding(), contentPadding = padding) {
                items(matches, key = { it.uid }) { user ->
                    if (!FilteredContentNotice(user.filterInput(), filter = filter)) {
                        RelationshipResultRow(
                            user = user,
                            onView = { dismissInput(); onViewUser(user.uid) },
                            onEdit = onEdit?.let { edit -> { dismissInput(); edit(user.uid) } },
                        )
                    }
                }
                if (keyword.isNotBlank()) item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        when {
                            isLoading || blocked == null -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                InfiniteProgressIndicator(modifier = Modifier.size(18.dp))
                                Text(stringResource(R.string.search_relationship_loading))
                            }
                            results.error != null -> {
                                Text(results.error, color = MiuixTheme.colorScheme.error)
                                MiuixActionButton(onClick = onLoadMore) { Text(stringResource(R.string.action_retry)) }
                            }
                            !results.complete -> MiuixActionButton(onClick = onLoadMore) {
                                Text(stringResource(R.string.search_relationship_more, results.users.size))
                            }
                            matches.isEmpty() -> Text(
                                stringResource(R.string.search_relationship_empty),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RelationshipResultRow(user: RelationshipUser, onView: () -> Unit, onEdit: (() -> Unit)?) {
    BasicComponent(
        onClick = onView,
        modifier = Modifier.testTag("relationship_user_${user.uid}"),
        startAction = {
            if (user.avatar.isBlank()) Icon(MiuixIconVectors.contactsCircle, null, Modifier.size(40.dp))
            else CoilLoader(url = user.avatar, modifier = Modifier.size(40.dp).clip(CircleShape))
        },
        endActions = {
            if (onEdit != null) {
                MiuixToolbarIconButton(onClick = onEdit, modifier = Modifier.testTag("edit_remark_${user.uid}")) {
                    Icon(MiuixIconVectors.edit, stringResource(R.string.user_remark_edit), Modifier.size(22.dp))
                }
            }
        },
    ) {
        val name = userDisplayName(user.uid, user.name.ifBlank { user.displayName })
        Text(
            text = name.ifBlank { "UID ${user.uid}" },
            style = MiuixTheme.textStyles.headline2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (name.isNotBlank()) Text(
            text = "UID ${user.uid}",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}
