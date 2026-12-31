package com.example.c001apk.compose.ui

import android.os.ParcelFileDescriptor
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.c001apk.compose.logic.datastore.UserPreferencesCompat
import com.example.c001apk.compose.logic.model.BottomBarStyle
import com.example.c001apk.compose.logic.model.MainNavigationOrder
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.MiuixNavigationScaffold
import com.example.c001apk.compose.ui.main.MainPageState
import com.example.c001apk.compose.ui.main.MainSectionPager
import com.example.c001apk.compose.ui.main.mainNavigationItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

class MainSectionSwipeTest {
    private val compose = createComposeRule()
    private val state = MainPageState()
    private val order = mutableStateOf(MainNavigationOrder.default)
    private val selections = mutableListOf<Int>()

    @get:Rule
    val rule: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.uiAutomation.executeShellCommand(
                "am start -W -n ${instrumentation.targetContext.packageName}/androidx.activity.ComponentActivity",
            ).use { descriptor ->
                ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { it.readBytes() }
            }
        }
    }).around(compose)

    private fun showSections(
        tabCount: Int,
        initialTab: Int = 0,
        pagesOrder: List<Int> = MainNavigationOrder.default,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) {
        order.value = pagesOrder
        compose.setContent {
            val pages = order.value
            val preferences = UserPreferencesCompat.default().copy(
                mainNavigationOrder = pages,
                bottomBarStyle = BottomBarStyle.Classic,
            )
            CompositionLocalProvider(
                LocalUserPreferences provides preferences,
                LocalLayoutDirection provides layoutDirection,
            ) {
                MiuixTheme {
                    MiuixNavigationScaffold(
                        items = mainNavigationItems(state.selectedIndex, pages),
                        selectedIndex = pages.indexOf(state.selectedIndex),
                        wide = false,
                        unreadCount = 0,
                        onSelect = { state.select(pages[it]) },
                    ) { padding ->
                        Box(Modifier.fillMaxSize().padding(padding).testTag("sections")) {
                            MainSectionPager(state, pages, onSelect = { page ->
                                selections.add(page)
                                state.select(page)
                            }) { page ->
                                if (page == MainNavigationOrder.HOME) {
                                    val tabs = rememberPagerState(initialPage = initialTab) { tabCount }
                                    LaunchedEffect(tabs, tabCount) {
                                        snapshotFlow { tabs.settledPage }.collect { state.onHomeTabSettled(it, tabCount) }
                                    }
                                    HorizontalPager(state = tabs) { tab ->
                                        LazyColumn(Modifier.fillMaxSize().testTag("tab-$tab")) {
                                            items(40) { Text("动态 $it", Modifier.height(80.dp)) }
                                        }
                                    }
                                } else {
                                    Box(Modifier.fillMaxSize().testTag("section-$page"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun drag(start: Float, end: Float, durationMillis: Long = 550) {
        compose.onNodeWithTag("sections").performTouchInput {
            swipe(Offset(width * start, centerY), Offset(width * end, centerY), durationMillis = durationMillis)
        }
    }

    private fun assertPage(page: Int, tab: Int = 0) {
        val tag = if (page == MainNavigationOrder.HOME) "tab-$tab" else "section-$page"
        val viewport = compose.onNodeWithTag("sections").fetchSemanticsNode().boundsInRoot
        val pageBounds = compose.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertEquals(viewport.width, pageBounds.width, 1f)
        compose.runOnIdle {
            assertEquals(page, state.selectedIndex)
            assertFalse(state.homeRefreshing)
            assertFalse(state.followRefreshing)
        }
    }

    @Test
    fun quarterPageDragSwitchesAcrossDefaultBottomBarOrder() {
        showSections(tabCount = 2, initialTab = 1, pagesOrder = listOf(0, 1, 2))
        drag(.75f, .5f, durationMillis = 900)
        assertPage(MainNavigationOrder.FOLLOW)
        drag(.75f, .5f, durationMillis = 900)
        assertPage(MainNavigationOrder.PROFILE)
        drag(.25f, .5f, durationMillis = 900)
        assertPage(MainNavigationOrder.FOLLOW)
        drag(.25f, .5f, durationMillis = 900)
        assertPage(MainNavigationOrder.HOME, tab = 1)
        compose.runOnIdle {
            assertEquals(
                listOf(
                    MainNavigationOrder.FOLLOW,
                    MainNavigationOrder.PROFILE,
                    MainNavigationOrder.FOLLOW,
                    MainNavigationOrder.HOME,
                ),
                selections,
            )
        }
    }

    @Test
    fun shortSwipeFromBoundaryOpensAdjacentSectionOnlyAtSpeed() {
        showSections(tabCount = 2, pagesOrder = listOf(1, 0, 2))
        drag(.25f, .4f, durationMillis = 900)
        assertPage(MainNavigationOrder.HOME)
        drag(.25f, .4f, durationMillis = 80)
        assertPage(MainNavigationOrder.FOLLOW)
        drag(.75f, .6f, durationMillis = 80)
        assertPage(MainNavigationOrder.HOME)
    }

    @Test
    fun fastSwipeFollowsLayoutDirectionAndKeepsTabPriority() {
        showSections(tabCount = 2, pagesOrder = listOf(1, 0, 2), layoutDirection = LayoutDirection.Rtl)
        drag(.25f, .4f, durationMillis = 80)
        assertPage(MainNavigationOrder.HOME, tab = 1)
        drag(.75f, .6f, durationMillis = 80)
        assertPage(MainNavigationOrder.HOME, tab = 0)
        drag(.75f, .6f, durationMillis = 80)
        assertPage(MainNavigationOrder.FOLLOW)
    }

    @Test
    fun dragFollowsTheFingerAndFlickingBackCancelsTheSwitch() {
        showSections(tabCount = 2, pagesOrder = listOf(1, 0, 2))
        val sections = compose.onNodeWithTag("sections")
        val bounds = sections.fetchSemanticsNode().boundsInRoot
        sections.performTouchInput {
            down(Offset(width * .25f, centerY))
            moveTo(Offset(width * .35f, centerY))
        }
        val left = compose.onNodeWithTag("tab-0").fetchSemanticsNode().boundsInRoot.left
        assertEquals(.1f, (left - bounds.left) / bounds.width, .04f)
        sections.performTouchInput {
            moveTo(Offset(width * .65f, centerY), delayMillis = 200)
            moveTo(Offset(width * .6f, centerY), delayMillis = 16)
            moveTo(Offset(width * .55f, centerY), delayMillis = 16)
            moveTo(Offset(width * .5f, centerY), delayMillis = 16)
            up()
        }
        assertPage(MainNavigationOrder.HOME)
        compose.runOnIdle { assertTrue(selections.isEmpty()) }
    }

    @Test
    fun homeTabsConsumeSwipesBeforeAdjacentSectionsWithoutOvershoot() {
        showSections(tabCount = 2, initialTab = 0, pagesOrder = listOf(1, 0, 2))
        drag(.85f, .15f)
        assertPage(MainNavigationOrder.HOME, tab = 1)
        drag(.85f, .15f)
        assertPage(MainNavigationOrder.PROFILE)
        drag(.15f, .85f)
        assertPage(MainNavigationOrder.HOME, tab = 1)
        drag(.15f, .85f)
        assertPage(MainNavigationOrder.HOME, tab = 0)
        drag(.15f, .85f)
        assertPage(MainNavigationOrder.FOLLOW)
        compose.runOnIdle {
            assertEquals(
                listOf(
                    MainNavigationOrder.PROFILE,
                    MainNavigationOrder.HOME,
                    MainNavigationOrder.FOLLOW,
                ),
                selections,
            )
        }
    }

    @Test
    fun allCustomBottomBarOrdersControlSwipeSequence() {
        showSections(tabCount = 1, pagesOrder = MainNavigationOrder.default)
        val orders = listOf(
            listOf(0, 1, 2),
            listOf(0, 2, 1),
            listOf(1, 0, 2),
            listOf(1, 2, 0),
            listOf(2, 0, 1),
            listOf(2, 1, 0),
        )
        for (pages in orders) {
            compose.runOnIdle {
                order.value = pages
                state.selectedIndex = pages[0]
            }
            assertPage(pages[0])
            drag(.85f, .15f)
            assertPage(pages[1])
            drag(.85f, .15f)
            assertPage(pages[2])
            drag(.15f, .85f)
            assertPage(pages[1])
            drag(.15f, .85f)
            assertPage(pages[0])
        }
    }
}
