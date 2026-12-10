package com.example.c001apk.compose.ui.component

import android.view.View
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.main.BlockParentNavigationGestures
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.PopupLayout

internal val LocalPopupBackdrop = staticCompositionLocalOf<BarBackdrop?> { null }
internal val LocalPopupRootView = staticCompositionLocalOf<View?> { null }
internal val LocalToolbarMenu = staticCompositionLocalOf { false }
private val LocalPopupBackdropExclusions = staticCompositionLocalOf<MutableIntState?> { null }

// 根弹层位于页面采样层之外，避免 Glass 菜单采样自身。
@Composable
fun MiuixRootPopupHost(content: @Composable () -> Unit) {
    val backdropExclusions = remember { mutableIntStateOf(0) }
    val backdrop = rememberBarBackdrop(
        LocalUserPreferences.current.blurBars && backdropExclusions.intValue == 0,
    )
    val rootView = LocalView.current.rootView
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
    ) {
        CompositionLocalProvider(
            LocalPopupBackdrop provides backdrop,
            LocalPopupRootView provides rootView,
            LocalPopupBackdropExclusions provides backdropExclusions,
        ) {
            Box(Modifier.fillMaxSize().then(backdrop?.recordModifier() ?: Modifier)) {
                content()
            }
        }
    }
}

// 网页在退出转场和分栏中仍可能可见，直到实际移出组合后才恢复根背景录制。
@Composable
internal fun SuspendPopupBackdropRecording() {
    val exclusions = LocalPopupBackdropExclusions.current
    DisposableEffect(exclusions) {
        exclusions?.let { it.intValue++ }
        onDispose { exclusions?.let { it.intValue-- } }
    }
}

// 仅管理原生弹层的挂载与退出完成回调，转场和返回交给 Glass 组件。
// 参考 BoxProxy 的 MiuixPopupHost（GPL-3.0），来源见 THIRD_PARTY_PORTS.md。
@Composable
internal fun MiuixPopupOverlay(
    show: Boolean,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable BoxScope.(Boolean, @Composable () -> Unit) -> Unit,
) {
    val mounted = remember { mutableStateOf(false) }
    val currentShow by rememberUpdatedState(show)
    val currentOnDismissFinished by rememberUpdatedState(onDismissFinished)
    // 仅在真正展开时挂载弹层，避免列表中未打开菜单为空转 LaunchedEffect 创建协程。
    if (show && !mounted.value) {
        LaunchedEffect(Unit) { mounted.value = true }
    }
    if (!mounted.value) return
    BlockParentNavigationGestures()
    PopupLayout(
        visible = mounted,
        enableWindowDim = false,
        enableBackHandler = false,
        enterTransition = EnterTransition.None,
        exitTransition = ExitTransition.None,
        renderInRootScaffold = true,
    ) {
        var visible by remember { mutableStateOf(false) }
        var contentCount by remember { mutableIntStateOf(0) }
        LaunchedEffect(currentShow) { visible = currentShow }
        LaunchedEffect(visible, contentCount) {
            if (!currentShow && !visible && contentCount == 0 && mounted.value) {
                mounted.value = false
                currentOnDismissFinished?.invoke()
            }
        }
        Box(Modifier.fillMaxSize().miuixOverlayInteraction(currentShow)) {
            content(visible) {
                DisposableEffect(Unit) {
                    contentCount++
                    onDispose { contentCount-- }
                }
            }
        }
    }
}

// 弹层退出动画期间保留绘制，但屏蔽触摸和无障碍焦点，避免误触发旧目标操作。
internal fun Modifier.miuixOverlayInteraction(isInteractive: Boolean): Modifier =
    if (isInteractive) {
        this
    } else {
        clearAndSetSemantics {}.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            }
        }
    }
