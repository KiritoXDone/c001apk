package com.example.c001apk.compose.ui.dyh

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.CategoryFeedPager
import com.example.c001apk.compose.ui.component.MiuixTopBar
import com.example.c001apk.compose.util.ReportType

/** Created by bggRGjQaUbCoE on 2024/6/12 */
@Composable
fun DyhScreen(
    onBackClick: () -> Unit,
    id: String,
    title: String,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onReport: (String, ReportType) -> Unit,
) {

    val tabList = listOf(R.string.label_featured, R.string.label_square).map { stringResource(it) }
    val typeList = listOf("all", "square")
    CategoryFeedPager(
        tabs = tabList,
        topBar = {
            MiuixTopBar(
                title = title,
                navigationIcon = { BackButton(onBackClick) },
            )
        },
    ) { index, padding, refreshState, resetRefreshState ->
        DyhContentScreen(
            id = id,
            type = typeList[index],
            refreshState = refreshState,
            resetRefreshState = resetRefreshState,
            paddingValues = padding,
            onViewUser = onViewUser,
            onViewFeed = onViewFeed,
            onOpenLink = onOpenLink,
            onCopyText = onCopyText,
            onReport = onReport,
        )
    }
}
