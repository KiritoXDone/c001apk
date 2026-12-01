package com.example.c001apk.compose.ui.main

import android.os.Build
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.NavTransitions

internal val LocalBottomSearchProgress = staticCompositionLocalOf<() -> Float> { { 0f } }

@Stable
internal class AppNavTransition(entries: List<AppNavEntry>) : NavTransition {
    private var bottomSearchParentId by mutableStateOf<String?>(null)

    init {
        updateBackStack(entries)
    }

    fun updateBackStack(entries: List<AppNavEntry>) {
        val main = entries.firstOrNull()?.takeIf { it.destination == AppDestination.Main }
        val upper = entries.getOrNull(1)
        // 原生注册按 AppNavEntry 类型共享；搜索出栈后仍保留这条视觉边界，直到其他路由接管。
        bottomSearchParentId = when {
            main == null -> null
            upper != null -> main.id.takeIf { upper.isBottomSearch() }
            main.id == bottomSearchParentId -> main.id
            else -> null
        }
    }

    fun mainSearchProgress(scope: NavTransitionScope): Float =
        if (isSearchParent(scope)) scope.relativeDepth.coerceIn(0f, 1f) else 0f

    override fun Modifier.transformEntry(scope: NavTransitionScope): Modifier {
        val entry = scope.entryKey as? AppNavEntry
        if (entry == null || (entry.destination != AppDestination.Main && !entry.isBottomSearch())) {
            return with(NavTransitions.MiuixDefault) { this@transformEntry.transformEntry(scope) }
        }
        val defaultScope = object : NavTransitionScope by scope {
            override val relativeDepth: Float
                get() = if (isSearchParent(scope) || isSearchTop(scope)) 0f else scope.relativeDepth
        }
        val defaultModifier = with(NavTransitions.MiuixDefault) { this@transformEntry.transformEntry(defaultScope) }
        return if (entry.isBottomSearch()) {
            defaultModifier.graphicsLayer {
                alpha = if (scope.relativeDepth <= 0f) 1f + scope.relativeDepth.coerceIn(-1f, 0f) else 1f
            }
        } else defaultModifier
    }

    override fun Modifier.transformContent(scope: NavTransitionScope): Modifier =
        if ((scope.entryKey as? AppNavEntry)?.isBottomSearch() == true) {
            graphicsLayer {
                translationY = with(scope.density) { 106.dp.toPx() } *
                    (-scope.relativeDepth).coerceIn(0f, 1f)
            }
        } else this

    override fun handlesCornerClip(scope: NavTransitionScope): Boolean =
        (scope.entryKey as? AppNavEntry)?.isBottomSearch() == true

    override fun scrimFraction(scope: NavTransitionScope): Float =
        if (isSearchParent(scope)) 0f else NavTransitions.MiuixDefault.scrimFraction(scope)

    private fun isSearchParent(scope: NavTransitionScope): Boolean =
        bottomSearchParentId != null && (scope.entryKey as? AppNavEntry)?.id == bottomSearchParentId

    private fun isSearchTop(scope: NavTransitionScope): Boolean =
        (scope.entryKey as? AppNavEntry)?.isBottomSearch() == true && scope.relativeDepth <= 0f
}

private fun AppNavEntry.isBottomSearch(): Boolean =
    (destination as? AppDestination.Search)?.isFromBottomBar == true

internal fun Modifier.bottomSearchContent(progress: () -> Float): Modifier = graphicsLayer {
    val fraction = progress()
    translationY = -106.dp.toPx() * fraction
    alpha = 1f - fraction
    renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && fraction > 0f && fraction < 1f) {
        val radiusPx = 16.dp.toPx() * fraction
        BlurEffect(radiusPx, radiusPx, TileMode.Clamp)
    } else null
}

internal fun Modifier.bottomSearchBar(progress: () -> Float): Modifier = graphicsLayer {
    val fraction = progress()
    // 胶囊外层包含真实高度和底部安全区，字体放大或横屏时仍能完全退到屏幕外。
    translationY = size.height * fraction
    scaleX = 1f - 0.15f * fraction
    scaleY = scaleX
    alpha = 1f - fraction
    transformOrigin = TransformOrigin(0.5f, 1f)
}
