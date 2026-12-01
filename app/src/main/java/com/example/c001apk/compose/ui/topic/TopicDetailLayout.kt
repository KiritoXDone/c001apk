package com.example.c001apk.compose.ui.topic

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.constrainHeight
import com.example.c001apk.compose.ui.component.LocalCollapsingTabs
import com.example.c001apk.compose.ui.component.LocalTabContentPadding
import com.example.c001apk.compose.ui.component.MiuixScaffold
import com.example.c001apk.compose.ui.component.TopBarScrollEffect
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
    tabs: @Composable () -> Unit,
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
            // 只让简介参与原生折叠，标题和标签占用的高度始终保留。
            Spacer(Modifier)
            descriptionHeader(
                Modifier.parallax(0.5f).scrollable(state.toolbarState, Orientation.Vertical),
            )
        },
    ) {
        MiuixScaffold(
            modifier = Modifier.align(Alignment.TopStart).fillMaxSize(),
            topBar = {
                Column {
                    topBar()
                    // 为原生简介保留实时高度，标签随顶栏上移，共用整块顶栏材质。
                    Layout(content = {}) { _, constraints ->
                        layout(constraints.maxWidth, constraints.constrainHeight(state.toolbarState.height)) {}
                    }
                    Box(Modifier.onSizeChanged { tabsHeightPx = it.height }) {
                        CompositionLocalProvider(LocalCollapsingTabs provides null) {
                            tabs()
                        }
                    }
                }
            },
        ) { padding ->
            TopBarScrollEffect { state.toolbarState.expand() }
            val fixedTopPadding = with(density) { (topBarHeightPx + tabsHeightPx).toDp() }
            val contentPadding = PaddingValues(
                top = fixedTopPadding,
                bottom = padding.calculateBottomPadding(),
            )
            Box(
                Modifier.offset { IntOffset(0, state.toolbarState.height + state.offsetY) }.fillMaxSize(),
            ) {
                CompositionLocalProvider(LocalTabContentPadding provides PaddingValues(top = fixedTopPadding)) {
                    content(contentPadding, Modifier.nestedScroll(headerScrollConnection))
                }
            }
        }
    }
}
