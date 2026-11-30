package com.example.c001apk.compose.ui.topic

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.example.c001apk.compose.ui.component.CompactBar
import com.example.c001apk.compose.ui.component.TopBarScrollEffect
import com.example.c001apk.compose.ui.component.rememberCollapsingHeaderScrollConnection
import me.onebone.toolbar.CollapsingToolbarScaffold
import me.onebone.toolbar.ExperimentalToolbarApi
import me.onebone.toolbar.ScrollStrategy
import me.onebone.toolbar.rememberCollapsingToolbarScaffoldState

@OptIn(ExperimentalToolbarApi::class)
@Composable
internal fun TopicDetailLayout(
    modifier: Modifier,
    descriptionHeader: @Composable (Modifier) -> Unit,
    tabs: @Composable () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val state = rememberCollapsingToolbarScaffoldState()
    val headerScrollConnection = rememberCollapsingHeaderScrollConnection(state.toolbarState)
    TopBarScrollEffect { state.toolbarState.expand() }

    CollapsingToolbarScaffold(
        modifier = modifier.clipToBounds(),
        state = state,
        scrollStrategy = ScrollStrategy.ExitUntilCollapsed,
        toolbar = {
            // 标题栏由外层 Scaffold 管理，简介区可收起至零高度。
            Spacer(Modifier)
            descriptionHeader(
                Modifier.parallax(0.5f).scrollable(state.toolbarState, Orientation.Vertical),
            )
        },
    ) {
        Column {
            CompactBar(tabs)
            Box(Modifier.weight(1f)) {
                content(Modifier.nestedScroll(headerScrollConnection))
            }
        }
    }
}
