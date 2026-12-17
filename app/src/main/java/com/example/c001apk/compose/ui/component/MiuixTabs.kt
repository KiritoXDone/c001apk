package com.example.c001apk.compose.ui.component

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.TopBarStyle
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.BadgeDefaults
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRowDefaults
import top.yukonga.miuix.kmp.glass.glassShadow
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import kotlin.math.roundToInt

/** Inset the list's initial content, allowing scrolled items to pass beneath the tab bar. */
internal val LocalTabContentPadding = staticCompositionLocalOf { PaddingValues() }

@Composable
internal fun MiuixPagerTabRow(
    tabs: List<String>,
    pagerState: PagerState,
    modifier: Modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
    withContour: Boolean = false,
    unreadCounts: List<Int> = emptyList(),
    onReselect: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val tabAnnouncer = rememberPagerTabAnnouncerState(pagerState, tabs)
    MiuixTabRow(
        tabs = tabs,
        selectedTabIndex = pagerState.targetPage,
        onTabSelected = { index ->
            if (!pagerState.isScrollInProgress && index == pagerState.currentPage) {
                onReselect()
            } else {
                tabAnnouncer.markTabTap(index)
                scope.launch { pagerState.springAnimateToPage(index) }
            }
        },
        modifier = modifier,
        withContour = withContour,
        unreadCounts = unreadCounts,
    )
}

internal class PagerTabAnnouncerState {
    internal var suppressedTapTarget by mutableStateOf<Int?>(null)

    fun markTabTap(index: Int) {
        suppressedTapTarget = index
    }
}

// 仅在页面活跃、开启读屏且非直接点击标签切页（包括手势滑动和读屏翻页操作）时播报目标标签。
@Composable
internal fun rememberPagerTabAnnouncerState(
    pagerState: PagerState,
    tabs: List<String>,
): PagerTabAnnouncerState {
    val state = remember(pagerState) { PagerTabAnnouncerState() }
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentResources by rememberUpdatedState(resources)
    val currentTabs by rememberUpdatedState(tabs)
    val currentLifecycleOwner by rememberUpdatedState(lifecycleOwner)
    var lastSettledPage by remember(pagerState, tabs.size) {
        mutableIntStateOf(pagerState.settledPage)
    }
    LaunchedEffect(pagerState) {
        pagerState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                state.suppressedTapTarget = null
            }
        }
    }
    LaunchedEffect(pagerState, tabs.size) {
        snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }
            .collect { (page, scrolling) ->
                if (page != lastSettledPage) {
                    lastSettledPage = page
                    val suppressed = state.suppressedTapTarget == page
                    if (!scrolling) state.suppressedTapTarget = null
                    if (suppressed) return@collect
                    val labels = currentTabs
                    if (page !in labels.indices) return@collect
                    if (!currentLifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        return@collect
                    }
                    if (!view.isAttachedToWindow || !view.isShown) return@collect
                    val manager =
                        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
                    if (manager?.isEnabled != true || !manager.isTouchExplorationEnabled) return@collect
                    val announcement = currentResources.getString(
                        R.string.accessibility_tab_selected,
                        labels[page],
                        page + 1,
                        labels.size,
                    )
                    // API 36 起弃用但仍保持事件派发，避免插入伪语义节点干扰读屏焦点的正常遍历。
                    @Suppress("DEPRECATION")
                    view.announceForAccessibility(announcement)
                } else if (!scrolling) {
                    state.suppressedTapTarget = null
                }
            }
    }
    return state
}

