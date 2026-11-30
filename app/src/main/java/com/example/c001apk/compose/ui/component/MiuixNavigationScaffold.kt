package com.example.c001apk.compose.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.BottomBarStyle
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.MiuixScaffold as Scaffold
import com.example.c001apk.compose.ui.component.liquid.LiquidGlassBottomBar
import com.example.c001apk.compose.ui.component.liquid.LiquidGlassBottomBarItem
import com.example.c001apk.compose.ui.component.liquid.isMiuixRuntimeShaderAvailable
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.BadgedBox
import top.yukonga.miuix.kmp.basic.FloatingNavigationBar
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarDefaults
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.FloatingToolbarDefaults
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun MiuixNavigationScaffold(
    items: List<Pair<ImageVector, String>>,
    selectedIndex: Int,
    wide: Boolean,
    unreadCount: Int,
    onSelect: (Int) -> Unit,
    showRail: Boolean = true,
    badgeIndex: Int = 2,
    content: @Composable (PaddingValues) -> Unit,
) {
    val prefs = LocalUserPreferences.current
    val bottomStyle = prefs.effectiveBottomBarStyle
    val floating = !wide && bottomStyle != BottomBarStyle.Classic
    val currentUnreadCount = rememberUpdatedState(unreadCount)
    val badge: @Composable () -> Unit = remember {
        {
            val count = currentUnreadCount.value
            if (count > 0) Badge { Text(if (count > 99) "99+" else count.toString()) }
        }
    }
    Row(Modifier.fillMaxSize()) {
        if (wide && showRail)
            MiuixNavigationRail(items, selectedIndex, unreadCount, onSelect, badgeIndex)
        Scaffold(
            modifier = Modifier.weight(1f),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            floatingBottomBar = floating,
            bottomBar = {
                if (!wide && items.isNotEmpty()) {
                    val backdrop = LocalBarBackdrop.current
                    val isLight = MiuixTheme.colorScheme.background.luminance() >= 0.5f
                    val container = if (prefs.pureBlack && !isLight) MiuixTheme.colorScheme.surface
                        else MiuixTheme.colorScheme.surfaceContainer
                    when (bottomStyle) {
                        BottomBarStyle.Classic -> NavigationBar(color = LocalBarColor.current) {
                            items.forEachIndexed { index, item ->
                                NavigationBarItem(
                                    selected = selectedIndex == index,
                                    onClick = { onSelect(index) },
                                    icon = item.first,
                                    label = item.second,
                                    badge = badge.takeIf { index == badgeIndex && unreadCount > 0 },
                                )
                            }
                        }
                        BottomBarStyle.Floating -> {
                            val spacing = FloatingNavigationBarDefaults.ItemSpacing * (items.size - 1)
                            val preferredItemWidth = FloatingNavigationBarDefaults.IconSize +
                                FloatingNavigationBarDefaults.IconPadding * 2
                            CapsuleNavigationBar(
                                preferredWidth = preferredItemWidth * items.size + spacing +
                                    FloatingNavigationBarDefaults.HorizontalPadding * 2,
                            ) { modifier, width ->
                                val itemWidth = ((width - FloatingNavigationBarDefaults.HorizontalPadding * 2 - spacing) /
                                    items.size).coerceAtLeast(0.dp)
                                FloatingNavigationBar(
                                    color = if (backdrop != null) Color.Transparent else container,
                                    modifier = modifier.then(
                                        if (backdrop != null) Modifier.barBlur(
                                            backdrop,
                                            RoundedCornerShape(FloatingToolbarDefaults.CornerRadius),
                                        ) else Modifier,
                                    ),
                                    defaultWindowInsetsPadding = false,
                                ) {
                                    items.forEachIndexed { index, item ->
                                        FloatingNavigationBarItem(
                                            selected = selectedIndex == index,
                                            onClick = { onSelect(index) },
                                            icon = item.first,
                                            label = item.second,
                                            modifier = Modifier.width(itemWidth),
                                            badge = badge.takeIf { index == badgeIndex && unreadCount > 0 },
                                        )
                                    }
                                }
                            }
                        }
                        BottomBarStyle.OS4 -> {
                            val density = LocalDensity.current
                            val descriptions = items.mapIndexed { index, (_, label) ->
                                navigationDescription(label, index, badgeIndex, unreadCount)
                            }
                            val navigationItems = remember(items, descriptions, badge) {
                                items.mapIndexed { index, (icon, label) ->
                                    GlassNavigationItem(
                                        icon = icon,
                                        label = label,
                                        contentDescription = descriptions[index],
                                        badge = badge.takeIf { index == badgeIndex },
                                    )
                                }
                            }
                            val labelSize = with(density) {
                                if (fontScale >= 1.6f) GlassNavigationBarDefaults.LargeLabelSize.toSp()
                                else GlassNavigationBarDefaults.LabelSize.toSp()
                            }
                            CapsuleNavigationBar(
                                preferredWidth = capsuleNavigationBarWidth(
                                    labels = items.map { it.second },
                                    labelStyle = MiuixTheme.textStyles.footnote2.copy(fontSize = labelSize),
                                    minItemWidth = 72.dp,
                                    itemHorizontalPadding = GlassNavigationBarDefaults.IndicatorOverhang + 8.dp,
                                    horizontalPadding = GlassNavigationBarDefaults.ContentPaddingHorizontal,
                                ),
                            ) { modifier, _ ->
                                MiuixTheme(colors = MiuixTheme.colorScheme.copy(surfaceContainer = container.copy(alpha = 1f))) {
                                    GlassNavigationBar(
                                        items = navigationItems,
                                        selectedIndex = selectedIndex,
                                        onSelect = onSelect,
                                        backdrop = backdrop?.rawBackdrop,
                                        modifier = modifier,
                                        defaultWindowInsetsPadding = false,
                                        stroke = if (backdrop != null) GlassNavigationBarDefaults.stroke() else null,
                                        shadow = if (backdrop != null) GlassShadows.Float else null,
                                    )
                                }
                            }
                        }
                        BottomBarStyle.LiquidGlass -> {
                            val density = LocalDensity.current
                            val measurer = rememberTextMeasurer()
                            val labelStyle = MiuixTheme.textStyles.main.copy(
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                textAlign = TextAlign.Center,
                            )
                            val liquidBackdrop = backdrop?.rawBackdrop?.takeIf { isMiuixRuntimeShaderAvailable() }
                            CapsuleNavigationBar(
                                preferredWidth = capsuleNavigationBarWidth(
                                    labels = items.map { it.second },
                                    labelStyle = labelStyle,
                                    minItemWidth = 76.dp,
                                    itemHorizontalPadding = 12.dp,
                                    horizontalPadding = 4.dp,
                                ),
                            ) { modifier, width ->
                                val labelWidthPx = with(density) {
                                    ((width - 8.dp) / items.size - 12.dp).roundToPx().coerceAtLeast(1)
                                }
                                val labelHeightPx = items.maxOf { item ->
                                    measurer.measure(
                                        text = item.second,
                                        style = labelStyle,
                                        constraints = Constraints(maxWidth = labelWidthPx),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    ).size.height
                                }
                                val contentHeight = with(density) {
                                    maxOf(56.dp, 28.dp + 1.dp + labelHeightPx.toDp() + 8.dp)
                                }
                                LiquidGlassBottomBar(
                                    modifier = modifier,
                                    selectedIndex = { selectedIndex },
                                    onSelected = onSelect,
                                    backdrop = liquidBackdrop,
                                    tabsCount = items.size,
                                    accentColor = MiuixTheme.colorScheme.primary,
                                    containerColor = if (liquidBackdrop != null) container.copy(alpha = 0.32f) else container,
                                    contentColor = MiuixTheme.colorScheme.onSurface,
                                    isInLightTheme = isLight,
                                    contentHeight = contentHeight,
                                ) {
                                    items.forEachIndexed { index, item ->
                                        val description = navigationDescription(item.second, index, badgeIndex, unreadCount)
                                        LiquidGlassBottomBarItem(
                                            index,
                                            Modifier.padding(horizontal = 6.dp)
                                                .semantics { contentDescription = description },
                                        ) {
                                            BadgedBox(badge = {
                                                if (index == badgeIndex && unreadCount > 0) badge()
                                            }) {
                                                Icon(
                                                    imageVector = item.first,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(28.dp),
                                                    tint = top.yukonga.miuix.kmp.theme.LocalContentColor.current,
                                                )
                                            }
                                            Text(
                                                text = item.second,
                                                style = labelStyle,
                                                color = top.yukonga.miuix.kmp.theme.LocalContentColor.current,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().consumeWindowInsets(padding)) { content(padding) }
        }
    }
}

@Composable
private fun navigationDescription(
    label: String,
    index: Int,
    badgeIndex: Int,
    unreadCount: Int,
): String =
    if (index == badgeIndex && unreadCount > 0) {
        stringResource(
            R.string.unread_description,
            label,
            if (unreadCount > 99) "99+" else unreadCount.toString(),
        )
    } else {
        label
    }

@Composable
fun MiuixNavigationRail(
    items: List<Pair<ImageVector, String>>,
    selectedIndex: Int,
    unreadCount: Int,
    onSelect: (Int) -> Unit,
    badgeIndex: Int = 2,
) {
    NavigationRail {
        items.forEachIndexed { index, item ->
            NavigationRailItem(
                selected = selectedIndex == index,
                onClick = { onSelect(index) },
                icon = item.first,
                label = item.second,
                badge = if (index == badgeIndex && unreadCount > 0) {
                    { Badge { Text(if (unreadCount > 99) "99+" else unreadCount.toString()) } }
                } else null,
            )
        }
    }
}
