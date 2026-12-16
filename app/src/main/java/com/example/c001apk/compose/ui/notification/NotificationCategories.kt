package com.example.c001apk.compose.ui.notification

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.component.MiuixPagerTabRow
import com.example.c001apk.compose.ui.component.TopBarScrollPage

@Composable
internal fun NotificationCategories(
    pagerState: PagerState,
) {
    val counts = noticeBadgeCounts
    MiuixPagerTabRow(
        tabs = notificationCategories.map { category ->
            stringResource(
                when (category) {
                    NoticeType.LIKE -> R.string.action_like
                    NoticeType.FOLLOW -> R.string.follow
                    else -> category.titleRes
                },
            )
        },
        pagerState = pagerState,
        unreadCounts = notificationCategories.map { counts.getValue(it) },
    )
}

@Composable
internal fun NotificationPager(
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    content: @Composable (NoticeType) -> Unit,
) {
    val pageStates = rememberSaveableStateHolder()
    HorizontalPager(
        state = pagerState,
        modifier = modifier.fillMaxSize(),
        key = { notificationCategories[it].name },
    ) { index ->
        val category = notificationCategories[index]
        pageStates.SaveableStateProvider(category.name) {
            TopBarScrollPage(pagerState.currentPage == index) {
                content(category)
            }
        }
    }
}
