package com.example.c001apk.compose.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.lifecycle.compose.LifecycleResumeEffect

@Composable
internal fun rememberInlineGifPlayback(): InlineGifPlayback {
    val playback = remember { InlineGifPlayback() }
    val focused = LocalWindowInfo.current.isWindowFocused
    LifecycleResumeEffect(playback, focused) {
        playback.isPageActive = focused
        onPauseOrDispose { playback.isPageActive = false }
    }
    return playback
}

// 列表预加载、页面保活和图片异步返回的顺序不固定，三个条件变化时都要同步播放状态。
internal class InlineGifPlayback {
    private var isInViewport = false
    var visibleBounds: Rect? = null
        private set
    var isPageActive = false
        set(value) {
            field = value
            update()
        }

    var onPlaybackChange: ((Boolean) -> Unit)? = null
        set(value) {
            field = value
            update()
        }

    val modifier = Modifier.onVisibilityChanged(minFractionVisible = 0f) {
        isInViewport = it
        update()
    }

    // 多图中每一格独立判断，避免同一九宫格只露出首行时其余动图仍在播放。
    val gridModifier = modifier.onGloballyPositioned { coordinates ->
        visibleBounds = coordinates.boundsInWindow().translate(-coordinates.positionInWindow())
        if (isPageActive && isInViewport) update()
    }

    private fun update() {
        onPlaybackChange?.invoke(isPageActive && isInViewport)
    }
}
