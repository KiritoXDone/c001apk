package com.example.c001apk.compose.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.datastore.UserPreferencesCompat
import com.example.c001apk.compose.logic.model.BottomBarStyle
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.ImageAction
import com.example.c001apk.compose.ui.component.MiuixIconSet
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.MiuixNavigationScaffold
import com.example.c001apk.compose.ui.main.mainNavigationItems
import com.example.c001apk.compose.ui.search.resolveSearchScopeMeta
import com.example.c001apk.compose.ui.settings.SettingsSection
import com.example.c001apk.compose.ui.theme.C001apkComposeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import top.yukonga.miuix.kmp.basic.Text

class NavigationAppearanceTest {
    private val compose = createComposeRule()
    @get:Rule val rule: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.uiAutomation.executeShellCommand(
                "am start -W -n ${instrumentation.targetContext.packageName}/androidx.activity.ComponentActivity",
            ).use { descriptor ->
                android.os.ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { it.readBytes() }
            }
        }
    }).around(compose)

    @Test
    fun switchingIconStyleUpdatesReorderedNavigationAndRememberedMenus() {
        val preferences = mutableStateOf(UserPreferencesCompat.default())
        val selected = mutableIntStateOf(1)
        var rendered = emptyList<ImageVector>()
        var rail = emptyList<ImageVector>()
        compose.setContent {
            CompositionLocalProvider(LocalUserPreferences provides preferences.value) {
                C001apkComposeTheme(materialYou = false) {
                    val scope = remember { resolveSearchScopeMeta("topic") }
                    val tabs = mainNavigationItems(selected.intValue, listOf(2, 0, 1))
                    val icons = tabs.map { it.first } + listOf(
                        SettingsSection.Appearance.icon(),
                        ImageAction.SHARE.icon(),
                        scope.icon(),
                    )
                    val sidebar = mainNavigationItems().map { it.first }
                    SideEffect {
                        rendered = icons
                        rail = sidebar
                    }
                }
            }
        }
        val original = with(MiuixIconSet.Default) {
            listOf(selectedProfile, selectedHome, selectedFollow, theme, share, tags)
        }
        compose.runOnIdle {
            assertEquals(original, rendered)
            preferences.value = preferences.value.copy(useSolarIcons = true)
        }
        with(MiuixIconSet.Solar) {
            compose.runOnIdle {
                assertEquals(listOf(contactsBook, desktop, selectedFollow, theme, share, tags), rendered)
                assertEquals(listOf(desktop, favorites, contactsBook), rail)
                selected.intValue = 2
            }
            compose.runOnIdle {
                assertEquals(listOf(selectedProfile, desktop, favorites, theme, share, tags), rendered)
                preferences.value = preferences.value.copy(useSolarIcons = false)
            }
        }
        compose.runOnIdle { assertEquals(original, rendered) }
    }

    @Test
    fun navigationAndBadgeSurviveIndependentAppearanceChanges() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preferences = mutableStateOf(UserPreferencesCompat.default())
        val selected = mutableIntStateOf(0)
        val unread = mutableIntStateOf(3)
        var bodyInstances = 0
        var selections = 0
        compose.setContent {
            CompositionLocalProvider(LocalUserPreferences provides preferences.value) {
                C001apkComposeTheme(materialYou = false) {
                    MiuixNavigationScaffold(
                        items = listOf(
                            MiuixIconVectors.desktop to "首页",
                            MiuixIconVectors.selectedFollow to "关注",
                            MiuixIconVectors.contactsBook to "我的",
                        ),
                        selectedIndex = selected.intValue,
                        wide = false,
                        unreadCount = unread.intValue,
                        onSelect = { selected.intValue = it; selections++ },
                    ) { padding ->
                        val instance = remember { ++bodyInstances }
                        Box(Modifier.fillMaxSize().padding(padding)) { Text("页面内容 $instance") }
                    }
                }
            }
        }
        val modes = listOf<Pair<BottomBarStyle?, Boolean>>(
            null to false,
            null to true,
            BottomBarStyle.OS4 to false,
            BottomBarStyle.Classic to true,
            BottomBarStyle.Floating to false,
        )
        for ((style, legacyFloating) in modes) {
            for (blur in listOf(false, true, false)) {
                compose.runOnIdle {
                    preferences.value = preferences.value.copy(
                        floatingNavigationBar = legacyFloating,
                        bottomBarStyle = style,
                        blurBars = blur,
                    )
                }
                val floating = style == BottomBarStyle.Floating || (style == null && legacyFloating)
                val glass = style == BottomBarStyle.OS4 || (style == null && !legacyFloating)
                (if (floating || glass) compose.onNodeWithContentDescription("关注")
                    else compose.onNodeWithText("关注")).performClick()
                compose.runOnIdle { assertEquals(1, selected.intValue) }
                if (glass) {
                    val before = selections
                    compose.onNodeWithContentDescription("关注").performClick()
                    compose.runOnIdle { assertEquals(before + 1, selections) }
                    compose.onNodeWithContentDescription(
                        context.getString(R.string.unread_description, "我的", "3"),
                    ).assertIsDisplayed()
                }
                (if (floating || glass) compose.onNodeWithContentDescription("我的", substring = glass)
                    else compose.onNodeWithText("我的")).performClick()
                compose.runOnIdle { assertEquals(2, selected.intValue) }
                compose.onNodeWithText("3", useUnmergedTree = true).assertIsDisplayed()
                compose.onNodeWithText("页面内容 1").assertIsDisplayed()
                compose.runOnIdle { assertEquals(1, bodyInstances) }
            }
        }
        compose.runOnIdle {
            preferences.value = preferences.value.copy(bottomBarStyle = BottomBarStyle.OS4)
            unread.intValue = 100
        }
        compose.onNodeWithText("99+", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription(
            context.getString(R.string.unread_description, "我的", "99+"),
        ).assertIsDisplayed()
        compose.runOnIdle { unread.intValue = 0 }
        compose.onNodeWithText("99+", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun bottomBarsSinkWhenSystemBottomInsetIsZero() {
        val preferences = mutableStateOf(UserPreferencesCompat.default())
        val bottomInsetPx = mutableIntStateOf(0)
        var inset24Px = 0
        var lastBottomPadding: Dp = 0.dp
        compose.setContent {
            val density = LocalDensity.current
            inset24Px = with(density) { 24.dp.roundToPx() }
            CompositionLocalProvider(LocalUserPreferences provides preferences.value) {
                C001apkComposeTheme(materialYou = false) {
                    MiuixNavigationScaffold(
                        items = listOf(
                            MiuixIconVectors.desktop to "首页",
                            MiuixIconVectors.selectedFollow to "关注",
                            MiuixIconVectors.contactsBook to "我的",
                        ),
                        selectedIndex = 0,
                        wide = false,
                        unreadCount = 0,
                        onSelect = {},
                        bottomWindowInsets = WindowInsets(bottom = bottomInsetPx.intValue),
                    ) { padding ->
                        lastBottomPadding = padding.calculateBottomPadding()
                        Box(Modifier.fillMaxSize().padding(padding)) { Text("页面内容") }
                    }
                }
            }
        }
        for (style in BottomBarStyle.entries) {
            compose.runOnIdle {
                preferences.value = preferences.value.copy(
                    bottomBarStyle = style,
                    floatingNavigationBar = style == BottomBarStyle.Floating,
                    blurBars = false,
                )
                bottomInsetPx.intValue = inset24Px
            }
            compose.waitForIdle()
            val tabNode = when (style) {
                BottomBarStyle.Classic -> compose.onNodeWithText("首页")
                BottomBarStyle.Floating, BottomBarStyle.OS4, BottomBarStyle.LiquidGlass ->
                    compose.onNodeWithContentDescription("首页")
            }
            val heightWithInset = lastBottomPadding
            val tabBottomWithInset = tabNode.fetchSemanticsNode().boundsInRoot.bottom

            compose.runOnIdle { bottomInsetPx.intValue = 0 }
            compose.waitForIdle()
            val heightWithoutInset = lastBottomPadding
            val tabBottomWithoutInset = tabNode.fetchSemanticsNode().boundsInRoot.bottom

            assertEquals(
                "Expected $style bottom bar height to shrink by 24dp",
                24f,
                (heightWithInset - heightWithoutInset).value,
                1f,
            )
            assertEquals(
                "Expected $style tab to sink by 24dp",
                inset24Px.toFloat(),
                tabBottomWithoutInset - tabBottomWithInset,
                2f,
            )
            if (style == BottomBarStyle.Classic) {
                assertTrue(
                    "Expected Classic bar without bottom inset to avoid 24dp floor, got $heightWithoutInset",
                    heightWithoutInset < 64.dp,
                )
            }
        }
    }
}
