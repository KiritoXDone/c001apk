package com.example.c001apk.compose.ui.message

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.MiuixScaffold
import com.example.c001apk.compose.ui.component.MiuixScaffoldDefaults
import com.example.c001apk.compose.ui.component.MiuixToolbarIconButton
import com.example.c001apk.compose.ui.component.TopBarScrollEffect
import com.example.c001apk.compose.ui.component.pullToRefreshTexts
import com.example.c001apk.compose.ui.ffflist.FFFListType
import com.example.c001apk.compose.util.decodeCookieValue
import com.example.c001apk.compose.util.makeToast
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.SettingsOutline
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val PROFILE_CONTENT_MAX_WIDTH = 560.dp
private val PROFILE_WIDE_MAX_WIDTH = 920.dp
private val PROFILE_COLUMN_SPACING = 16.dp
private val PROFILE_PAGE_PADDING = 14.dp

@Composable
internal fun MessageScreen(
    bottomPadding: Dp,
    onLogin: () -> Unit,
    onSettingsClick: () -> Unit,
    onAccountsClick: () -> Unit,
    onBadgeChanged: (Int) -> Unit,
    onViewUser: (String) -> Unit,
    onViewFFFList: (String?, String) -> Unit,
    onViewNotice: (String) -> Unit,
    onViewHistory: (String) -> Unit,
) {
    val context = LocalContext.current
    val prefs = LocalUserPreferences.current
    val accountId = prefs.uid.takeIf { prefs.isLogin }
    val account = accountId?.let {
        ProfileAccount(
            name = decodeCookieValue(prefs.username),
            avatar = prefs.userAvatar,
            level = prefs.level,
            experience = prefs.experience,
            nextLevelExperience = prefs.nextLevelExperience,
        )
    }
    var isAccountSwitcherOpen by rememberSaveable(prefs.accountRevision) { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val navigationInset = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
    val viewModel =
        hiltViewModel<MessageViewModel, MessageViewModel.ViewModelFactory> { factory ->
            factory.create(url = "/v6/notification/list")
        }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (prefs.isLogin) viewModel.refreshSilently()
    }
    LaunchedEffect(viewModel.badgeCounts, viewModel.unreadCount) {
        viewModel.unreadCount?.let(onBadgeChanged)
    }

    MiuixScaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MiuixTheme.colorScheme.surface,
        contentWindowInsets = MiuixScaffoldDefaults.contentWindowInsets.exclude(WindowInsets.navigationBars),
        topBar = {
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val contentWidth = if (canShowProfileColumns(maxWidth, LocalDensity.current.fontScale)) {
                    PROFILE_WIDE_MAX_WIDTH
                } else PROFILE_CONTENT_MAX_WIDTH
                Row(
                    modifier = Modifier.widthIn(max = contentWidth).fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                        .heightIn(min = 52.dp)
                        .padding(start = PROFILE_PAGE_PADDING, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) {
                        ProfileAccountPill(account) { isAccountSwitcherOpen = true }
                    }
                    MiuixToolbarIconButton(onClick = onSettingsClick) {
                        Icon(
                            MiuixIcons.Glass.SettingsOutline,
                            contentDescription = stringResource(R.string.settings),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        },
    ) { padding ->
        val topPadding = padding.calculateTopPadding() + 8.dp
        PullToRefresh(
            modifier = Modifier.fillMaxSize(),
            isRefreshing = viewModel.isRefreshing,
            onRefresh = viewModel::refresh,
            contentPadding = PaddingValues(top = topPadding),
            refreshTexts = pullToRefreshTexts(),
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val hasColumns = canShowProfileColumns(maxWidth, LocalDensity.current.fontScale)
                val contentWidth = if (hasColumns) PROFILE_WIDE_MAX_WIDTH else PROFILE_CONTENT_MAX_WIDTH
                val horizontalPadding = ((maxWidth - contentWidth) / 2).coerceAtLeast(0.dp) + PROFILE_PAGE_PADDING
                val dashboard: @Composable () -> Unit = {
                    ProfileDashboard(
                        account = account,
                        statistics = viewModel.fffList,
                        counts = if (accountId == null) emptyMap() else viewModel.badgeCounts,
                        onOpenAccount = { if (accountId == null) onLogin() else onViewUser(accountId) },
                        onOpenStatistic = { type -> onViewFFFList(accountId, type.name) },
                        onViewNotice = { type ->
                            if (accountId == null) {
                                onLogin()
                            } else {
                                onBadgeChanged(viewModel.clearBadge(type))
                                onViewNotice(type.name)
                            }
                        },
                        onOpenRecent = {
                            if (accountId == null) onLogin() else onViewFFFList(accountId, FFFListType.RECENT.name)
                        },
                    )
                }
                val tools: @Composable () -> Unit = {
                    ProfileTools(
                        useCompactRows = hasColumns,
                        onOpenHistory = { onViewHistory(it.name) },
                        onOpenAccountList = { type ->
                            if (accountId == null) onLogin()
                            else onViewFFFList(accountId.takeUnless { type == FFFListType.COLLECTION }, type.name)
                        },
                    )
                }
                TopBarScrollEffect { listState.animateScrollToItem(0) }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(
                        start = horizontalPadding,
                        top = topPadding,
                        end = horizontalPadding,
                        bottom = maxOf(bottomPadding, padding.calculateBottomPadding(), navigationInset) + 16.dp,
                    ),
                ) {
                    if (hasColumns) {
                        item(key = "dashboard") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(PROFILE_COLUMN_SPACING),
                            ) {
                                Box(Modifier.weight(1.2f)) { dashboard() }
                                Box(Modifier.weight(1f)) { tools() }
                            }
                        }
                    } else {
                        item(key = "dashboard") { dashboard() }
                        item(key = "tools") { tools() }
                    }
                }
            }
        }
    }

    if (isAccountSwitcherOpen) {
        ProfileAccountSwitcher(
            accounts = prefs.savedAccounts,
            accountId = accountId,
            onDismiss = { isAccountSwitcherOpen = false },
            onLogin = onLogin,
            onManageAccounts = onAccountsClick,
        )
    }

    viewModel.toastText?.let {
        context.makeToast(it)
        viewModel.resetToastText()
    }
}

private fun canShowProfileColumns(availableWidth: Dp, fontScale: Float): Boolean =
    minOf(availableWidth, PROFILE_WIDE_MAX_WIDTH) >= maxOf(640.dp, 620.dp * fontScale)
