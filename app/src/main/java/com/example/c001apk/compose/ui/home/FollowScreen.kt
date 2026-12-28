package com.example.c001apk.compose.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.FollowType
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.follow.RelationshipList
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.component.CommonScreen
import com.example.c001apk.compose.ui.component.MiuixTopBar
import com.example.c001apk.compose.ui.component.MiuixMenu
import com.example.c001apk.compose.ui.component.MiuixMenuBox
import com.example.c001apk.compose.ui.component.MiuixMenuItem
import com.example.c001apk.compose.ui.component.MiuixScaffold
import com.example.c001apk.compose.ui.component.MiuixToolbarIconButton
import com.example.c001apk.compose.ui.component.rememberTopBarScrollState
import com.example.c001apk.compose.ui.ffflist.RelationshipSearchButton
import com.example.c001apk.compose.ui.follow.FollowSettingsViewModel
import com.example.c001apk.compose.ui.follow.LocalFollowSourceFilter
import com.example.c001apk.compose.ui.follow.LocalFollowSourceTabs
import com.example.c001apk.compose.ui.follow.LocalFollowViewModel
import com.example.c001apk.compose.ui.follow.LocalFollowWarning
import com.example.c001apk.compose.ui.home.feed.HomeFeedScreen
import com.example.c001apk.compose.util.ReportType
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun FollowScreen(
    bottomPadding: Dp,
    refreshState: Boolean,
    resetRefreshState: () -> Unit,
    onLogin: () -> Unit,
    onSearchUsers: (String?, RelationshipList) -> Unit,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onReport: (String, ReportType) -> Unit,
) {
    val prefs = LocalUserPreferences.current
    val settings = hiltViewModel<FollowSettingsViewModel>()
    val localModel = if (!prefs.isLogin || prefs.followSelection == 5) hiltViewModel<LocalFollowViewModel>() else null
    MiuixScaffold(
        topBar = {
            Column {
                FollowTopBar(
                    isLoggedIn = prefs.isLogin,
                    selectedCategory = prefs.followSelection,
                    onSelectCategory = settings::select,
                    onSearch = { list ->
                        onSearchUsers(prefs.uid.takeIf { list == RelationshipList.FOLLOWING }, list)
                    },
                )
                if (localModel != null) {
                    LocalFollowSourceTabs(localModel.sourceFilter, localModel::selectSourceFilter)
                }
            }
        },
    ) { padding ->
        if (localModel != null) {
            if (!localModel.hasSelectedSubscriptions && localModel.loadingState == LoadingState.Empty) {
                LaunchedEffect(refreshState) {
                    if (refreshState) resetRefreshState()
                }
                val hint = when (localModel.sourceFilter) {
                    LocalFollowSourceFilter.ALL -> if (prefs.isLogin) R.string.follow_quiet_hint else R.string.follow_local_hint
                    LocalFollowSourceFilter.USER -> R.string.follow_local_users_empty
                    LocalFollowSourceFilter.TOPIC -> R.string.follow_local_topics_empty
                    LocalFollowSourceFilter.DEVICE -> R.string.follow_local_devices_empty
                }
                Column(
                    Modifier.fillMaxSize()
                        .verticalScroll(rememberTopBarScrollState())
                        .padding(
                            top = padding.calculateTopPadding(),
                            bottom = bottomPadding + padding.calculateBottomPadding(),
                        ),
                ) {
                    Text(
                        stringResource(hint),
                        Modifier.padding(horizontal = 28.dp, vertical = 12.dp),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            } else {
                key(localModel.sourceFilter) {
                    val warning = localModel.warning
                    CommonScreen(
                        viewModel = localModel,
                        refreshState = refreshState,
                        resetRefreshState = resetRefreshState,
                        paddingValues = PaddingValues(
                            top = padding.calculateTopPadding(),
                            bottom = bottomPadding + padding.calculateBottomPadding(),
                        ),
                        needTopPadding = true,
                        listHeader = if (warning != null) {
                            { LocalFollowWarning(warning, localModel::loadMore) }
                        } else null,
                        onViewUser = onViewUser,
                        onViewFeed = onViewFeed,
                        onOpenLink = onOpenLink,
                        onCopyText = onCopyText,
                        onReport = onReport,
                    )
                }
            }
        } else
            key(prefs.followSelection) {
                HomeFeedScreen(
                    paddingValues =
                        PaddingValues(
                            top = padding.calculateTopPadding(),
                            bottom = bottomPadding + padding.calculateBottomPadding(),
                        ),
                    type = TabType.FOLLOW,
                    followType = FollowType.forNumber(prefs.followSelection) ?: FollowType.ALL,
                    refreshState = refreshState,
                    resetRefreshState = resetRefreshState,
                    onViewUser = onViewUser,
                    onViewFeed = onViewFeed,
                    onOpenLink = onOpenLink,
                    onCopyText = onCopyText,
                    onReport = onReport,
                )
            }
    }
}

@Composable
internal fun FollowTopBar(
    isLoggedIn: Boolean,
    selectedCategory: Int,
    onSelectCategory: (Int) -> Unit,
    onSearch: (RelationshipList) -> Unit,
) {
    MiuixTopBar(
        title = stringResource(R.string.follow),
        actions = {
            val list = if (isLoggedIn && selectedCategory != 5) RelationshipList.FOLLOWING else RelationshipList.LOCAL
            RelationshipSearchButton(list) { onSearch(list) }
            if (isLoggedIn) FollowCategoryMenu(selectedCategory, onSelectCategory)
        },
    )
}

private val followCategories = listOf(
    0 to R.string.follow_all,
    1 to R.string.follow_users,
    2 to R.string.follow_topics,
    3 to R.string.follow_products,
    4 to R.string.follow_apps,
    5 to R.string.user_quiet_follow,
)

@Composable
private fun FollowCategoryMenu(selectedCategory: Int, onSelectCategory: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var isMenuHeldDown by remember { mutableStateOf(false) }
    var pendingCategory by remember { mutableStateOf<Int?>(null) }
    MiuixMenuBox {
        MiuixToolbarIconButton(
            onClick = {
                isMenuHeldDown = true
                expanded = true
            },
            holdDownState = isMenuHeldDown,
            modifier = Modifier.testTag("follow_category_selector"),
        ) {
            Icon(MiuixIconVectors.more, stringResource(R.string.follow_categories), Modifier.size(24.dp))
        }
        MiuixMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            onDismissFinished = {
                isMenuHeldDown = false
                pendingCategory?.let(onSelectCategory)
                pendingCategory = null
            },
            enableWindowDim = false,
        ) {
            followCategories.forEach { (value, label) ->
                MiuixMenuItem(
                    isSelected = selectedCategory == value,
                    text = { Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        pendingCategory = value
                        expanded = false
                    },
                )
            }
        }
    }
}