/** Shared collapse behavior for native tab styles hosted in the page header. */
@Composable
fun MiuixTabRow(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
    withContour: Boolean = false,
    unreadCounts: List<Int> = emptyList(),
) {
    if (tabs.isEmpty()) return
    val selected = selectedTabIndex.coerceIn(tabs.indices)
    val topBarStyle = LocalUserPreferences.current.topBarStyle
    AnimatedVisibility(
        visible = LocalCollapsingTabs.current?.visible ?: true,
        enter = expandVertically(expandFrom = Alignment.Top),
        exit = shrinkVertically(shrinkTowards = Alignment.Top),
    ) {
        when (topBarStyle) {
            TopBarStyle.Classic, TopBarStyle.ClassicContour ->
                ClassicTabRow(
                    tabs, selected, onTabSelected, modifier,
                    withContour = topBarStyle == TopBarStyle.ClassicContour,
                    unreadCounts = unreadCounts,
                )
            TopBarStyle.OS4 -> Os4TabRow(tabs, selected, onTabSelected, modifier, withContour, unreadCounts)
        }
    }
}

@Composable
private fun ClassicTabRow(
    tabs: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
    withContour: Boolean,
    unreadCounts: List<Int>,
) {
    val colors = TabRowDefaults.tabRowColors(
        backgroundColor = if (LocalBarBackdrop.current != null) Color.Transparent
            else MiuixTheme.colorScheme.surface,
    )
    val listState = rememberLazyListState()
    Box(modifier) {
        if (withContour) {
            TabRowWithContour(
                tabs, selected, onSelect,
                colors = colors,
                listState = listState,
                indication = LocalIndication.current,
            )
        } else {
            TabRow(
                tabs, selected, onSelect,
                colors = colors,
                listState = listState,
                indication = LocalIndication.current,
            )
        }
        TabUnreadBadges(tabs, unreadCounts, inset = if (withContour) 5.dp else 0.dp) { index ->
            listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.let { it.offset + it.size }
        }
    }
}

// Miuix 标签只接收纯文本，角标跟随原生滚动布局，不参与点击和宽度计算。
@Composable
private fun BoxScope.TabUnreadBadges(
    tabs: List<String>,
    counts: List<Int>,
    inset: Dp,
    tabEnd: (Int) -> Int?,
) {
    if (counts.none { it > 0 }) return
    Box(Modifier.matchParentSize().padding(inset).clipToBounds()) {
        counts.forEachIndexed { index, count ->
            if (count > 0) {
                val description = stringResource(R.string.unread_description, tabs[index], count.toString())
                Badge(
                    Modifier.offset {
                        val end = tabEnd(index) ?: 0
                        IntOffset(end - (BadgeDefaults.Size + 7.dp).roundToPx(), 3.dp.roundToPx())
                    }.semantics { contentDescription = description },
                )
            }
        }
    }
}

