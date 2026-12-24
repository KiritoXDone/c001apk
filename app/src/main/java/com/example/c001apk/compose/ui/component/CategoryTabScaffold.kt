package com.example.c001apk.compose.ui.component

import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.offset
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import kotlinx.coroutines.flow.MutableSharedFlow
import me.onebone.toolbar.CollapsingToolbarState
import me.onebone.toolbar.ExperimentalToolbarApi
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBarState
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import kotlin.math.roundToInt

private class CategoryPage(val list: ScrollableState, val behavior: ScrollBehavior?)

private class CategoryHeader(
    val bar: TopAppBarState,
    val description: CollapsingToolbarState?,
    val canHideTitle: Boolean,
) {
    var page by mutableStateOf<CategoryPage?>(null)

    val canScroll: Boolean
        get() = page?.list?.let { it.canScrollForward || it.canScrollBackward } == true

    val isScrolled: Boolean
        get() = bar.heightOffset < 0f || page?.list?.canScrollBackward == true ||
            (description != null && description.height < description.maxHeight)

    suspend fun expandTitle() {
        if (bar.heightOffset == 0f) return
        val snap = page?.behavior?.snapAnimationSpec
        if (snap == null) {
            bar.heightOffset = 0f
            return
        }
        animate(bar.heightOffset, 0f, animationSpec = snap) { value, _ -> bar.heightOffset = value }
    }
}

private val LocalCategoryHeader = staticCompositionLocalOf<CategoryHeader?> { null }

// 只接入当前页的正文，放在下拉刷新内部，侧边分类目录和预加载页不参与。
@Composable
internal fun Modifier.categoryTabScroll(
    list: ScrollableState,
    canCollapse: () -> Boolean = { true },
): Modifier {
    val header = LocalCategoryHeader.current ?: return this
    if (!LocalTopBarScrollActive.current) return this
    val behavior = if (header.canHideTitle) {
        MiuixScrollBehavior(
            state = header.bar,
            canScroll = {
                header.bar.heightOffset < 0f ||
                    (header.canScroll && (header.description == null || canCollapse()))
            },
        )
    } else null
    DisposableEffect(header, list, behavior) {
        val page = CategoryPage(list, behavior)
        header.page = page
        onDispose { if (header.page === page) header.page = null }
    }
    return if (behavior == null) this else nestedScroll(behavior.nestedScrollConnection)
}

@Composable
internal fun CategoryFeedPager(
    tabs: List<String>,
    topBar: @Composable () -> Unit,
    content: @Composable (
        index: Int,
        padding: PaddingValues,
        refreshState: Boolean,
        resetRefreshState: () -> Unit,
    ) -> Unit,
) {
    val pager = rememberPagerState { tabs.size }
    var refreshPage by remember { mutableStateOf<Int?>(null) }
    CategoryTabScaffold(
        topBar = topBar,
        tabCount = tabs.size,
        tabs = { onReselect ->
            MiuixPagerTabRow(tabs = tabs, pagerState = pager, onReselect = onReselect)
        },
        onRefresh = { refreshPage = pager.currentPage },
    ) { padding ->
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { index ->
            TopBarScrollPage(pager.currentPage == index) {
                content(index, padding, refreshPage == index) { refreshPage = null }
            }
        }
    }
}

@OptIn(ExperimentalToolbarApi::class)
@Composable
internal fun CategoryTabScaffold(
    topBar: @Composable () -> Unit,
    tabCount: Int,
    tabs: @Composable (onReselect: () -> Unit) -> Unit,
    onRefresh: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onTabsHeightChanged: (Int) -> Unit = {},
    description: CollapsingToolbarState? = null,
    refreshRequested: Boolean = false,
    contentWindowInsets: WindowInsets = MiuixScaffoldDefaults.contentWindowInsets,
    content: @Composable (PaddingValues) -> Unit,
) {
    val hasTabs = tabCount > 0
    val enabled = tabCount > 1 && LocalUserPreferences.current.pinCategoryTabsOnly
    val bar = rememberTopAppBarState(initialHeightOffsetLimit = 0f)
    val header = remember(bar, description, enabled) { CategoryHeader(bar, description, enabled) }
    val requests = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
    val topInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top)
    val density = LocalDensity.current
    var tabsHeightPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(header, enabled, refreshRequested) {
        if (!enabled || refreshRequested) {
            bar.heightOffset = 0f
            return@LaunchedEffect
        }
        snapshotFlow { header.canScroll }.collect { canScroll ->
            if (!canScroll && bar.heightOffset < 0f) {
                // 等待切页首帧完成布局，空内容与短列表需保留标题栏入口。
                withFrameNanos { }
                if (!header.canScroll) header.expandTitle()
            }
        }
    }

    MiuixScaffold(
        modifier = modifier,
        topBarScrollRequests = requests,
        contentWindowInsets = contentWindowInsets,
        topBar = {
            Column(Modifier.windowInsetsPadding(topInsets)) {
                Box(
                    Modifier.graphicsLayer { clip = enabled && bar.heightOffset < 0f }
                        .collapsingTitle(bar, enabled),
                ) { topBar() }
                if (description != null) {
                    Layout(content = {}) { _, constraints ->
                        layout(constraints.maxWidth, constraints.constrainHeight(description.height)) {}
                    }
                }
                Box(
                    Modifier.onSizeChanged {
                        tabsHeightPx = it.height
                        onTabsHeightChanged(it.height)
                    },
                ) {
                    if (hasTabs) {
                        tabs {
                            if (onRefresh == null || header.isScrolled) {
                                requests.tryEmit(Unit)
                            } else {
                                onRefresh()
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        TopBarScrollEffect {
            if (enabled) header.expandTitle()
            if (description != null && description.height < description.maxHeight) {
                description.expand()
                // 原生动画逐帧取整后可能剩下 1 像素，补齐后再次点分类才能刷新。
                description.dispatchRawDelta((description.maxHeight - description.height).toFloat())
            }
        }
        val fixedTop = with(density) {
            val fixedTitlePx = if (enabled) 0 else -bar.heightOffsetLimit.roundToInt()
            (topInsets.getTop(this) + tabsHeightPx + fixedTitlePx).toDp()
        }
        val listPadding = PaddingValues(top = fixedTop, bottom = padding.calculateBottomPadding())
        CompositionLocalProvider(LocalCategoryHeader provides if (hasTabs) header else null) {
            // 列表只为固定部分预留空间。标题与简介的位移留在布局阶段，保持分页锚点。
            Box(
                Modifier.fillMaxSize().layout { measurable, constraints ->
                    val titlePx = if (enabled) (bar.heightOffset - bar.heightOffsetLimit).roundToInt() else 0
                    val child = measurable.measure(constraints.offset(vertical = -titlePx))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        child.placeRelative(0, titlePx + (description?.height ?: 0))
                    }
                },
            ) {
                content(listPadding)
            }
        }
    }
}

private fun Modifier.collapsingTitle(bar: TopAppBarState, enabled: Boolean) = layout { measurable, constraints ->
    val title = measurable.measure(constraints)
    val limit = -title.height.toFloat()
    if (bar.heightOffsetLimit != limit) {
        val fraction = bar.collapsedFraction
        bar.heightOffsetLimit = limit
        bar.heightOffset = limit * fraction
    }
    val offset = if (enabled) bar.heightOffset.roundToInt() else 0
    val height = title.height + offset
    layout(title.width, height) {
        if (height > 0) title.placeRelative(0, offset)
    }
}
