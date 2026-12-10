// 改编自 BoxProxy e44e1f8（GPL-3.0），来源见 THIRD_PARTY_PORTS.md。
package com.example.c001apk.compose.ui.component

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.scrollableArea
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

// 选区定位与用户横滑共用同一 ScrollState 互斥锁和坐标系。
internal class TabRowScroll(
    private val state: ScrollState,
    private val scope: CoroutineScope,
) {
    private var positioningJob: Job? = null
    private var destination: Int? = null
    private var settlingJob: Job? = null
    private var isPointerDown = false

    private val gestures = object : ScrollableState by state {
        // 按下时向 Foundation 报告未处于滚动，避免吞掉点击并等到超出拖动阈值再接管横滑。
        override val isScrollInProgress: Boolean
            get() = state.isScrollInProgress && !isPointerDown

        override suspend fun scroll(
            scrollPriority: MutatePriority,
            block: suspend ScrollScope.() -> Unit,
        ) {
            if (scrollPriority != MutatePriority.Default) {
                state.scroll(scrollPriority, block)
                return
            }
            // Foundation 以 Default 优先级执行惯性，按下后忽略旧抬手残留并登记当前惯性任务。
            if (isPointerDown) return
            coroutineScope {
                val currentJob = coroutineContext.job
                settlingJob = currentJob
                try {
                    state.scroll(scrollPriority, block)
                } finally {
                    if (settlingJob === currentJob) settlingJob = null
                }
            }
        }
    }

    // 保留 Foundation 的横向布局与无障碍范围，手势由外层 scrollableArea 统一接管。
    val modifier: Modifier = Modifier
        .nestedScroll(TabRowScrollBoundary)
        .pointerInput(this) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                isPointerDown = true
                try {
                    // 按下时立即停止旧惯性，不消费按下事件，也不打断选区居中动画。
                    settlingJob?.cancel()
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                    } while (event.changes.any { it.pressed })
                } finally {
                    isPointerDown = false
                }
            }
        }
        .scrollableArea(gestures, Orientation.Horizontal, overscrollEffect = null)
        .horizontalScroll(state, enabled = false, overscrollEffect = null)

    fun reveal(target: Int) {
        val isInitial = destination == null
        if (positioningJob?.isActive == true && destination == target) return
        destination = target
        positioningJob?.cancel()
        if (state.value == target) return
        positioningJob = scope.launch {
            if (isInitial) state.scrollTo(target) else state.animateScrollTo(target)
        }
    }
}

// 消费轨道边界剩余的横向滑动距离和速度，防止误触发外层页面侧滑返回。
private object TabRowScrollBoundary : NestedScrollConnection {
    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = Offset(available.x, 0f)

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        Velocity(available.x, 0f)
}

@Composable
internal fun rememberTabRowScroll(selectedIndex: Int, target: Int): TabRowScroll {
    val state = rememberScrollState()
    val scope = rememberCoroutineScope()
    val scroll = remember(state, scope) { TabRowScroll(state, scope) }
    LaunchedEffect(scroll, selectedIndex, target) { scroll.reveal(target) }
    return scroll
}
