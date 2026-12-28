package com.example.c001apk.compose.ui

import android.os.ParcelFileDescriptor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.datastore.UserPreferencesCompat
import com.example.c001apk.compose.logic.follow.RelationshipList
import com.example.c001apk.compose.logic.follow.RelationshipResults
import com.example.c001apk.compose.logic.follow.RelationshipUser
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.providable.LocalUserRemarks
import com.example.c001apk.compose.ui.ffflist.RelationshipSearchButton
import com.example.c001apk.compose.ui.ffflist.RelationshipSearchContent
import com.example.c001apk.compose.ui.home.FollowTopBar
import com.example.c001apk.compose.ui.theme.C001apkComposeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain

class RelationshipSearchTest {
    private val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val query = mutableStateOf("")
    private val users = listOf(
        RelationshipUser("21", "小李"),
        RelationshipUser("36", "Orange"),
        RelationshipUser("37", "小李同名"),
    )
    private val results = mutableStateOf(RelationshipResults(users, complete = true))
    private val loading = mutableStateOf(false)
    private val remarks = mutableStateOf(mapOf("21" to "小组长"))
    private var opened: String? = null
    private var edited: String? = null
    private var more = 0
    private var closed = false

    @get:Rule
    val rule: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.uiAutomation.executeShellCommand(
                "am start -W -n ${instrumentation.targetContext.packageName}/androidx.activity.ComponentActivity",
            ).use { ParcelFileDescriptor.AutoCloseInputStream(it).use { input -> input.readBytes() } }
        }
    }).around(compose)

    private fun show(list: RelationshipList) {
        compose.setContent {
            CompositionLocalProvider(
                LocalUserPreferences provides UserPreferencesCompat.default().copy(uid = "11", isLogin = true),
                LocalUserRemarks provides remarks.value,
            ) {
                C001apkComposeTheme(materialYou = false) {
                    RelationshipSearchContent(
                        list = list,
                        query = query.value,
                        onQueryChange = { query.value = it },
                        results = results.value,
                        blocked = setOf("37"),
                        isLoading = loading.value,
                        onLoadMore = { more++ },
                        onBack = { closed = true },
                        onViewUser = { opened = it },
                        onEdit = if (list == RelationshipList.FOLLOWING) ({ edited = it }) else null,
                    )
                }
            }
        }
    }

    @Test
    fun followingOpensTheRightUserAndRechecksTheQueryWhenARemarkChanges() {
        show(RelationshipList.FOLLOWING)
        val field = compose.onNodeWithTag("relationship_query")
        field.performTextReplacement("小李")
        compose.onNodeWithTag("relationship_user_21").assertIsDisplayed()
        compose.onNodeWithTag("relationship_user_37").assertDoesNotExist()
        field.performTextReplacement("组长")
        field.performImeAction()
        compose.onNodeWithTag("edit_remark_21").performClick()
        compose.runOnIdle {
            assertEquals("21", edited)
            assertEquals(null, opened)
            remarks.value = mapOf("21" to "组员")
        }
        compose.onNodeWithText(context.getString(R.string.search_relationship_empty)).assertIsDisplayed()
        field.performTextReplacement(" @oRANge ")
        compose.onNodeWithTag("relationship_user_36").performClick()
        compose.runOnIdle { assertEquals("36", opened) }
        field.performTextReplacement("")
        compose.onNodeWithTag("relationship_user_36").assertDoesNotExist()
        compose.onNodeWithContentDescription(context.getString(R.string.action_close)).performClick()
        compose.runOnIdle { assertEquals(true, closed) }
    }

    @Test
    fun followerSearchPreservesHitsAndNeverReportsAnEmptyResultWhileIncomplete() {
        query.value = "36"
        results.value = RelationshipResults(users, error = "网络失败")
        show(RelationshipList.FOLLOWERS)
        compose.onNodeWithTag("relationship_user_36").assertIsDisplayed()
        compose.onNodeWithTag("edit_remark_36").assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.action_retry)).performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(1, more)
            results.value = RelationshipResults(users)
            query.value = "未读到的用户"
        }
        compose.onNodeWithText(context.getString(R.string.search_relationship_empty)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.search_relationship_more, users.size)).performClick()
        compose.runOnIdle {
            assertEquals(2, more)
            loading.value = true
        }
        compose.onNodeWithText(context.getString(R.string.search_relationship_loading)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.search_relationship_empty)).assertDoesNotExist()
    }

    @Test
    fun followingToolbarUsesTheLocalListOnlyForQuietFollows() {
        val category = mutableStateOf(0)
        var selected: RelationshipList? = null
        compose.setContent {
            C001apkComposeTheme(materialYou = false) {
                FollowTopBar(true, category.value, onSelectCategory = {}, onSearch = { selected = it })
            }
        }
        compose.onNodeWithTag("follow_category_selector").assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.search_following)).performClick()
        compose.runOnIdle {
            assertEquals(RelationshipList.FOLLOWING, selected)
            category.value = 5
        }
        compose.onNodeWithContentDescription(context.getString(R.string.search_local_follows)).performClick()
        compose.runOnIdle { assertEquals(RelationshipList.LOCAL, selected) }
    }

    @Test
    fun followersButtonHasItsOwnAccessibleLabelAndAction() {
        compose.setContent {
            C001apkComposeTheme(materialYou = false) {
                RelationshipSearchButton(RelationshipList.FOLLOWERS) { more++ }
            }
        }
        compose.onNodeWithContentDescription(context.getString(R.string.search_followers)).performClick()
        compose.runOnIdle { assertEquals(1, more) }
    }
}
