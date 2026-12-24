package com.example.c001apk.compose.ui.home.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.isVisible
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.c001apk.compose.ui.component.AdaptiveCardColumn
import com.example.c001apk.compose.ui.component.categoryTabScroll
import com.example.c001apk.compose.ui.component.pullToRefreshTexts
import com.example.c001apk.compose.util.longVersionCodeCompat

/** Created by bggRGjQaUbCoE on 2024/6/9 */
@Composable
fun AppListScreen(
    paddingValues: androidx.compose.foundation.layout.PaddingValues =
        androidx.compose.foundation.layout.PaddingValues(),
    refreshState: Boolean,
    resetRefreshState: () -> Unit,
    onViewApp: (String) -> Unit,
) {

    val viewModel = hiltViewModel<AppListViewModel>()
    val context = LocalContext.current
    val view = LocalView.current
    val lazyListState = rememberLazyStaggeredGridState()
    val apps = viewModel.appList
    val sortedApps = remember(apps) {
        apps.sortedByDescending { it.packageInfo.lastUpdateTime }
    }

    LaunchedEffect(refreshState) {
        if (refreshState) {
            resetRefreshState()
            if (view.isVisible) {
                viewModel.refresh()
                lazyListState.scrollToItem(0)
            }
        }
    }

    top.yukonga.miuix.kmp.basic.PullToRefresh(
        modifier = Modifier.fillMaxSize(),
        isRefreshing = viewModel.isRefreshing,
        onRefresh = viewModel::refresh,
        contentPadding = paddingValues,
        refreshTexts = pullToRefreshTexts(),
    ) {
        AdaptiveCardColumn(
            modifier = Modifier.fillMaxSize().categoryTabScroll(lazyListState),
            state = lazyListState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding =
                androidx.compose.foundation.layout.PaddingValues(
                    top = paddingValues.calculateTopPadding() + 8.dp,
                    bottom = paddingValues.calculateBottomPadding() + 24.dp,
                ),
        ) {
            items(
                items = sortedApps,
                key = { it.packageInfo.packageName },
                contentType = { "app" },
            ) {
                val iconRequest =
                    remember(context, it.packageInfo) {
                        ImageRequest.Builder(context)
                            .data(it.packageInfo)
                            .crossfade(true)
                            .build()
                    }
                top.yukonga.miuix.kmp.basic.Card(
                    Modifier.padding(horizontal = 12.dp),
                ) {
                    top.yukonga.miuix.kmp.basic.BasicComponent(
                        title = it.label,
                        summary =
                            "${it.packageInfo.packageName}\n${it.packageInfo.versionName}(${it.packageInfo.longVersionCodeCompat})",
                        onClick = { onViewApp(it.packageInfo.packageName) },
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        startAction = {
                            AsyncImage(
                                model = iconRequest,
                                contentDescription = null,
                                modifier = Modifier.width(44.dp).height(44.dp),
                            )
                        },
                    )
                }
            }
        }
    }
}