@Composable
private fun Os4TabRow(
    tabs: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
    withContour: Boolean,
    unreadCounts: List<Int>,
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val measurer = rememberTextMeasurer()
    val selectedStyle = MiuixTheme.textStyles.subtitle
    val normalStyle = MiuixTheme.textStyles.body2
    val labelSize = remember(tabs, measurer, selectedStyle, normalStyle) {
        tabs.flatMap { label ->
            listOf(
                measurer.measure(AnnotatedString(label), selectedStyle, maxLines = 1, softWrap = false).size,
                measurer.measure(AnnotatedString(label), normalStyle, maxLines = 1, softWrap = false).size,
            )
        }.let { sizes -> sizes.maxOf { it.width } to sizes.maxOf { it.height } }
    }
    // 轨道尺寸、居中与滚动交接改编自 BoxProxy bf0b1d5、e44e1f8（GPL-3.0），来源见 THIRD_PARTY_PORTS.md。
    // 与原生 padding 和间距逐项取整一致，避免非整数密度下标签少分配像素。
    val trackInset = with(density) { GlassSegmentedTabRowDefaults.TrackPadding.roundToPx() }
    val gap = with(density) { GlassSegmentedTabRowDefaults.TabGap.roundToPx() }
    val labelPadding = with(density) { GlassSegmentedTabRowDefaults.TabPaddingHorizontal.roundToPx() }
    val naturalWidth = (labelSize.first + labelPadding * 2) * tabs.size + gap * (tabs.size - 1) + trackInset * 2
    val height = with(density) {
        maxOf(GlassSegmentedTabRowDefaults.Height.roundToPx(), labelSize.second + trackInset * 2).toDp()
    }
    val shape = GlassSegmentedTabRowDefaults.shape(height)
    val trackBase = if (withContour) MiuixTheme.colorScheme.surfaceContainer else MiuixTheme.colorScheme.surface
    val indicator = GlassSegmentedTabRowDefaults.indicatorColor().compositeOver(trackBase.copy(alpha = 1f))
    val backdrop = LocalBarBackdrop.current
    val surface = if (backdrop != null) backdrop.glassTabModifier(shape) else Modifier.background(trackBase, shape)
    BoxWithConstraints(modifier.fillMaxWidth().height(height)) {
        val viewport = if (constraints.hasBoundedWidth) constraints.maxWidth else naturalWidth
        val contentWidth = maxOf(viewport, naturalWidth)
        val slotWidth = (contentWidth - trackInset * 2 - gap * (tabs.size - 1)).toFloat() / tabs.size
        fun targetScroll(index: Int): Int =
            (trackInset + index * (slotWidth + gap) + slotWidth / 2 - viewport / 2f)
                .roundToInt().coerceIn(0, contentWidth - viewport)
        val scroll = rememberTabRowScroll(selected, targetScroll(selected))
        val select: (Int) -> Unit = { index ->
            // 手动滑走后再次点击当前已选标签时将其滚回视野居中。
            if (index == selected) scroll.reveal(targetScroll(index))
            onSelect(index)
        }
        val currentOnTap by rememberUpdatedState(select)
        val viewportWidth = with(density) { viewport.toDp() }
        val contentWidthDp = with(density) { contentWidth.toDp() }
        Box(
            Modifier.width(viewportWidth)
                .height(height)
                .glassShadow(shape, GlassShadows.Float)
                .clip(shape)
                .then(surface)
                .then(scroll.modifier),
        ) {
            GlassSegmentedTabRow(
                tabs = tabs,
                selectedIndex = selected,
                onSelect = select,
                backdrop = rememberLayerBackdrop(),
                modifier = Modifier.width(contentWidthDp),
                height = height,
                surfaceAlpha = 0f,
                trackColor = Color.Transparent,
                material = null,
                stroke = null,
                shadow = null,
                indicatorColor = indicator,
                selectedContentColor = MiuixTheme.colorScheme.onSurface,
                contentColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            TabUnreadBadges(tabs, unreadCounts, inset = GlassSegmentedTabRowDefaults.TrackPadding) { index ->
                ((index + 1) * (slotWidth + gap) - gap).roundToInt()
            }
            if (contentWidth > viewport) {
                // 轨道溢出时拦截触摸并在按下时记录命中项，横滑由外层滚动接管，确认点击再切页。
                Box(
                    Modifier.matchParentSize()
                        .pointerInput(tabs, slotWidth, trackInset, gap, layoutDirection) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                down.consume()
                                val x = if (layoutDirection == LayoutDirection.Rtl) {
                                    size.width - down.position.x
                                } else {
                                    down.position.x
                                }
                                val index = ((x - trackInset + gap / 2f) / (slotWidth + gap))
                                    .toInt().coerceIn(tabs.indices)
                                val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                                up.consume()
                                currentOnTap(index)
                            }
                        },
                )
            }
        }
    }
}

/** For tabs below a page header, record only the pager as the source of their native miuix blur. */
@Composable
fun MiuixTabScaffold(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    visible: Boolean = true,
    belowTabs: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    if (!visible) {
        content()
        return
    }
    MiuixScaffold(
        topBarScrollRequests = LocalTopBarScroll.current,
        topBar = {
            Column {
                MiuixTabRow(
                    tabs = tabs,
                    selectedTabIndex = selectedTabIndex,
                    onTabSelected = onTabSelected,
                )
                belowTabs()
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        CompositionLocalProvider(LocalTabContentPadding provides padding) {
            content()
        }
    }
}
