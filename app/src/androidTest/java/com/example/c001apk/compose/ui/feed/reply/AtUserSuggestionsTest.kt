package com.example.c001apk.compose.ui.feed.reply

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.platform.app.InstrumentationRegistry
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.model.RecentAtUser
import com.example.c001apk.compose.logic.providable.LocalUserRemarks
import com.example.c001apk.compose.logic.state.FooterState
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.theme.C001apkComposeTheme
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain

class AtUserSuggestionsTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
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
    fun selectingAnAccountWithARemarkInsertsOnlyThePublicName() {
        val user = Gson().fromJson(
            """{"entityType":"contacts","fUserInfo":{"uid":22,"username":"山海"}}""",
            HomeFeedResponse.Data::class.java,
        )
        var selected: AtUser? = null
        var recent by mutableStateOf(emptyList<RecentAtUser>())
        compose.setContent {
            C001apkComposeTheme(materialYou = false) {
                CompositionLocalProvider(LocalUserRemarks provides mapOf("22" to "同学")) {
                    AtUserSuggestions(
                        recentUsers = recent,
                        state = LoadingState.Success(listOf(user)),
                        footerState = FooterState.End,
                        stopAutomaticLoading = true,
                        onLoadMore = {},
                        onSelectUser = { selected = it },
                    )
                }
            }
        }
        compose.onNodeWithText("山海", substring = true).assertDoesNotExist()
        compose.onNodeWithText("同学").performClick()
        compose.runOnIdle {
            assertEquals("山海", selected?.username)
            selected = null
            recent = listOf(RecentAtUser(avatar = "", username = "山海"))
        }
        compose.onNodeWithText(context.getString(R.string.mention_recent)).assertIsDisplayed()
        compose.onNodeWithText("山海", substring = true).assertDoesNotExist()
        compose.onNodeWithText("同学").performClick()
        compose.runOnIdle { assertEquals("山海", selected?.username) }
    }

    @Test
    fun recentUsersAppearFirstAndAreNotRepeatedInFollowedUsers() {
        val recent = listOf(RecentAtUser(id = 1, avatar = "", username = "小雨"))
        val followed = listOf("小雨", "山海").map { name ->
            Gson().fromJson("""{"entityType":"user","username":"$name"}""", HomeFeedResponse.Data::class.java)
        }
        val selected = mutableListOf<String>()
        compose.setContent {
            C001apkComposeTheme(materialYou = false) {
                AtUserSuggestions(
                    recentUsers = recent,
                    state = LoadingState.Success(followed),
                    footerState = FooterState.End,
                    stopAutomaticLoading = true,
                    onLoadMore = {},
                    onSelectUser = { selected.add(it.username) },
                )
            }
        }
        val recentTitle = compose.onNodeWithText(context.getString(R.string.mention_recent)).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val recentUser = compose.onNodeWithText("小雨").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val followTitle = compose.onNodeWithText(context.getString(R.string.mention_following)).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val followedUser = compose.onNodeWithText("山海").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(recentTitle.top < recentUser.top && recentUser.top < followTitle.top && followTitle.top < followedUser.top)
        compose.onAllNodesWithText("小雨", useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithText("小雨").performClick()
        compose.onNodeWithText("山海").performClick()
        compose.runOnIdle { assertEquals(listOf("小雨", "山海"), selected) }
    }

    @Test
    fun onlyFiveRecentUsersAreShownAndOtherFollowedUsersRemainAvailable() {
        var recent by mutableStateOf((1..7).map { index ->
            RecentAtUser(id = (8 - index).toLong(), avatar = "", username = "用户$index")
        })
        val followed = listOf("用户1", "用户5", "用户6").map { name ->
            Gson().fromJson("""{"entityType":"user","username":"$name"}""", HomeFeedResponse.Data::class.java)
        }
        val selected = mutableListOf<String>()
        compose.setContent {
            C001apkComposeTheme(materialYou = false) {
                AtUserSuggestions(
                    recentUsers = recent,
                    state = LoadingState.Success(followed),
                    footerState = FooterState.End,
                    stopAutomaticLoading = true,
                    onLoadMore = {},
                    onSelectUser = { user ->
                        selected.add(user.username)
                        val selectedRecent = recent.first { it.username == user.username }
                        recent = listOf(selectedRecent) + recent.filterNot { it.username == user.username }
                    },
                )
            }
        }

        val list = compose.onNode(hasScrollAction())
        list.performScrollToNode(hasText("用户6"))
        val followTitle = compose.onNodeWithText(context.getString(R.string.mention_following)).assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        val sixthUser = compose.onNodeWithText("用户6").assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        assertTrue(followTitle.top < sixthUser.top)
        compose.onNodeWithText("用户6").performClick()

        list.performScrollToNode(hasText(context.getString(R.string.mention_recent)))
        val movedUser = compose.onNodeWithText("用户6").assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        val firstUser = compose.onNodeWithText("用户1").assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        assertTrue(movedUser.top < firstUser.top)
        compose.onAllNodesWithText("用户6", useUnmergedTree = true).assertCountEquals(1)
        compose.runOnIdle { assertEquals(listOf("用户6"), selected) }

        list.performScrollToNode(hasText("用户5"))
        val nextFollowTitle = compose.onNodeWithText(context.getString(R.string.mention_following)).assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        val fifthUser = compose.onNodeWithText("用户5").assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        assertTrue(nextFollowTitle.top < fifthUser.top)
    }
}
