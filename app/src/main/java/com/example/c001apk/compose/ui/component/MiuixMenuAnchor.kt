package com.example.c001apk.compose.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.currentCompositionLocalContext
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.IconButtonDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.theme.LocalContentColor

internal class MiuixMenuAnchor(val anchor: GlassPopupAnchor) {
    var content: @Composable () -> Unit = {}
}

internal val LocalMiuixMenuAnchor = staticCompositionLocalOf<MiuixMenuAnchor?> { null }

// 触发按钮只登记原生锚点；图标到菜单的变形由 GlassTransformPopup 完成。
// 参考 BoxProxy 的 MiuixMenuBox（GPL-3.0），来源见 THIRD_PARTY_PORTS.md。
@Composable
internal fun MiuixMenuBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val anchor = rememberGlassPopupAnchor()
    val owner = remember(anchor) { MiuixMenuAnchor(anchor) }
    CompositionLocalProvider(LocalMiuixMenuAnchor provides owner) {
        Box(modifier, contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
internal fun MiuixMenuIconButton(
    onClick: () -> Unit,
    holdDownState: Boolean,
    content: @Composable () -> Unit,
) {
    val owner = LocalMiuixMenuAnchor.current?.takeIf { shouldUseGlassMenu() }
    val context = currentCompositionLocalContext
    SideEffect { owner?.content = { CompositionLocalProvider(context) { content() } } }
    IconButton(
        onClick = onClick,
        holdDownState = holdDownState,
        minHeight = 35.dp,
        minWidth = 35.dp,
        backgroundColor = Color.Transparent,
        modifier = if (owner != null) {
            Modifier.glassPopupAnchor(owner.anchor, IconButtonDefaults.CornerRadius)
        } else Modifier,
    ) {
        Box(
            modifier = if (owner != null) Modifier.glassPopupAnchorContent(owner.anchor) else Modifier,
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

@Composable
internal fun MiuixMenuTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val owner = LocalMiuixMenuAnchor.current?.takeIf { shouldUseGlassMenu() }
    val context = currentCompositionLocalContext
    val buttonContent: @Composable () -> Unit = {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
    SideEffect { owner?.content = { CompositionLocalProvider(context) { buttonContent() } } }
    Button(
        onClick = onClick,
        modifier = if (owner != null) {
            modifier.glassPopupAnchor(owner.anchor, ButtonDefaults.CornerRadius)
        } else modifier,
        minWidth = 0.dp,
        minHeight = 44.dp,
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(
            color = Color.Transparent,
            contentColor = LocalContentColor.current,
        ),
    ) {
        Box(
            modifier = if (owner != null) Modifier.glassPopupAnchorContent(owner.anchor) else Modifier,
            contentAlignment = Alignment.Center,
        ) { buttonContent() }
    }
}
