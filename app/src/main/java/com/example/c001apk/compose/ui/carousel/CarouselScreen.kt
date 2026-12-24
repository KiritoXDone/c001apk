package com.example.c001apk.compose.ui.carousel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.model.TopicBean
import com.example.c001apk.compose.logic.model.productCatalogContent
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.CategoryFeedPager
import com.example.c001apk.compose.ui.component.CommonScreen
import com.example.c001apk.compose.ui.component.MiuixHeader as TopAppBar
import com.example.c001apk.compose.ui.component.MiuixScaffold as Scaffold
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.util.ReportType
import com.example.c001apk.compose.util.makeToast
import top.yukonga.miuix.kmp.basic.Text

/** Created by bggRGjQaUbCoE on 2024/6/11 */
@Composable
fun CarouselScreen(
    onBackClick: () -> Unit,
    url: String,
    title: String,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onReport: (String, ReportType) -> Unit,
) {

    val viewModel =
        hiltViewModel<CarouselViewModel, CarouselViewModel.ViewModelFactory>(key = url + title) {
            factory ->
            factory.create(isInit = true, url = url, title = title)
        }

    val loadingState = viewModel.loadingState
    val tabList =
        remember(loadingState) {
            (loadingState as? LoadingState.Success<List<HomeFeedResponse.Data>>)
                ?.response
                ?.find { it.entityTemplate == "iconTabLinkGridCard" }
                ?.entities
                ?.map { TopicBean(it.url.orEmpty(), it.title.orEmpty()) }
                .orEmpty()
        }

    val context = LocalContext.current
    val toastText = viewModel.toastText
    LaunchedEffect(toastText) {
        toastText?.let {
            viewModel.resetToastText()
            context.makeToast(it)
        }
    }

    val topBar: @Composable () -> Unit = {
        TopAppBar(
            navigationIcon = { BackButton(onBackClick) },
            title = {
                Text(
                    text = viewModel.pageTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
        )
    }
    if (tabList.isNotEmpty()) {
        CategoryFeedPager(
            tabs = remember(tabList) { tabList.map { it.title } },
            topBar = topBar,
        ) { index, padding, refreshState, resetRefreshState ->
            val tab = tabList[index]
            CarouselContentScreen(
                url = tab.url,
                title = tab.title,
                paddingValues = padding,
                refreshState = refreshState,
                resetRefreshState = resetRefreshState,
                onViewUser = onViewUser,
                onViewFeed = onViewFeed,
                onOpenLink = onOpenLink,
                onCopyText = onCopyText,
                onReport = onReport,
            )
        }
        return
    }

    Scaffold(modifier = Modifier.fillMaxSize(), topBar = topBar) { paddingValues ->
        if (!viewModel.catalogHeader.isEmpty) {
            val catalogDisplayState = remember(loadingState) { productCatalogContent(loadingState) }
            CommonScreen(
                viewModel = viewModel,
                refreshState = null,
                resetRefreshState = {},
                paddingValues = paddingValues,
                needTopPadding = true,
                displayState = catalogDisplayState,
                listHeader = {
                    ProductCatalogHeader(viewModel.catalogHeader, onOpenLink, viewModel::selectCatalogSort)
                },
                onViewUser = onViewUser,
                onViewFeed = onViewFeed,
                onOpenLink = onOpenLink,
                onCopyText = onCopyText,
                onReport = onReport,
            )
        } else when (loadingState) {
            LoadingState.Loading,
            LoadingState.Empty,
            is LoadingState.Error -> {
                Box(Modifier.fillMaxSize().padding(paddingValues)) {
                    LoadingCard(
                        modifier = Modifier.align(Alignment.Center).padding(horizontal = 10.dp),
                        state = loadingState,
                        onClick =
                            if (loadingState is LoadingState.Loading) null
                            else viewModel::loadMore,
                    )
                }
            }
            is LoadingState.Success -> {
                CommonScreen(
                    viewModel = viewModel,
                    refreshState = null,
                    resetRefreshState = {},
                    paddingValues = paddingValues,
                    needTopPadding = true,
                    onViewUser = onViewUser,
                    onViewFeed = onViewFeed,
                    onOpenLink = onOpenLink,
                    onCopyText = onCopyText,
                    onReport = onReport,
                )
            }
        }
    }
}
