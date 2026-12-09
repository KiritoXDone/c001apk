package com.example.c001apk.compose.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.c001apk.compose.logic.model.TopBarStyle
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import top.yukonga.miuix.kmp.basic.ListPopupDefaults
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.glass.GlassPopup
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.WindowNavigationEventScope

internal val LocalGlassMenuExpanded = staticCompositionLocalOf<Boolean?> { null }

@Composable
internal fun shouldUseGlassMenu(): Boolean =
    !LocalToolbarMenu.current || LocalUserPreferences.current.topBarStyle == TopBarStyle.OS4

@Composable
internal fun MiuixGlassMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onDismissFinished: (() -> Unit)?,
    modifier: Modifier,
    alignment: PopupPositionProvider.Align,
    enableWindowDim: Boolean,
    content: @Composable () -> Unit,
) {
    val horizontalAlignment = when (alignment) {
        PopupPositionProvider.Align.Start,
        PopupPositionProvider.Align.TopStart,
        PopupPositionProvider.Align.BottomStart -> Alignment.Start
        PopupPositionProvider.Align.End,
        PopupPositionProvider.Align.TopEnd,
        PopupPositionProvider.Align.BottomEnd -> Alignment.End
    }
    // 独立 Dialog 的菜单沿用窗口宿主，避免被父窗口盖住。
    if (LocalPopupRootView.current != LocalView.current.rootView) {
        MiuixWindowGlassMenu(
            expanded, onDismissRequest, onDismissFinished, modifier, horizontalAlignment, enableWindowDim, content,
        )
        return
    }
    val anchorHolder = remember { AnchorCoordinatesHolder() }
    var retainedAnchorBounds by remember { mutableStateOf(Rect.Zero) }
    val currentExpanded by rememberUpdatedState(expanded)
    Spacer(
        Modifier.onGloballyPositioned { coordinates ->
            val anchor = coordinates.parentLayoutCoordinates ?: coordinates
            anchorHolder.coordinates = anchor
            // 仅在菜单已展开时实时跟踪锚点位移，收起态在滚动期零计算、零状态写入。
            if (currentExpanded && anchor.isAttached) {
                retainedAnchorBounds = anchor.boundsInWindow()
            }
        },
    )
    var retainedContent by remember { mutableStateOf(content) }
    SideEffect {
        if (expanded) {
            retainedContent = content
            anchorHolder.coordinates
                ?.takeIf { it.isAttached }
                ?.let { retainedAnchorBounds = it.boundsInWindow() }
        }
    }
    val displayedContent = if (expanded) content else retainedContent
    // 必须在根页面作用域内读取 backdrop，PopupLayout 插槽内部读不到 LocalPopupBackdrop。
    val backdrop = LocalPopupBackdrop.current?.rawBackdrop
    val anchor = LocalMiuixMenuAnchor.current
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    MiuixPopupOverlay(expanded, onDismissFinished) { visible, reportContent ->
        val visuals = GlassPopupDefaults.visuals(
            material = if (backdrop != null) GlassPopupDefaults.material() else null,
        )
        val menuContent: @Composable () -> Unit = {
            reportContent()
            CompositionLocalProvider(LocalGlassMenuExpanded provides currentExpanded) { displayedContent() }
        }
        if (anchor != null) {
            GlassTransformPopup(
                show = visible,
                onDismissRequest = { if (currentExpanded) currentOnDismiss() },
                anchor = anchor.anchor,
                anchorContent = { anchor.content() },
                backdrop = backdrop,
                modifier = modifier,
                visuals = visuals,
                horizontalAlignment = horizontalAlignment,
            ) { menuContent() }
        } else {
            GlassPopup(
                show = visible,
                onDismissRequest = { if (currentExpanded) currentOnDismiss() },
                anchorBounds = retainedAnchorBounds,
                backdrop = backdrop,
                modifier = modifier,
                visuals = visuals,
                horizontalAlignment = horizontalAlignment,
            ) { menuContent() }
        }
    }
}

private class AnchorCoordinatesHolder {
    var coordinates: LayoutCoordinates? = null
}

