package com.example.c001apk.compose.ui.feed

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.datastore.UserPreferencesCompat
import com.example.c001apk.compose.logic.model.BottomBarStyle
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.MoreMenuButton
import com.example.c001apk.compose.ui.theme.C001apkComposeTheme
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FeedDetailScaffoldTest {
    @get:Rule val compose = createComposeRule()

    private val post = Gson().fromJson("""{"id":"1","feedType":"feed"}""", HomeFeedResponse.Data::class.java)
    private val feed = mutableStateOf<HomeFeedResponse.Data?>(post)
    private val prefs = mutableStateOf(UserPreferencesCompat.default().copy(isLogin = true, hapticFeedback = false))
    private val split = mutableStateOf(false)
    private val postList = LazyListState()
    private val replyList = LazyListState()
    private val replies = mutableListOf<String?>()
    private var bottomInset = 0f

    private fun replyButton() = compose.onNodeWithContentDescription(
        InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.feed_reply_action),
    )

    private fun showDetail() {
        compose.setContent {
            CompositionLocalProvider(LocalUserPreferences provides prefs.value) {
                C001apkComposeTheme(materialYou = false, darkTheme = prefs.value.pureBlack, pureBlack = prefs.value.pureBlack) {
                    val current = feed.value
                    FeedDetailScaffold(
                        feed = current,
                        onReply = { replies += current?.id },
                        topBar = { reply ->
                            FeedTopBar(
                                title = "动态",
                                windowInsets = WindowInsets.statusBars,
                                onTitleClick = { error("点击回复不应切换阅读位置") },
                                navigationIcon = { BackButton {} },
                                actions = {
                                    reply()
                                    MoreMenuButton {}
                                },
                            )
                        },
                    ) { padding, replyBottomSpacing ->
                        bottomInset = with(LocalDensity.current) { padding.calculateBottomPadding().toPx() }
                        FeedDetailLists(
                            split = split.value,
                            postState = postList,
                            replyState = replyList,
                            padding = padding,
                            replyBottomSpacing = replyBottomSpacing,
                            hideUntilReplyPositioned = false,
                            postItems = {
                                item { Box(Modifier.fillMaxWidth().height(160.dp)) }
                            },
                            replyItems = {
                                items(40) { index ->
                                    Box(Modifier.fillMaxWidth().height(80.dp).testTag("reply-$index"))
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    @Test
    fun movingTheOnlyButtonKeepsTheCurrentPostAndScrollPosition() {
        showDetail()
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val top = replyButton().assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(top.bottom < root.center.y)
        replyButton().performTouchInput { click() }
        compose.onNodeWithTag("feed_detail_list").performScrollToIndex(16)
        val before = compose.onNodeWithTag("reply-15").fetchSemanticsNode().boundsInRoot
        compose.runOnIdle { prefs.value = prefs.value.copy(useFloatingFeedReplyButton = true) }
        val floating = replyButton().assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(floating.top > root.center.y && floating.left > root.center.x)
        assertEquals(before, compose.onNodeWithTag("reply-15").fetchSemanticsNode().boundsInRoot)
        replyButton().performTouchInput { click() }
        compose.runOnIdle { feed.value = post.copy(id = "2", feedType = "feedArticle") }
        replyButton().performTouchInput { click() }
        compose.runOnIdle { prefs.value = prefs.value.copy(useFloatingFeedReplyButton = false) }
        assertEquals(top, replyButton().fetchSemanticsNode().boundsInRoot)
        compose.runOnIdle { assertEquals(listOf("1", "1", "2"), replies) }
    }

    @Test
    fun guestsLoadingQuestionsAndVotesDoNotGetEitherButton() {
        val embeddedVote = post.copy(vote = Gson().fromJson("""{"id":"3"}""", HomeFeedResponse.Vote::class.java))
        val ineligible = listOf(null, post.copy(feedType = "question"), post.copy(feedType = "vote"), embeddedVote)
        showDetail()
        for (floating in listOf(false, true)) {
            compose.runOnIdle {
                prefs.value = prefs.value.copy(useFloatingFeedReplyButton = floating, isLogin = false)
                feed.value = post
            }
            replyButton().assertDoesNotExist()
            for (data in ineligible) {
                compose.runOnIdle {
                    prefs.value = prefs.value.copy(isLogin = true)
                    feed.value = data
                }
                replyButton().assertDoesNotExist()
            }
        }
    }

    @Test
    fun onlyTheRepliesColumnReservesSpaceWhileTheButtonIsFloating() {
        split.value = true
        showDetail()
        val original = compose.runOnIdle { postList.layoutInfo.afterContentPadding }
        compose.runOnIdle {
            assertEquals(original, replyList.layoutInfo.afterContentPadding)
            prefs.value = prefs.value.copy(useFloatingFeedReplyButton = true)
        }
        compose.runOnIdle {
            assertEquals(original, postList.layoutInfo.afterContentPadding)
            assertTrue(replyList.layoutInfo.afterContentPadding > original)
            prefs.value = prefs.value.copy(isLogin = false)
        }
        compose.runOnIdle { assertEquals(original, replyList.layoutInfo.afterContentPadding) }
    }

    @Test
    fun floatingButtonStaysClickableAboveSystemBarsAndClearOfTheLastReply() {
        prefs.value = prefs.value.copy(useFloatingFeedReplyButton = true)
        showDetail()
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        for (style in BottomBarStyle.entries) {
            for (blur in listOf(false, true)) {
                compose.runOnIdle {
                    prefs.value = prefs.value.copy(bottomBarStyle = style, blurBars = blur, pureBlack = blur)
                }
                val button = replyButton().assertIsDisplayed().assertHasClickAction()
                    .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
                val bounds = button.fetchSemanticsNode().boundsInRoot
                assertTrue(bounds.bottom < root.bottom - bottomInset)
                button.performTouchInput { click() }
            }
        }
        compose.runOnIdle { assertEquals(BottomBarStyle.entries.size * 2, replies.size) }
        for (twoColumns in listOf(false, true)) {
            compose.runOnIdle { split.value = twoColumns }
            val list = compose.onNodeWithTag(if (twoColumns) "feed_detail_replies" else "feed_detail_list")
            list.performScrollToIndex(if (twoColumns) 39 else 40)
            val button = replyButton().assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val last = compose.onNodeWithTag("reply-39").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue(last.bottom < button.top)
            assertTrue(button.left > list.fetchSemanticsNode().boundsInRoot.center.x)
        }
    }
}
