package com.example.c001apk.compose.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.currentCompositionLocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.logic.model.TopBarStyle
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.IconButtonDefaults
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.glassShadow
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.theme.MiuixTheme

private object ToolbarButtonDefaults {
    val HorizontalSpacing = 4.dp
    val Shadow = GlassShadows.Float.copy(color = Color.Black.copy(alpha = 0.025f), offsetY = 1f)
}

@Composable
fun MiuixToolbarIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    holdDownState: Boolean = false,
    backgroundColor: Color = Color.Unspecified,
    cornerRadius: Dp = IconButtonDefaults.CornerRadius,
    minHeight: Dp = IconButtonDefaults.MinHeight,
    minWidth: Dp = IconButtonDefaults.MinWidth,
    content: @Composable () -> Unit,
) {
    val spacedModifier = modifier.padding(horizontal = ToolbarButtonDefaults.HorizontalSpacing)
    if (LocalUserPreferences.current.topBarStyle != TopBarStyle.OS4) {
        IconButton(
            onClick = onClick,
            modifier = spacedModifier,
            enabled = enabled,
            holdDownState = holdDownState,
            backgroundColor = backgroundColor,
            cornerRadius = cornerRadius,
            minHeight = minHeight,
            minWidth = minWidth,
            content = content,
        )
        return
    }
    val backdrop = LocalBarBackdrop.current?.rawBackdrop
    val size = maxOf(minHeight, minWidth)
    val buttonCornerRadius = cornerRadius.coerceAtMost(size / 2)
    val shape = GlassShape(buttonCornerRadius)
    val menuAnchor = LocalMiuixMenuAnchor.current
    val compositionContext = currentCompositionLocalContext
    SideEffect {
        menuAnchor?.content = { CompositionLocalProvider(compositionContext) { content() } }
    }
    // 沿用 Miuix example 的原生按钮锚点，外侧间距不计入按钮边界。
    val anchoredModifier = if (menuAnchor != null) {
        spacedModifier.glassPopupAnchor(menuAnchor.anchor, buttonCornerRadius, floating = true)
    } else spacedModifier
    val buttonContent: @Composable () -> Unit = {
        if (menuAnchor == null) content()
        else Box(
            modifier = Modifier.glassPopupAnchorContent(menuAnchor.anchor),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
    val fill = if (backgroundColor.isSpecified && backgroundColor != Color.Transparent) backgroundColor
        else MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 1f)
    // 菜单展开期间保留玻璃按钮，避免原生锚点表面随节点替换而丢失。
    if (!enabled || (holdDownState && menuAnchor == null)) {
        IconButton(
            onClick = onClick,
            modifier = anchoredModifier.glassShadow(shape, ToolbarButtonDefaults.Shadow, if (enabled) 1f else 0.38f),
            enabled = enabled,
            holdDownState = holdDownState,
            backgroundColor = fill,
            cornerRadius = cornerRadius,
            minHeight = minHeight,
            minWidth = minWidth,
            content = buttonContent,
        )
        return
    }
    GlassIconButton(
        onClick = onClick,
        modifier = anchoredModifier.glassShadow(shape, ToolbarButtonDefaults.Shadow, if (enabled) 1f else 0.38f),
        inheritTopBarMaterial = false,
        backdrop = backdrop,
        size = size,
        shape = shape,
        fill = fill,
        stroke = if (backdrop != null) GlassTopAppBarDefaults.buttonStroke() else null,
        shadow = null,
        content = buttonContent,
    )
}
