package com.example.c001apk.compose.ui.topic

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import com.example.c001apk.compose.ui.component.CategoryTabScaffold
import com.example.c001apk.compose.ui.component.LocalTabContentPadding
import com.example.c001apk.compose.ui.component.rememberCollapsingHeaderScrollConnection
import me.onebone.toolbar.CollapsingToolbarScaffold
import me.onebone.toolbar.CollapsingToolbarScaffoldState
import me.onebone.toolbar.ExperimentalToolbarApi
import me.onebone.toolbar.ScrollStrategy

@OptIn(ExperimentalToolbarApi::class)
@Composable
internal fun TopicDetailLayout(
    state: CollapsingToolbarScaffoldState,
    topBarHeightPx: Int,
    modifier: Modifier,
    topBar: @Composable () -> Unit,
    descriptionHeader: @Composable (Modifier) -> Unit,
    tabCount: Int,
    tabs: @Composable (onReselect: () -> Unit) -> Unit,
    onRefresh: () -> Unit,
    content: @Composable (PaddingValues, Modifier) -> Unit,
) {
    val headerScrollConnection = rememberCollapsingHeaderScrollConnection(state.toolbarState)
    val density = LocalDensity.current
    var tabsHeightPx by remember { mutableIntStateOf(0) }

    CollapsingToolbarScaffold(
        modifier = modifier.clipToBounds(),
        state = state,
        scrollStrategy = ScrollStrategy.ExitUntilCollapsed,
        toolbarModifier = Modifier.padding(
            top = with(density) { topBarHeightPx.toDp() },
            bottom = with(density) { tabsHeightPx.toDp() },
        ),
        toolbar = {
            // 先由外层收起简介，保留原有标题渐入和视差。
            Spacer(Modifier)
            descriptionHeader(
                Modifier.parallax(0.5f).scrollable(state.toolbarState, Orientation.Vertical),
            )
        },
    ) {
        CategoryTabScaffold(
            modifier = Modifier.align(Alignment.TopStart).fillMaxSize(),
            topBar = topBar,
            tabCount = if (tabCount > 1) tabCount else 0,
            description = state.toolbarState,
            tabs = tabs,
            onTabsHeightChanged = { tabsHeightPx = it },
            onRefresh = onRefresh,
        ) { padding ->
            CompositionLocalProvider(LocalTabContentPadding provides PaddingValues(top = padding.calculateTopPadding())) {
                content(padding, Modifier.nestedScroll(headerScrollConnection))
            }
        }
    }
}
