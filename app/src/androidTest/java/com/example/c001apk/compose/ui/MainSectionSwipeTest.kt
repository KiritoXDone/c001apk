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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.c001apk.compose.R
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

    private fun showSections(tabCount: Int, initialTab: Int = 0) {
        compose.setContent {
            val pages = order.value
            val preferences = UserPreferencesCompat.default().copy(
                mainNavigationOrder = pages,
                bottomBarStyle = BottomBarStyle.Classic,
            )
            CompositionLocalProvider(LocalUserPreferences provides preferences) {
                MiuixTheme {
                    MiuixNavigationScaffold(
                        items = mainNavigationItems(state.selectedIndex, pages),
                        selectedIndex = pages.indexOf(state.selectedIndex),
                        wide = false,
                        unreadCount = 0,
                        onSelect = { state.select(pages[it]) },
                    ) { padding ->
                        Box(Modifier.fillMaxSize().padding(padding).testTag("sections")) {
                            MainSectionPager(state, onSelect = { page ->
                                selections.add(page)
                                state.select(page)
                            }) { page ->
                                if (page == MainNavigationOrder.HOME) {
                                    val tabs = rememberPagerState(initialPage = initialTab) { tabCount }
                                    LaunchedEffect(tabs) {
                                        snapshotFlow { tabs.settledPage }.collect { state.onHomeTabSettled(it) }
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

    private fun drag(start: Float, end: Float) {
        compose.onNodeWithTag("sections").performTouchInput {
            swipe(Offset(width * start, centerY), Offset(width * end, centerY), durationMillis = 550)
        }
    }

    private fun assertPage(page: Int, tab: Int = 0) {
        val tag = if (page == MainNavigationOrder.HOME) "tab-$tab" else "section-$page"
        compose.onNodeWithTag(tag).assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(page, state.selectedIndex)
            assertFalse(state.homeRefreshing)
            assertFalse(state.followRefreshing)
        }
    }

    @Test
    fun homeTabsConsumeSwipesBeforeFollowingAndNeverOpenProfile() {
        showSections(tabCount = 2, initialTab = 1)
        drag(.85f, .15f)
        assertPage(MainNavigationOrder.HOME, tab = 1)
        drag(.15f, .85f)
        assertPage(MainNavigationOrder.HOME, tab = 0)
        drag(.2f, .3f)
        assertPage(MainNavigationOrder.HOME)
        drag(.15f, .85f)
        assertPage(MainNavigationOrder.FOLLOW)
        drag(.85f, .15f)
        assertPage(MainNavigationOrder.HOME)
        drag(.85f, .15f)
        assertPage(MainNavigationOrder.HOME, tab = 1)
        compose.runOnIdle { assertEquals(listOf(MainNavigationOrder.FOLLOW, MainNavigationOrder.HOME), selections) }
    }

    @Test
    fun singleTabSwipesFollowPageIdentityAndProfileStaysButtonOnly() {
        showSections(tabCount = 1)
        for (pages in listOf(listOf(0, 2, 1), listOf(1, 0, 2), listOf(2, 1, 0))) {
            compose.runOnIdle { order.value = pages }
            drag(.85f, .15f)
            assertPage(MainNavigationOrder.HOME)
            drag(.15f, .85f)
            assertPage(MainNavigationOrder.FOLLOW)
            drag(.85f, .15f)
            assertPage(MainNavigationOrder.HOME)
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.onNodeWithText(context.getString(R.string.profile)).performClick()
        drag(.15f, .85f)
        assertPage(MainNavigationOrder.PROFILE)
        compose.onNodeWithText(context.getString(R.string.follow)).performClick()
        assertPage(MainNavigationOrder.FOLLOW)
        drag(.85f, .15f)
        assertPage(MainNavigationOrder.HOME)
    }
}
