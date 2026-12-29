package com.example.c001apk.compose.ui.home.topic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import com.example.c001apk.compose.logic.model.ProductCategory
import com.example.c001apk.compose.logic.model.TopicBean
import com.example.c001apk.compose.ui.carousel.CarouselContentScreen
import com.example.c001apk.compose.ui.component.ProductCatalogImages
import com.example.c001apk.compose.ui.theme.cardBg

@Composable
internal fun ProductCategoryScreen(
    categories: List<ProductCategory>,
    paddingValues: PaddingValues,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
) {
    ProductCategoryLayout(categories, paddingValues) { page ->
        CarouselContentScreen(
            url = page.url,
            title = page.title,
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

@Composable
internal fun ProductCategoryLayout(
    categories: List<ProductCategory>,
    paddingValues: PaddingValues = PaddingValues(),
    content: @Composable (TopicBean) -> Unit,
) {
    var parentUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var childUrl by rememberSaveable { mutableStateOf<String?>(null) }
    val parent = categories.firstOrNull { it.page.url == parentUrl } ?: categories.firstOrNull()
        ?: return
    val target = parent.children.firstOrNull { it.url == childUrl } ?: parent.page
    val listState = rememberLazyListState()
    val contentState = rememberSaveableStateHolder()

    Row(Modifier.fillMaxSize().background(cardBg())) {
        CategorySidebar(
            state = listState,
            modifier = Modifier.weight(0.22f),
            paddingValues = paddingValues,
        ) {
            categories.forEach { category ->
                val expanded = category.page.url == parent.page.url
                item(key = category.page.url) {
                    CategorySidebarItem(
                        title = category.page.title,
                        isSelected = target.url == category.page.url,
                        isExpanded = expanded,
                    ) {
                        parentUrl = category.page.url
                        childUrl = null
                    }
                }
                if (expanded) {
                    category.children.forEach { child ->
                        item(key = category.page.url + ":" + child.url) {
                            CategorySidebarItem(
                                title = child.title,
                                isSelected = target.url == child.url,
                                isChild = true,
                            ) {
                                childUrl = child.url
                            }
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxHeight().weight(0.78f)) {
            contentState.SaveableStateProvider(target.url) {
                ProductCatalogImages { content(target) }
            }
        }
    }
}