@Composable
private fun MiuixWindowGlassMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onDismissFinished: (() -> Unit)?,
    modifier: Modifier,
    horizontalAlignment: Alignment.Horizontal,
    enableWindowDim: Boolean,
    content: @Composable () -> Unit,
) {
    val anchorHolder = remember { AnchorCoordinatesHolder() }
    var anchorBoundsOnScreen by remember { mutableStateOf<Rect?>(null) }
    val currentExpanded by rememberUpdatedState(expanded)
    Spacer(
        Modifier.onGloballyPositioned { coordinates ->
            val anchor = coordinates.parentLayoutCoordinates ?: coordinates
            anchorHolder.coordinates = anchor
            if (currentExpanded && anchor.isAttached) {
                val windowOrigin = anchor.windowOriginOnScreen()
                if (windowOrigin.isSpecified) {
                    anchorBoundsOnScreen = anchor.boundsInWindow().translate(windowOrigin)
                }
            }
        },
    )
    SideEffect {
        if (expanded) {
            anchorHolder.coordinates?.takeIf { it.isAttached }?.let { anchor ->
                val windowOrigin = anchor.windowOriginOnScreen()
                if (windowOrigin.isSpecified) {
                    anchorBoundsOnScreen = anchor.boundsInWindow().translate(windowOrigin)
                }
            }
        }
    }

    var isWindowMounted by remember { mutableStateOf(false) }
    var isPanelMounted by remember { mutableStateOf(false) }
    val dimProgress = animateFloatAsState(
        targetValue = if (expanded && enableWindowDim) 1f else 0f,
        animationSpec = if (expanded) ListPopupDefaults.DimEnterAnimationSpec else ListPopupDefaults.DimExitAnimationSpec,
        label = "glassMenuDim",
    )
    val isDimGone by remember { derivedStateOf { dimProgress.value == 0f } }
    LaunchedEffect(expanded, isPanelMounted, isDimGone) {
        if (expanded) {
            isWindowMounted = true
        } else if (isWindowMounted && !isPanelMounted && isDimGone) {
            isWindowMounted = false
            onDismissFinished?.invoke()
        }
    }
    if (!isWindowMounted) return

    val dismiss = { if (expanded) onDismissRequest() }
    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val window = (LocalView.current.parent as DialogWindowProvider).window
        SideEffect {
            window.setDimAmount(0f)
            window.setWindowAnimations(0)
        }
        WindowNavigationEventScope {
            // 触发控件和菜单可能分属不同窗口，先通过屏幕坐标对齐。
            var windowOrigin by remember { mutableStateOf(Offset.Unspecified) }
            Box(
                Modifier.fillMaxSize().onGloballyPositioned { windowOrigin = it.windowOriginOnScreen() },
            ) {
                if (enableWindowDim) {
                    Box(
                        Modifier.matchParentSize()
                            .graphicsLayer { alpha = dimProgress.value }
                            .background(MiuixTheme.colorScheme.windowDimming),
                    )
                }
                val anchorBounds = anchorBoundsOnScreen
                GlassPopup(
                    show = expanded && windowOrigin.isSpecified && anchorBounds != null,
                    onDismissRequest = dismiss,
                    anchorBounds = if (windowOrigin.isSpecified && anchorBounds != null) {
                        anchorBounds.translate(-windowOrigin)
                    } else {
                        Rect.Zero
                    },
                    backdrop = null,
                    modifier = modifier,
                    visuals = GlassPopupDefaults.visuals(material = null),
                    horizontalAlignment = horizontalAlignment,
                ) {
                    // GlassPopup 在原生退出动画结束后卸载内容。
                    DisposableEffect(Unit) {
                        isPanelMounted = true
                        onDispose { isPanelMounted = false }
                    }
                    CompositionLocalProvider(LocalGlassMenuExpanded provides expanded, content = content)
                }
            }
        }
    }
}

private fun LayoutCoordinates.windowOriginOnScreen(): Offset =
    localToScreen(Offset.Zero) - positionInWindow()
