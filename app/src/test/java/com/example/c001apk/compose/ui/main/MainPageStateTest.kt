package com.example.c001apk.compose.ui.main

import com.example.c001apk.compose.logic.model.MainNavigationOrder
import org.junit.Assert.*
import org.junit.Test

class MainPageStateTest {
    @Test
    fun onlyTheFirstHomeTabAndFollowingAllowSectionSwipes() {
        val state = MainPageState()
        assertFalse(state.canSwipeBetweenFeeds)
        state.onHomeTabSettled(0)
        assertTrue(state.canSwipeBetweenFeeds)
        state.onHomeTabSettled(1)
        assertFalse(state.canSwipeBetweenFeeds)

        state.select(MainNavigationOrder.FOLLOW)
        assertTrue(state.canSwipeBetweenFeeds)
        state.select(MainNavigationOrder.HOME)
        assertFalse(state.canSwipeBetweenFeeds)
        state.select(MainNavigationOrder.PROFILE)
        state.onHomeTabSettled(0)
        assertFalse(state.canSwipeBetweenFeeds)
    }

    @Test
    fun reselectingHomeAndFollowRequestsOnlyTheirOwnRefresh() {
        val state = MainPageState()
        state.select(0)
        assertTrue(state.homeRefreshing)
        assertFalse(state.followRefreshing)
        state.homeRefreshing = false

        state.select(1)
        assertFalse(state.followRefreshing)
        state.select(1)
        assertTrue(state.followRefreshing)
        assertFalse(state.homeRefreshing)
    }

    @Test
    fun selectionAndBackDoNotRequestUnrelatedRefreshes() {
        val state = MainPageState(2)
        state.select(2)
        state.selectedIndex = 0
        assertEquals(0, state.selectedIndex)
        assertFalse(state.homeRefreshing)
        assertFalse(state.followRefreshing)
    }
}
