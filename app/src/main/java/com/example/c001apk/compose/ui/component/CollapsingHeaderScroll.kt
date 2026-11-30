package com.example.c001apk.compose.ui.component

import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import me.onebone.toolbar.CollapsingToolbarState

// 放在下拉刷新内部，先展开头部，再用剩余的滚动距离触发刷新。
@Composable
internal fun rememberCollapsingHeaderScrollConnection(
    toolbarState: CollapsingToolbarState,
): NestedScrollConnection {
    val flingBehavior = ScrollableDefaults.flingBehavior()
    return remember(toolbarState, flingBehavior) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset =
                if (available.y > 0f) {
                    Offset(0f, toolbarState.dispatchRawDelta(available.y))
                } else {
                    Offset.Zero
                }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                if (available.y > 0f) {
                    val remaining = toolbarState.fling(flingBehavior, available.y)
                    Velocity(0f, available.y - remaining)
                } else {
                    Velocity.Zero
                }
        }
    }
}
