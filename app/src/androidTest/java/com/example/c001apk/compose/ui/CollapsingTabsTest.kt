package com.example.c001apk.compose.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.logic.datastore.UserPreferencesCompat
import com.example.c001apk.compose.logic.model.TopBarStyle
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.CategoryFeedPager
import com.example.c001apk.compose.ui.component.CategoryTabScaffold
import com.example.c001apk.compose.ui.component.MiuixHeader
import com.example.c001apk.compose.ui.component.MiuixTabRow
import com.example.c001apk.compose.ui.component.MiuixTopBar
import com.example.c001apk.compose.ui.component.TopBarScrollEffect
import com.example.c001apk.compose.ui.component.categoryTabScroll
import com.example.c001apk.compose.ui.home.topic.CategorySidebar
import com.example.c001apk.compose.ui.topic.TopicDetailLayout
import com.example.c001apk.compose.ui.topic.TopicTopBarTitle
import me.onebone.toolbar.CollapsingToolbarState
import me.onebone.toolbar.rememberCollapsingToolbarScaffoldState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.PullToRefreshState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.theme.MiuixTheme

class CollapsingTabsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun categoryTabsStayPinnedAcrossPagesAndReselectScrollsBeforeRefreshing() {
        val enabled = mutableStateOf(true)
        val labels = mutableStateOf(listOf("动态", "热门", "应用"))
        val lists = arrayOfNulls<LazyListState>(labels.value.size)
        val refreshedPages = mutableListOf<Int>()
        compose.setContent {
            CompositionLocalProvider(
                LocalUserPreferences provides UserPreferencesCompat.default().copy(
                    pinCategoryTabsOnly = enabled.value,
                    topBarStyle = TopBarStyle.OS4,
                ),
            ) {
                MiuixTheme {
                    CategoryFeedPager(
                        tabs = labels.value,
                        topBar = { MiuixTopBar("主页") },
                    ) { page, padding, refreshState, resetRefreshState ->
                        val list = rememberLazyListState()
                        lists[page] = list
                        TopBarScrollEffect { list.animateScrollToItem(0) }
                        LaunchedEffect(refreshState) {
                            if (refreshState) {
                                refreshedPages += page
                                resetRefreshState()
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().categoryTabScroll(list).testTag("page$page"),
                            state = list,
                            contentPadding = padding,
                        ) {
                            items(if (page == 2) 1 else 80) {
                                Text("内容 $page/$it", Modifier.height(80.dp))
                            }
                        }
                    }
                }
            }
        }

        val expandedTop = tabTop("动态")
        swipeUp("page0")
        compose.onNodeWithText("主页").assertIsNotDisplayed()
        val pinnedTop = tabTop("动态")
        assertTrue(pinnedTop < expandedTop)
        compose.onNodeWithTag("page0").performTouchInput {
            swipe(Offset(centerX, height * .4f), Offset(centerX, height * .47f), 600)
        }
        assertEquals(pinnedTop, tabTop("动态"), 1f)
        val firstPosition = compose.runOnIdle { lists[0]!!.firstVisibleItemIndex }
        assertTrue(firstPosition > 0)
        compose.onNodeWithText("热门").performClick()
        assertEquals(pinnedTop, tabTop("热门"), 1f)
        swipeUp("page1")
        compose.onNodeWithText("动态").performClick()
        compose.runOnIdle { assertEquals(firstPosition, lists[0]!!.firstVisibleItemIndex) }
        compose.onNodeWithText("动态").performClick()
        compose.onNodeWithText("主页").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(0, lists[0]!!.firstVisibleItemIndex)
            assertTrue(lists[1]!!.firstVisibleItemIndex > 0)
            assertTrue(refreshedPages.isEmpty())
        }
        compose.onNodeWithText("动态").performClick()
        compose.runOnIdle { assertEquals(listOf(0), refreshedPages) }

