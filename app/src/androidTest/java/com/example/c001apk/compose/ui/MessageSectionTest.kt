package com.example.c001apk.compose.ui

import android.os.ParcelFileDescriptor
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.message.ProfileAccount
import com.example.c001apk.compose.ui.message.ProfileDashboard
import com.example.c001apk.compose.ui.notification.NoticeType
import com.example.c001apk.compose.ui.notification.NotificationCategories
import com.example.c001apk.compose.ui.notification.NotificationPager
import com.example.c001apk.compose.ui.theme.C001apkComposeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import top.yukonga.miuix.kmp.basic.Text

class MessageSectionTest {
    private val compose = createComposeRule()
    @get:Rule val rule: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.uiAutomation.executeShellCommand(
                "am start -W -n ${instrumentation.targetContext.packageName}/androidx.activity.ComponentActivity",
            ).use { ParcelFileDescriptor.AutoCloseInputStream(it).use { stream -> stream.readBytes() } }
        }
    }).around(compose)

    @Test fun dashboardStacksInboxTilesAndKeepsMessageDestinations() {
        val opened = mutableListOf<NoticeType>()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            C001apkComposeTheme(materialYou = false, fontScale = 1f) {
                Box(Modifier.width(350.dp)) {
                    ProfileDashboard(
                        account = ProfileAccount("示例用户", "", "4", "68", "100"),
                        statistics = listOf("70", "62", "27"),
                        counts = mapOf(
                            NoticeType.AT to 2,
                            NoticeType.COMMENT to 3,
                            NoticeType.NOTIFICATION to 5,
                            NoticeType.LIKE to 107,
                            NoticeType.FOLLOW to 0,
                            NoticeType.MESSAGE to 1,
                        ),
                        onOpenAccount = {},
                        onOpenStatistic = {},
                        onViewNotice = opened::add,
                        onOpenRecent = {},
                    )
                }
            }
        }

        val notices = compose.onNodeWithTag("profile_message_NOTICES").assertIsDisplayed()
        val messages = compose.onNodeWithTag("profile_message_MESSAGES").assertIsDisplayed()
        val likes = compose.onNodeWithTag("profile_message_LIKES").assertIsDisplayed()
        val follows = compose.onNodeWithTag("profile_message_FOLLOWS").assertIsDisplayed()
        val noticeBounds = notices.fetchSemanticsNode().boundsInRoot
        val messageBounds = messages.fetchSemanticsNode().boundsInRoot
        val likeBounds = likes.fetchSemanticsNode().boundsInRoot
        val followBounds = follows.fetchSemanticsNode().boundsInRoot
        assertEquals(noticeBounds.left, messageBounds.left, 1f)
        assertTrue(noticeBounds.bottom <= messageBounds.top)
        assertTrue(messageBounds.bottom <= likeBounds.top)
        assertEquals(likeBounds.top, followBounds.top, 1f)
        notices.assert(
            hasContentDescription(
                context.getString(R.string.unread_description, context.getString(R.string.notice_notifications), "10"),
            ),
        )
        likes.assert(
            hasContentDescription(
                context.getString(R.string.unread_description, context.getString(R.string.action_like), "107"),
            ),
        )
        follows.assert(hasContentDescription(context.getString(R.string.follow)))

        listOf(notices, likes, follows, messages).forEach { it.performClick() }
        compose.runOnIdle {
            assertEquals(listOf(NoticeType.NOTICES, NoticeType.LIKE, NoticeType.FOLLOW, NoticeType.MESSAGE), opened)
        }
    }

    @Test fun notificationTabsSupportSwipesClicksAndRestoreListPositions() {
        lateinit var pager: PagerState
        val lists = mutableMapOf<NoticeType, LazyListState>()
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            C001apkComposeTheme(materialYou = false) {
                val state = rememberPagerState { 3 }
                SideEffect { pager = state }
                Column(Modifier.fillMaxSize()) {
                    NotificationCategories(state)
                    NotificationPager(state, Modifier.weight(1f)) { category ->
                        val list = rememberLazyListState()
                        SideEffect { lists[category] = list }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().testTag("list-${category.name}"),
                            state = list,
                        ) {
                            items(60) { index ->
                                Text(
                                    "${category.name}-$index",
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        fun awaitPage(index: Int, type: NoticeType) {
            compose.waitUntil(5_000) { pager.currentPage == index && !pager.isScrollInProgress }
            compose.onNodeWithTag("list-${type.name}").assertIsDisplayed()
        }

        awaitPage(0, NoticeType.NOTIFICATION)
        compose.onNodeWithTag("list-NOTIFICATION").performScrollToIndex(25)
        compose.onNodeWithTag("list-NOTIFICATION").performTouchInput { swipeLeft() }
        awaitPage(1, NoticeType.AT)
        compose.onNodeWithText("@我的评论").performClick()
        awaitPage(2, NoticeType.COMMENT)
        compose.onNodeWithTag("list-COMMENT").performScrollToIndex(18)
        compose.onNodeWithTag("list-COMMENT").performTouchInput { swipeRight() }
        awaitPage(1, NoticeType.AT)
        compose.onNodeWithText("信息").performClick()
        awaitPage(0, NoticeType.NOTIFICATION)
        compose.runOnIdle { assertEquals(25, lists.getValue(NoticeType.NOTIFICATION).firstVisibleItemIndex) }
        compose.onNodeWithText("@我的评论").performClick()
        awaitPage(2, NoticeType.COMMENT)
        compose.runOnIdle { assertEquals(18, lists.getValue(NoticeType.COMMENT).firstVisibleItemIndex) }

        restoration.emulateSavedInstanceStateRestore()
        awaitPage(2, NoticeType.COMMENT)
        compose.runOnIdle { assertEquals(18, lists.getValue(NoticeType.COMMENT).firstVisibleItemIndex) }
        compose.onNodeWithText("信息").performClick()
        awaitPage(0, NoticeType.NOTIFICATION)
        compose.runOnIdle {
            assertEquals(25, lists.getValue(NoticeType.NOTIFICATION).firstVisibleItemIndex)
        }
    }
}
