package com.example.c001apk.compose.ui.home.topic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.model.TopicBean
import com.example.c001apk.compose.logic.model.productCategories
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.carousel.CarouselContentScreen
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.ui.component.TopBarScrollPage
import com.example.c001apk.compose.ui.home.TabType
import com.example.c001apk.compose.ui.theme.cardBg
import kotlinx.coroutines.launch

/** Created by bggRGjQaUbCoE on 2024/6/11 */
@Composable
fun HomeTopicScreen(
    paddingValues: PaddingValues = PaddingValues(),
    type: TabType,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
) {

    val viewModel =
        hiltViewModel<HomeTopicViewModel, HomeTopicViewModel.ViewModelFactory>(key = type.name) {
            factory ->
            factory.create(
                url =
                    when (type) {
                        TabType.TOPIC -> "/v6/page/dataList?url=V11_VERTICAL_TOPIC&title=话题&page=1"
                        TabType.PRODUCT -> "/v6/product/categoryList"
                        else -> throw IllegalArgumentException("invalid type: $type")
                    },
            )
        }
    val scope = rememberCoroutineScope()
    val currentIndex =
        when (type) {
            TabType.TOPIC -> 1
            TabType.PRODUCT -> 0
            else -> throw IllegalArgumentException("invalid type: $type")
        }
    val listState = rememberLazyListState()
    var pageState: PagerState
    var tabList: List<TopicBean>?

    Box(modifier = Modifier.fillMaxSize()) {
        when (viewModel.loadingState) {
            LoadingState.Loading,
            LoadingState.Empty,
            is LoadingState.Error -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    LoadingCard(
                        modifier = Modifier.align(Alignment.Center).padding(horizontal = 10.dp),
                        state = viewModel.loadingState,
                        onClick =
                            if (viewModel.loadingState is LoadingState.Loading) null
                            else viewModel::loadMore,
                    )
                }
            }

            is LoadingState.Success -> {
                if (type == TabType.PRODUCT) {
                    ProductCategoryScreen(
                        categories = productCategories(
                            (viewModel.loadingState as LoadingState.Success).response,
                        ),
                        paddingValues = paddingValues,
                        onViewUser = onViewUser,
                        onViewFeed = onViewFeed,
                        onOpenLink = onOpenLink,
                        onCopyText = onCopyText,
                    )
                    return@Box
                }

                tabList =
                    (viewModel.loadingState as LoadingState.Success<List<HomeFeedResponse.Data>>)
                        .response
                        .getOrNull(0)
                        ?.entities
                        ?.map {
                            TopicBean(it.url.orEmpty(), it.title.orEmpty())
                        }

                tabList?.let {
                    pageState =
                        rememberPagerState(
                            initialPage = currentIndex,
                            pageCount = {
                                it.size
                            },
                        )

                    Row(
                        modifier = Modifier.fillMaxSize().background(cardBg()),
                    ) {
                        CategorySidebar(
                            state = listState,
                            paddingValues = paddingValues,
                            modifier = Modifier.weight(0.22f),
                        ) {
                            itemsIndexed(it, key = { _, item -> item.title }) { index, item ->
                                CategorySidebarItem(
                                    title = item.title,
                                    isSelected = index == pageState.currentPage,
                                ) {
                                    scope.launch { pageState.scrollToPage(index) }
                                }
                            }
                        }

                        VerticalPager(
                            state = pageState,
                            modifier = Modifier.fillMaxHeight().weight(0.78f),
                            userScrollEnabled = false,
                        ) { index ->
                            TopBarScrollPage(pageState.currentPage == index) {
                                CarouselContentScreen(
                                    url = it[index].url,
                                    title = it[index].title,
                                    paddingValues = paddingValues,
                                    refreshState = null,
                                    resetRefreshState = {},
                                    onViewUser = onViewUser,
                                    onViewFeed = onViewFeed,
                                    onOpenLink = onOpenLink,
                                    onCopyText = onCopyText,
                                    isHomeFeed = true,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
