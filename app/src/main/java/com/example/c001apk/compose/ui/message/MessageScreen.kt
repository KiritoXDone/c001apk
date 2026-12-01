package com.example.c001apk.compose.ui.message

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.LocalBarColor
import com.example.c001apk.compose.ui.component.MiuixScaffold
import com.example.c001apk.compose.ui.component.MiuixScaffoldDefaults
import com.example.c001apk.compose.ui.component.MiuixToolbarIconButton
import com.example.c001apk.compose.ui.component.TopBarScrollEffect
import com.example.c001apk.compose.ui.component.pullToRefreshTexts
import com.example.c001apk.compose.util.decodeCookieValue
import com.example.c001apk.compose.util.makeToast
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.ContactsCircle
import top.yukonga.miuix.kmp.icon.glass.SettingsOutline
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private val PROFILE_CONTENT_MAX_WIDTH = 560.dp
private val PROFILE_WIDE_MAX_WIDTH = 920.dp
private val PROFILE_COLUMN_SPACING = 16.dp
private val PROFILE_PAGE_PADDING = 12.dp
private val PROFILE_WIDE_PADDING = 24.dp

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
    val topBarScrollBehavior = MiuixScrollBehavior()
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

    val title = stringResource(R.string.profile)
    MiuixScaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MiuixTheme.colorScheme.surface,
        contentWindowInsets = MiuixScaffoldDefaults.contentWindowInsets.exclude(WindowInsets.navigationBars),
        topBar = {
            TopAppBar(
                color = LocalBarColor.current,
                title = title,
                largeTitle = title,
                scrollBehavior = topBarScrollBehavior,
                actions = {
                    MiuixToolbarIconButton(
                        onClick = { isAccountSwitcherOpen = true },
                        modifier = Modifier.testTag("profile_header"),
                    ) {
                        Icon(
                            MiuixIcons.Glass.ContactsCircle,
                            contentDescription = stringResource(R.string.accounts_switch),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    MiuixToolbarIconButton(onClick = onSettingsClick) {
                        Icon(
                            MiuixIcons.Glass.SettingsOutline,
                            contentDescription = stringResource(R.string.settings),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                },
            )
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
                val edgePadding = if (hasColumns) PROFILE_WIDE_PADDING else PROFILE_PAGE_PADDING
                val horizontalPadding = ((maxWidth - contentWidth) / 2).coerceAtLeast(0.dp) + edgePadding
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
                    )
                }
                val tools: @Composable () -> Unit = {
                    ProfileTools(
                        onOpenHistory = { onViewHistory(it.name) },
                        onOpenAccountList = { type ->
                            if (accountId == null) onLogin()
                            else onViewFFFList(accountId, type.name)
                        },
                    )
                }
                TopBarScrollEffect { listState.animateScrollToItem(0) }
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                        .nestedScroll(topBarScrollBehavior.nestedScrollConnection)
                        .scrollEndHaptic(),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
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
                                Box(Modifier.weight(1f)) { dashboard() }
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
    availableWidth >= maxOf(840.dp, 640.dp * fontScale)