        swipeUp("page0")
        compose.onNodeWithText("应用").performClick()
        compose.onNodeWithText("主页").assertIsDisplayed()
        swipeUp("page2")
        assertEquals(expandedTop, tabTop("应用"), 1f)
        compose.onNodeWithText("热门").performClick()
        swipeUp("page1")
        compose.runOnIdle { enabled.value = false }
        compose.onNodeWithText("主页").assertIsDisplayed()
        swipeUp("page1")
        assertEquals(expandedTop, tabTop("热门"), 1f)
        compose.onNodeWithText("热门").performClick()
        compose.runOnIdle {
            assertEquals(0, lists[1]!!.firstVisibleItemIndex)
            assertEquals(listOf(0), refreshedPages)
        }
        compose.onNodeWithText("热门").performClick()
        compose.runOnIdle { assertEquals(listOf(0, 1), refreshedPages) }

        compose.onNodeWithText("动态").performClick()
        compose.runOnIdle { enabled.value = true }
        swipeUp("page0")
        compose.onNodeWithText("主页").assertIsNotDisplayed()
        compose.runOnIdle { labels.value = listOf("动态") }
        compose.onNodeWithText("主页").assertIsDisplayed()
        swipeUp("page0")
        compose.onNodeWithText("主页").assertIsDisplayed()
        compose.onNodeWithText("动态").assertIsDisplayed()
        compose.onNodeWithText("动态").performClick()
        compose.runOnIdle {
            assertEquals(0, lists[0]!!.firstVisibleItemIndex)
            assertEquals(listOf(0, 1), refreshedPages)
        }
        compose.onNodeWithText("动态").performClick()
        compose.runOnIdle { assertEquals(listOf(0, 1, 0), refreshedPages) }
    }

    @Test
    fun onlyTheCatalogContentMovesTheTitleAndAnEmptyListRestoresIt() {
        val itemCount = mutableIntStateOf(60)
        lateinit var sidebar: LazyListState
        compose.setContent {
            MiuixTheme {
                CategoryTabScaffold(
                    topBar = { MiuixTopBar("主页") },
                    tabCount = 2,
                    tabs = { onReselect -> MiuixTabRow(listOf("话题", "数码"), 0, { onReselect() }) },
                    onRefresh = null,
                ) { padding ->
                    Row(Modifier.fillMaxSize()) {
                        sidebar = rememberLazyListState()
                        CategorySidebar(sidebar, padding, Modifier.weight(1f).testTag("sidebar")) {
                            items(50) { Text("分类 $it", Modifier.height(56.dp)) }
                        }
                        val list = rememberLazyListState()
                        TopBarScrollEffect { list.animateScrollToItem(0) }
                        LazyColumn(
                            modifier = Modifier.weight(2f).fillMaxSize().categoryTabScroll(list).testTag("catalog"),
                            contentPadding = padding,
                            state = list,
                        ) {
                            items(itemCount.intValue) { Text("内容 $it", Modifier.height(64.dp)) }
                        }
                    }
                }
            }
        }

        val expandedTop = tabTop("话题")
        swipeUp("sidebar")
        compose.runOnIdle { assertTrue(sidebar.canScrollBackward) }
        assertEquals(expandedTop, tabTop("话题"), 1f)
        swipeUp("catalog")
        compose.onNodeWithText("主页").assertIsNotDisplayed()
        compose.onNodeWithText("话题").performClick()
        compose.onNodeWithText("主页").assertIsDisplayed()
        swipeUp("catalog")
        compose.onNodeWithText("主页").assertIsNotDisplayed()
        compose.runOnIdle { itemCount.intValue = 0 }
        assertEquals(expandedTop, tabTop("话题"), 1f)
    }

    @Test
    fun topicRevealsTheSmallTitleBeforeTheNavigationRowScrollsAway() {
        lateinit var description: CollapsingToolbarState
        lateinit var list: LazyStaggeredGridState
        lateinit var pull: PullToRefreshState
        var refreshes = 0
        val tabCount = mutableIntStateOf(2)
        compose.setContent {
            MiuixTheme {
                val state = rememberCollapsingToolbarScaffoldState()
                description = state.toolbarState
                val density = LocalDensity.current
                val topInset = WindowInsets.statusBars.getTop(density)
                TopicDetailLayout(
                    state = state,
                    topBarHeightPx = topInset + with(density) { 52.dp.roundToPx() },
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        MiuixHeader(
                            title = { TopicTopBarTitle("小标题", description) },
                            modifier = Modifier.testTag("navigation"),
                        )
                    },
                    descriptionHeader = { modifier ->
                        Box(modifier.fillMaxWidth().height(132.dp)) { Text("大标题") }
                    },
                    tabCount = tabCount.intValue,
                    tabs = { onReselect ->
                        MiuixTabRow(listOf("讨论", "问答"), 0, { onReselect() })
                    },
                    onRefresh = { refreshes++ },
                ) { padding, listModifier ->
                    list = rememberLazyStaggeredGridState()
                    pull = rememberPullToRefreshState()
                    TopBarScrollEffect { list.animateScrollToItem(0) }
                    PullToRefresh(
                        isRefreshing = false,
                        onRefresh = { refreshes++ },
                        pullToRefreshState = pull,
                        contentPadding = padding,
                    ) {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(1),
                            state = list,
                            contentPadding = padding,
                            modifier = listModifier.fillMaxSize().categoryTabScroll(list) {
                                list.firstVisibleItemIndex > 0
                            }.testTag("feed"),
                        ) {
                            item { Text("默认 最新 热度", Modifier.height(36.dp)) }
                            items(50) { Text("内容 $it", Modifier.height(100.dp)) }
                        }
                    }
                }
            }
        }

        compose.onNodeWithText("大标题").assertIsDisplayed()
        compose.onNodeWithText("小标题").assertDoesNotExist()
        val expandedTop = tabTop("讨论")
        compose.onNodeWithTag("feed").performTouchInput {
            val distance = description.maxHeight + viewConfiguration.touchSlop + 8f
            swipe(Offset(centerX, centerY), Offset(centerX, centerY - distance), 1_200)
        }
        compose.onNodeWithText("小标题").assertIsDisplayed()
        compose.onNodeWithText("默认 最新 热度").assertIsDisplayed()
        val compactTop = tabTop("讨论")
        assertTrue(compactTop < expandedTop)
        swipeUp("feed")
        compose.onNodeWithText("小标题").assertIsNotDisplayed()
        compose.onNodeWithText("默认 最新 热度").assertDoesNotExist()
        val pinnedTop = tabTop("讨论")
        assertTrue(pinnedTop < compactTop)
        compose.runOnIdle { list.requestScrollToItem(0) }
        compose.onNodeWithTag("feed").performTouchInput {
            val distance = compactTop - pinnedTop + viewConfiguration.touchSlop + 4f
            swipe(Offset(centerX, height * .3f), Offset(centerX, height * .3f + distance), 1_000)
        }
        compose.onNodeWithText("小标题").assertIsDisplayed()
        compose.runOnIdle {
            assertTrue(description.height < description.maxHeight)
            assertEquals(0f, pull.dragOffset, 0.01f)
            assertEquals(0, refreshes)
        }
        swipeUp("feed")
        compose.onNodeWithText("讨论").performClick()
        compose.runOnIdle {
            assertEquals(description.maxHeight, description.height)
            assertEquals(0, refreshes)
        }
        compose.onNodeWithText("大标题").assertIsDisplayed()
        compose.onNodeWithText("讨论").performClick()
        compose.runOnIdle { assertEquals(1, refreshes) }
        for (count in listOf(1, 0)) {
            compose.runOnIdle { tabCount.intValue = count }
            swipeUp("feed")
            compose.onNodeWithText("小标题").assertIsDisplayed()
            compose.onNodeWithText("讨论").assertDoesNotExist()
        }
    }

    private fun tabTop(label: String): Float =
        compose.onNodeWithText(label).assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top

    private fun swipeUp(tag: String) {
        compose.onNodeWithTag(tag).performTouchInput {
            swipe(Offset(centerX, height * .8f), Offset(centerX, height * .3f), 600)
        }
    }
}
