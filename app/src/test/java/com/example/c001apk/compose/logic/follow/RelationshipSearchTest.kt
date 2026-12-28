package com.example.c001apk.compose.logic.follow

import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.ffflist.FFFListType
import com.example.c001apk.compose.ui.ffflist.relationshipListForTab
import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RelationshipSearchTest {
    private fun row(json: String) = Gson().fromJson(json, HomeFeedResponse.Data::class.java)
    private val both = row(
        """{"entityType":"contacts","id":"450","uid":"11","fuid":"22",
            "userInfo":{"uid":"11","username":"猫","userAvatar":"cat.png"},
            "fUserInfo":{"uid":"22","username":"Dog","displayUsername":"小狗","userAvatar":"dog.png"}}""",
    )
    private val direct = row("""{"entityType":"user","id":"460","uid":33,"username":"Alice"}""")

    @Test
    fun searchAppearsOnlyOnUserListsAndTheFirstFollowingTab() {
        assertEquals(RelationshipList.FOLLOWERS, relationshipListForTab(FFFListType.FAN.name, 0))
        assertEquals(RelationshipList.FOLLOWING, relationshipListForTab(FFFListType.USER_FOLLOW.name, 0))
        assertEquals(RelationshipList.FOLLOWING, relationshipListForTab(FFFListType.FOLLOW.name, 0))
        for (index in 1..3) assertNull(relationshipListForTab(FFFListType.FOLLOW.name, index))
        FFFListType.entries.filterNot { it in setOf(FFFListType.FAN, FFFListType.FOLLOW, FFFListType.USER_FOLLOW) }
            .forEach { assertNull(relationshipListForTab(it.name, 0)) }
    }

    @Test
    fun onlyTheSignedInOwnersFollowingListCanEditRemarks() {
        assertTrue(RelationshipList.FOLLOWING.canEditRemarks("11", "11"))
        assertFalse(RelationshipList.FOLLOWING.canEditRemarks("11", "22"))
        assertFalse(RelationshipList.FOLLOWING.canEditRemarks(null, null))
        assertFalse(RelationshipList.FOLLOWING.canEditRemarks("", ""))
        assertFalse(RelationshipList.FOLLOWERS.canEditRemarks("11", "11"))
        assertFalse(RelationshipList.LOCAL.canEditRemarks("11", "11"))
    }

    @Test
    fun followingAndFollowersResolveOppositeSidesOfTheSameRelationship() {
        val following = both.relationshipUser(RelationshipList.FOLLOWING, "11")
        val follower = both.relationshipUser(RelationshipList.FOLLOWERS, "22")
        assertEquals(RelationshipUser("22", "Dog", "dog.png", "小狗"), following)
        assertEquals(RelationshipUser("11", "猫", "cat.png"), follower)
        val regular = both.forRelationshipList(RelationshipList.FOLLOWING, "11")
        assertEquals("22", regular.uid)
        assertEquals("Dog", regular.userInfo?.username)
        assertEquals("450", regular.id)
        assertEquals("猫", both.forRelationshipList(RelationshipList.FOLLOWERS, "22").userInfo?.username)
        assertEquals("11", both.userInfo?.uid)
    }

    @Test
    fun supportsSingleNestedOrDirectUsersAndIgnoresCardsAndOwner() {
        val single = row("""{"entityType":"contacts","userInfo":{"uid":25,"username":"布丁"}}""")
        val missingUid = row("""{"entityType":"contacts","fuid":35,"fUserInfo":{"username":"布丁"}}""")
        assertEquals("25", single.relationshipUser(RelationshipList.FOLLOWING, "11")?.uid)
        assertEquals("35", missingUid.relationshipUser(RelationshipList.FOLLOWING, "11")?.uid)
        assertNull(single.relationshipUser(RelationshipList.FOLLOWING, "25"))
        assertEquals("33", direct.relationshipUser(RelationshipList.FOLLOWERS, "11")?.uid)
        assertNull(row("""{"entityType":"feed","uid":"123"}""").relationshipUser(RelationshipList.FOLLOWERS, "11"))
    }

    @Test
    fun queryMatchesDisplayNameUidAndCurrentRemarksWithoutReplacingThePublicName() {
        val user = requireNotNull(both.relationshipUser(RelationshipList.FOLLOWING, "11"))
        val remarks = mapOf("22" to "大学同学")
        for (query in listOf(" @dOG ", "狗", "22", "同学")) {
            assertTrue(user.matches(query.relationshipQuery(), remarks))
        }
        assertFalse(user.matches("同学", mapOf("11" to "大学同学")))
        assertEquals("Dog", user.name)
        assertEquals("", " @ ".relationshipQuery())
    }

    @Test
    fun laterPagesUseTheRawCursorAndRetryInPlaceWithoutLosingEarlierHits() = runBlocking {
        val calls = mutableListOf<Pair<Int, String?>>()
        val pages = ArrayDeque(listOf(
            LoadingState.Success(listOf(both)),
            LoadingState.Error("网络暂不可用"),
            LoadingState.Success(listOf(both, direct, row("""{"entityTemplate":"noMoreDataCard"}"""))),
        ))
        val pager = RelationshipPager(RelationshipList.FOLLOWING, "11") { page, last ->
            calls += page to last
            pages.removeFirst()
        }
        assertFalse(pager.next().complete)
        val failure = pager.next()
        assertEquals("网络暂不可用", failure.error)
        assertEquals(listOf("22"), failure.users.map { it.uid })
        val done = pager.next()
        assertTrue(done.complete)
        assertNull(done.error)
        assertEquals(listOf("22", "33"), done.users.map { it.uid })
        assertEquals("33", done.users.single { it.matches("ali", emptyMap()) }.uid)
        assertEquals(done, pager.next())
        assertEquals(listOf(1 to null, 2 to "450", 2 to "450"), calls)
    }

    @Test
    fun emptyOrRepeatedPagesTerminateEvenWithoutAnEndCard() = runBlocking {
        val empty = RelationshipPager(RelationshipList.FOLLOWERS, "11") { _, _ -> LoadingState.Empty }
        assertTrue(empty.next().complete)
        val repeated = RelationshipPager(RelationshipList.FOLLOWERS, "11") { _, _ ->
            LoadingState.Success(listOf(direct))
        }
        assertFalse(repeated.next().complete)
        assertTrue(repeated.next().complete)
        assertEquals(1, repeated.next().users.size)
    }
}
