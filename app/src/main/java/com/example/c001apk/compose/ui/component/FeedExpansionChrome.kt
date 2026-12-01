package com.example.c001apk.compose.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope

internal val LocalFeedExpansionChrome = staticCompositionLocalOf<FeedExpansionChrome?> { null }

internal class FeedExpansionChrome {
    private var transition by mutableStateOf<NavTransitionScope?>(null)
    private var target by mutableStateOf<NavKey?>(null)
    val bars = mutableStateListOf<FeedExpansionBar>()

    fun open(entry: NavKey) {
        target = entry
    }

    fun update(scope: NavTransitionScope, upperEntry: NavKey?) {
        transition = scope
        // 出栈后保留边界直到返回结束；其他路由接管时立即停止栏位交接。
        if (upperEntry != null && upperEntry != target ||
            upperEntry == null && !scope.isRunning && scope.relativeDepth <= 0f
        ) {
            target = null
        }
    }

    fun progress(): Float = if (target != null) transition?.relativeDepth?.coerceIn(0f, 1f) ?: 0f else 0f
}

internal class FeedExpansionBar(val layer: GraphicsLayer) {
    var coordinates: LayoutCoordinates? = null
}

internal class FeedExpansionChromeHost {
    val entries = mutableStateListOf<FeedExpansionChrome>()
    var coordinates: LayoutCoordinates? = null

    fun draw(scope: DrawScope) {
        val host = coordinates?.takeIf { it.isAttached } ?: return
        for (entry in entries) {
            val progress = entry.progress()
            if (progress <= 0f || progress >= 1f) continue
            for (bar in entry.bars) {
                val coordinates = bar.coordinates?.takeIf { it.isAttached } ?: continue
                if (host.localBoundingBoxOf(coordinates, clipBounds = true).isEmpty) continue
                val position = host.localPositionOf(coordinates, Offset.Zero)
                bar.layer.alpha = 1f - progress
                with(scope) {
                    translate(position.x, position.y) { drawLayer(bar.layer) }
                }
            }
        }
    }
}

internal fun Modifier.feedExpansionChromeHost(host: FeedExpansionChromeHost): Modifier =
    onGloballyPositioned { host.coordinates = it }.drawWithContent {
        drawContent()
        host.draw(this)
    }

@Composable
internal fun Modifier.feedExpansionBar(): Modifier {
    val chrome = LocalFeedExpansionChrome.current ?: return this
    val layer = rememberGraphicsLayer()
    val bar = remember(chrome, layer) { FeedExpansionBar(layer) }
    DisposableEffect(chrome, bar) {
        chrome.bars.add(bar)
        onDispose { chrome.bars.remove(bar) }
    }
    return onGloballyPositioned { bar.coordinates = it }.drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        val progress = chrome.progress()
        // 同一栏位每帧只画一次，转场时由宿主在卡片上方逐渐淡出，避免半透明材质叠加。
        if (progress <= 0f || progress >= 1f) {
            layer.alpha = 1f
            drawLayer(layer)
        }
    }
}
