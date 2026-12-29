package com.example.c001apk.compose.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.model.TopBarStyle
import kotlinx.coroutines.flow.MutableSharedFlow
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** One backdrop per page, shared by its bars. Nested main/page backdrops are independent. */
@Composable
fun MiuixScaffold(
    modifier: Modifier = Modifier,
    topBar: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    floatingActionButton: (@Composable () -> Unit)? = null,
    snackbarHost: @Composable () -> Unit = {},
    blurBars: Boolean = LocalUserPreferences.current.blurBars,
    floatingBottomBar: Boolean = false,
    containerColor: Color = MiuixTheme.colorScheme.surface,
    topBarColor: Color = containerColor,
    contentWindowInsets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
    topBarScrollRequests: MutableSharedFlow<Unit>? = null,
    topBarBackgroundAlpha: (() -> Float)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    // WebView's hardware compositor must draw once, outside the backdrop recording pass.
    // 仅在有控件采样背景时录制正文，栏与悬浮按钮共用同一层。
    val backdrop = rememberBarBackdrop(blurBars && (topBar != null || bottomBar != null || floatingActionButton != null))
    val topBarStyle = LocalUserPreferences.current.topBarStyle
    val scrollRequests = topBarScrollRequests ?: remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
    CompositionLocalProvider(LocalTopBarScroll provides scrollRequests) {
        Scaffold(
            modifier =
                modifier
                    .windowInsetsPadding(
                        WindowInsets.displayCutout
                            .union(WindowInsets.navigationBars)
                            .only(WindowInsetsSides.Horizontal),
                    ),
            topBar = {
                if (topBar != null) {
                    Box(Modifier.topBarTap().feedExpansionBar()) {
                        val background = when {
                            topBarColor != containerColor || backdrop == null -> Modifier.background(topBarColor)
                            topBarStyle == TopBarStyle.OS4 -> Modifier.progressiveBarBlur(backdrop)
                            else -> Modifier.barBlur(backdrop)
                        }
                        // 用户页滚动时保持背景材质和绘制边界稳定，仅调整透明度。
                        Box(
                            Modifier.matchParentSize()
                                .then(
                                    if (topBarBackgroundAlpha != null) Modifier.graphicsLayer {
                                        alpha = topBarBackgroundAlpha().coerceIn(0f, 1f)
                                        clip = true
                                    } else Modifier,
                                )
                                .then(background),
                        )
                        CompositionLocalProvider(
                            LocalBarColor provides if (backdrop != null && topBarColor == containerColor) Color.Transparent else topBarColor,
                            LocalBarBackdrop provides backdrop,
                        ) {
                            CompactBar { topBar() }
                        }
                    }
                }
            },
            bottomBar = {
                if (bottomBar != null) {
                    Box(Modifier.feedExpansionBar()) {
                        val background = when {
                            floatingBottomBar -> Modifier
                            backdrop != null -> Modifier.barBlur(backdrop)
                            else -> Modifier.background(containerColor)
                        }
                        Box(Modifier.matchParentSize().then(background))
                        CompositionLocalProvider(
                            LocalBarColor provides if (backdrop != null && !floatingBottomBar)
                                Color.Transparent else containerColor,
                            LocalBarBackdrop provides backdrop,
                        ) {
                            CompactBar { bottomBar() }
                        }
                    }
                }
            },
            floatingActionButton = {
                if (floatingActionButton != null) {
                    CompositionLocalProvider(LocalBarBackdrop provides backdrop, content = floatingActionButton)
                }
            },
            snackbarHost = snackbarHost,
            containerColor = containerColor,
            contentWindowInsets = contentWindowInsets,
        ) { padding ->
            Box(
                Modifier.fillMaxSize()
                    .then(
                        backdrop?.recordModifier() ?: Modifier,
                    ),
            ) {
                content(padding)
            }
        }
    }
}
