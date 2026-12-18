package com.example.c001apk.compose.ui.topic

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.CommonScreen
import com.example.c001apk.compose.util.ReportType
import com.example.c001apk.compose.util.makeToast

/** Created by bggRGjQaUbCoE on 2024/6/9 */
@Composable
fun TopicContentScreen(
    refreshState: Boolean,
    resetRefreshState: () -> Unit,
    entityType: String,
    id: String?,
    url: String,
    title: String,
    tabKey: String = "$url:$title",
    productTitle: String,
    productLogo: String?,
    productConfigRows: List<HomeFeedResponse.ProductConfig>,
    productSheetTopPadding: Dp,
    paddingValues: PaddingValues,
    listModifier: Modifier,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onReport: (String, ReportType) -> Unit,
) {

    val prefs = LocalUserPreferences.current
    val sortOptions = remember(url) { topicSortOptions(url) }
    val sortable = sortOptions.isNotEmpty()
    val isDiscussionSort = remember(sortOptions) { isDiscussionSortOptions(sortOptions) }
    val defaultSort = remember(sortOptions, isDiscussionSort, prefs.topicSortType) {
        if (isDiscussionSort) {
            parseDiscussionSortType(prefs.topicSortType)
        } else {
            sortOptions.firstOrNull()?.value ?: ProductSortType.REPLY
        }
    }
    var savedSortType by rememberSaveable(entityType, id, tabKey) {
        mutableStateOf(defaultSort)
    }
    val sortType = if (sortOptions.any { it.value == savedSortType }) savedSortType else defaultSort
    val requestUrl = remember(url, sortType, sortable) {
        if (sortable) sortedTopicUrl(url, sortType) else url
    }

    val viewModel =
        hiltViewModel<TopicContentViewModel, TopicContentViewModel.ViewModelFactory>(
            key = "$entityType:${id.orEmpty()}:$tabKey",
        ) { factory ->
            factory.create(requestUrl, title, sortType)
        }

    val comparisonSelections by viewModel.productComparisonSelections.collectAsStateWithLifecycle()
    val selectedComparisonIds = comparisonSelections.mapNotNullTo(linkedSetOf()) { it.config.id }

    if (sortable) {
        LaunchedEffect(sortType, requestUrl) {
            viewModel.changeSort(sortType, requestUrl, title)
        }
    }

    key(if (sortable) sortType else null) {
        CommonScreen(
            viewModel = viewModel,
            refreshState = refreshState,
            resetRefreshState = resetRefreshState,
            paddingValues = paddingValues,
            listTopSpacing = if (sortable) 4.dp else 12.dp,
            listHeader =
                if (sortable) {
                    {
                        TopicSortOptions(sortOptions, sortType) { selected ->
                            savedSortType = selected
                            if (isDiscussionSort) {
                                viewModel.rememberDiscussionSort(selected)
                            }
                        }
                    }
                } else null,
            listModifier = listModifier,
            onViewUser = onViewUser,
            onViewFeed = onViewFeed,
            onOpenLink = onOpenLink,
            onCopyText = onCopyText,
            onReport = onReport,
            productConfigRows = productConfigRows,
            selectedProductConfigIds = selectedComparisonIds,
            onViewProductConfig = viewModel::showProductConfig,
            onToggleProductConfigComparison = {
                viewModel.toggleGlobalProductComparison(it, productTitle, productLogo)
            },
            onShowProductConfigComparison = {
                viewModel.showCurrentProductConfigComparison(
                    productConfigRows,
                    productTitle,
                    productLogo,
                )
            },
            onShowGlobalProductComparison = viewModel::showGlobalProductComparison,
            onToggleProductEntityComparison = { viewModel.toggleGlobalProductComparison(it) },
        )
    }

    ProductConfigSheet(
        state = viewModel.productConfigSheetState,
        topPadding = productSheetTopPadding,
        onDismiss = viewModel::dismissProductConfigSheet,
        onRemoveComparison = viewModel::removeGlobalProductComparison,
    )

    val context = LocalContext.current
    viewModel.toastText?.let {
        viewModel.resetToastText()
        context.makeToast(it)
    }
}
