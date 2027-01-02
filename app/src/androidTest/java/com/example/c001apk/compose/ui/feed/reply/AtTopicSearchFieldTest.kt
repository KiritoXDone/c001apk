package com.example.c001apk.compose.ui.feed.reply

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.datastore.UserPreferencesCompat
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.theme.C001apkComposeTheme
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain

class AtTopicSearchFieldTest {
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
    fun searchIconHasSpaceInsideTheField() {
        compose.setContent {
            C001apkComposeTheme(materialYou = false) {
                AtTopicSearchField(keyword = "", title = "搜索用户", onKeywordChange = {})
            }
        }
        val field = compose.onNodeWithTag("at_search_field", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val icon = compose.onNodeWithTag("miuix_search_icon", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val minimumInset = with(compose.density) { 12.dp.toPx() }
        assertTrue(icon.left - field.left >= minimumInset)
        assertTrue(icon.right < field.right)
    }

    @Test
    fun searchInputAndClearUpdateKeyword() {
        var keyword by mutableStateOf("")
        val changes = mutableListOf<String>()
        var preferences by mutableStateOf(UserPreferencesCompat.default())
        compose.setContent {
            CompositionLocalProvider(LocalUserPreferences provides preferences) {
                C001apkComposeTheme(materialYou = false) {
                    AtTopicSearchField(keyword = keyword, title = "搜索用户") {
                        keyword = it
                        changes.add(it)
                    }
                }
            }
        }
        val clear = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.search_clear)
        for (solar in listOf(false, true)) {
            compose.runOnIdle {
                preferences = preferences.copy(useSolarIcons = solar)
                changes.clear()
            }
            compose.onNodeWithTag("at_search_field").performTextInput("C++")
            compose.onNodeWithContentDescription(clear).assertIsDisplayed().performClick()
            compose.runOnIdle {
                assertEquals("", keyword)
                assertEquals(listOf("C++", ""), changes)
            }
        }
    }
}
