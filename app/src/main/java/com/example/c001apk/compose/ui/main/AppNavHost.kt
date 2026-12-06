package com.example.c001apk.compose.ui.main

import android.os.Build
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.constrainWidth
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.FeedExpansionChrome
import com.example.c001apk.compose.ui.component.FeedExpansionChromeHost
import com.example.c001apk.compose.ui.component.FeedPreview
import com.example.c001apk.compose.ui.component.LocalFeedExpansionChrome
import com.example.c001apk.compose.ui.component.LocalFeedExpansionNavigation
import com.example.c001apk.compose.ui.component.LocalFeedPreview
import com.example.c001apk.compose.ui.component.feedExpansionChromeHost
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun AppNavHost(
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
    pane: Boolean = false,
    transparentRoot: Boolean = false,
    active: Boolean = true,
    gesturesEnabled: Boolean = true,
    feedExpansionEnabled: Boolean = true,
    onBack: () -> Unit = { navigator.popBackStack() },
    content: @Composable (AppNavEntry) -> Unit,
) {
    val predictiveBack = LocalUserPreferences.current.predictiveBack
    val childGestures = remember(navigator) { NavigationGestureGate() }
    val entries = navigator.controller.backStack.map { it as AppNavEntry }
    val navigationTransition = remember(navigator) { AppNavTransition(entries) }
    val feedChromeHost = remember(navigator) { FeedExpansionChromeHost() }
    // Android 13 以前，展开的路径裁剪可能残留在 Compose 已录制的图层中。
    val canExpandFeedCards = feedExpansionEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val feedTransition = if (canExpandFeedCards) {
        val feedSurface = MiuixTheme.colorScheme.surface
        remember(feedSurface) { NavTransitions.expansion(containerColor = feedSurface) }
    } else NavTransitions.MiuixDefault
    SideEffect {
        navigationTransition.updateBackStack(entries)
        navigator.retainFeedPreviews(entries.mapTo(mutableSetOf()) { it.id })
    }
    val activeEntryBackScopes = remember(navigator) { mutableStateMapOf<String, Boolean>() }
    val currentOnBack by rememberUpdatedState(onBack)
    // WebView owns its internal history; its BackHandler still receives system back first.
    val swipeDismiss = if (
        active && gesturesEnabled && predictiveBack && !WindowInsets.isImeVisible &&
        !childGestures.isBlocked(navigator.currentEntry.id) &&
        navigator.currentDestination !is AppDestination.WebView
    ) NavSwipeDirection.LeftToRight else NavSwipeDirection.None
    val screenCornerRadius = rememberNavSystemCornerRadius()
    val windowWidth = LocalWindowInfo.current.containerSize.width.coerceAtLeast(1)
    val hiddenPane = if (active) Modifier else Modifier
        .clearAndSetSemantics {}
        .layout { measurable, constraints ->
            // A zero-width retained feed can overflow its height while measuring padded content.
            val measureConstraints = if (constraints.maxWidth == 0) {
                constraints.copy(maxWidth = windowWidth)
            } else constraints
            val placeable = measurable.measure(measureConstraints)
            // Measuring retains the native host; not placing it removes even expanded touch bounds.
            layout(constraints.constrainWidth(placeable.width), placeable.height) {}
        }
    val focusManager = LocalFocusManager.current
    val navigationFocus = remember(navigator, focusManager) {
        object : FocusManager by focusManager {
            private var previousEntryId = navigator.currentEntry.id

            override fun clearFocus(force: Boolean) {
                // 原生导航比较整个路由；同次访问的搜索参数变更仍属于当前编辑器。
                val currentEntryId = navigator.currentEntry.id
                if (previousEntryId != currentEntryId) {
                    previousEntryId = currentEntryId
                    focusManager.clearFocus(force)
                }
            }
        }
    }
    NavigationPaneScope(active = active) {
        CompositionLocalProvider(LocalFocusManager provides navigationFocus) {
            NavDisplay(
                navController = navigator.controller,
                modifier = modifier.clipToBounds().then(hiddenPane).feedExpansionChromeHost(feedChromeHost),
                onBack = onBack,
                transition = navigationTransition,
                effects = NavDisplayEffects(
                    cornerClipRadius = if (pane) 0.dp else screenCornerRadius,
                    backdropColor = if (transparentRoot) Color.Unspecified else MiuixTheme.colorScheme.background,
                ),
            ) {
                val renderEntry: @Composable (AppNavEntry) -> Unit = { entry ->
                    val transition = LocalNavTransitionScope.current
                    val accountRevision = LocalUserPreferences.current.accountRevision
                    val feedChrome = remember(entry.id, canExpandFeedCards) {
                        if (canExpandFeedCards) FeedExpansionChrome() else null
                    }
                    SideEffect {
                        val entryIndex = entries.indexOfFirst { it.id == entry.id }
                        feedChrome?.update(transition, if (entryIndex >= 0) entries.getOrNull(entryIndex + 1) else null)
                    }
                    DisposableEffect(feedChromeHost, feedChrome) {
                        if (feedChrome != null) feedChromeHost.entries.add(feedChrome)
                        onDispose {
                            if (feedChrome != null) feedChromeHost.entries.remove(feedChrome)
                        }
                    }
                    val feedNavigation = remember(navigator, entry.id, accountRevision, feedExpansionEnabled) {
                        if (feedExpansionEnabled) {
                            AppFeedExpansionNavigation(navigator, entry.id, accountRevision)
                        } else null
                    }
                    val feedPreview = remember(navigator, entry.id, accountRevision) {
                        navigator.feedPreview(entry.id, accountRevision)?.let { data ->
                            FeedPreview(data) { navigator.releaseFeedPreview(entry.id) }
                        }
                    }
                    val isEntryBackActive by remember(entry.id, transition) {
                        derivedStateOf {
                            entry.id == navigator.currentEntry.id && transition.relativeDepth <= 0f
                        }
                    }
                    SideEffect {
                        activeEntryBackScopes[entry.id] = isEntryBackActive
                    }
                    DisposableEffect(entry.id) {
                        onDispose { activeEntryBackScopes.remove(entry.id) }
                    }
                    // Register once, before the page's own handlers. The native entry dispatcher gates
                    // covered/removing entries; inner WebView/dialog handlers retain higher priority.
                    // Completion-only handling leaves the page still until a system gesture commits.
                    NavigationBackHandler(
                        state = rememberNavigationEventState(NavigationEventInfo.None),
                        isBackEnabled = !LocalUserPreferences.current.predictiveBack && navigator.canGoBack,
                        onBackCompleted = { currentOnBack() },
                    )
                    CompositionLocalProvider(
                        LocalFocusManager provides focusManager,
                        LocalFeedExpansionNavigation provides feedNavigation,
                        LocalFeedExpansionChrome provides feedChrome,
                        LocalFeedPreview provides feedPreview,
                        LocalBottomSearchProgress provides remember(transition, navigationTransition) {
                            { navigationTransition.mainSearchProgress(transition) }
                        },
                        LocalParentNavigationGesture provides remember(childGestures, entry.id) {
                            ParentNavigationGesture(childGestures, entry.id)
                        },
                    ) {
                        content(entry)
                    }
                }
                entry<DefaultAppNavEntry>(contentKey = { it.id }, swipeDismiss = swipeDismiss) {
                    renderEntry(it)
                }
                entry<ExpandedFeedNavEntry>(
                    contentKey = { it.id },
                    transition = feedTransition,
                    swipeDismiss = swipeDismiss,
                ) {
                    renderEntry(it)
                }
            }
            // 退场动画期间所有条目分发器会暂时停用，兜底拦截连续返回，避免回落到原生预测返回。
            val hasActiveEntryBack = activeEntryBackScopes[navigator.currentEntry.id] == true
            NavigationBackHandler(
                state = rememberNavigationEventState(NavigationEventInfo.None),
                isBackEnabled = !predictiveBack && navigator.canGoBack && !hasActiveEntryBack,
                onBackCompleted = { currentOnBack() },
            )
        }
    }
}
