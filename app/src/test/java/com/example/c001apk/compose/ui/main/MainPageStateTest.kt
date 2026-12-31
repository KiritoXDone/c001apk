package com.example.c001apk.compose.ui.main

import com.example.c001apk.compose.logic.model.MainNavigationOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainPageStateTest {
    @Test
    fun homeBoundariesAndSectionOrderGateSwipeDirections() {
        val defaultOrder = listOf(MainNavigationOrder.HOME, MainNavigationOrder.FOLLOW, MainNavigationOrder.PROFILE)
        val homeMiddle = listOf(MainNavigationOrder.FOLLOW, MainNavigationOrder.HOME, MainNavigationOrder.PROFILE)
        val homeLast = listOf(MainNavigationOrder.PROFILE, MainNavigationOrder.FOLLOW, MainNavigationOrder.HOME)

        val state = MainPageState()
        assertFalse(state.canSwipeBetweenSections(defaultOrder))
        assertFalse(state.canSwipeBetweenSections(homeMiddle))

        // 首页停在首个分类时仅允许向左滑到前一项。
        state.onHomeTabSettled(index = 0, count = 3)
        assertFalse(state.canSwipeToPrevious(defaultOrder))
        assertFalse(state.canSwipeToNext(defaultOrder))
        assertTrue(state.canSwipeToPrevious(homeMiddle))
        assertFalse(state.canSwipeToNext(homeMiddle))
        assertTrue(state.canSwipeToPrevious(homeLast))
        assertFalse(state.canSwipeToNext(homeLast))

        // 中间分类两个方向都留给首页内部分页。
        state.onHomeTabSettled(index = 1, count = 3)
        assertFalse(state.canSwipeBetweenSections(defaultOrder))
        assertFalse(state.canSwipeBetweenSections(homeMiddle))
        assertFalse(state.canSwipeBetweenSections(homeLast))

        // 末尾分类允许向右滑到后一项。
        state.onHomeTabSettled(index = 2, count = 3)
        assertFalse(state.canSwipeToPrevious(defaultOrder))
        assertTrue(state.canSwipeToNext(defaultOrder))
        assertFalse(state.canSwipeToPrevious(homeMiddle))
        assertTrue(state.canSwipeToNext(homeMiddle))
        assertFalse(state.canSwipeToPrevious(homeLast))
        assertFalse(state.canSwipeToNext(homeLast))

        // 单分类主页左右两侧均可直接切页。
        state.onHomeTabSettled(index = 0, count = 1)
        assertTrue(state.canSwipeToNext(defaultOrder))
        assertTrue(state.canSwipeToPrevious(homeMiddle))
        assertTrue(state.canSwipeToNext(homeMiddle))
        assertTrue(state.canSwipeToPrevious(homeLast))

        // 关注与我的按底栏顺序在有相邻项的方向开放横滑。
        state.select(MainNavigationOrder.FOLLOW)
        assertTrue(state.canSwipeToPrevious(defaultOrder))
        assertTrue(state.canSwipeToNext(defaultOrder))
        assertFalse(state.canSwipeToPrevious(homeMiddle))
        assertTrue(state.canSwipeToNext(homeMiddle))

        state.select(MainNavigationOrder.PROFILE)
        assertTrue(state.canSwipeToPrevious(defaultOrder))
        assertFalse(state.canSwipeToNext(defaultOrder))
        assertFalse(state.canSwipeToPrevious(homeLast))
        assertTrue(state.canSwipeToNext(homeLast))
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
