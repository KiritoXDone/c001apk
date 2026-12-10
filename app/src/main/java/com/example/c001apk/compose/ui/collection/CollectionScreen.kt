package com.example.c001apk.compose.ui.collection

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.component.pullToRefreshTexts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.constant.Constants.EMPTY_STRING
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.util.makeToast
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.FooterCard
import com.example.c001apk.compose.ui.component.ItemCard
import com.example.c001apk.compose.ui.contentfilter.rememberContentFilter
import com.example.c001apk.compose.ui.component.MiuixHeader as TopAppBar
import com.example.c001apk.compose.ui.component.MiuixScaffold as Scaffold
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.ui.component.TopBarScrollEffect
import com.example.c001apk.compose.util.DateUtils.fromToday
import com.example.c001apk.compose.util.ReportType
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Created by bggRGjQaUbCoE on 2024/6/21 */
@Composable
fun CollectionScreen(
    onBackClick: () -> Unit,
    id: String,
    onViewUser: (String) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onReport: (String, ReportType) -> Unit,
) {

    val viewModel =
        hiltViewModel<CollectionViewModel, CollectionViewModel.ViewModelFactory>(key = id) { factory
            ->
            factory.create(id = id)
        }
    val layoutDirection = LocalLayoutDirection.current
    val prefs = LocalUserPreferences.current
    val contentFilter = rememberContentFilter()
    val owner = (viewModel.collectionState as? LoadingState.Success)?.response?.uid
    val canRemove = prefs.isLogin && !owner.isNullOrBlank() && owner == prefs.uid
    val context = LocalContext.current
    LaunchedEffect(viewModel.toastText) {
        viewModel.toastText?.let { context.makeToast(it); viewModel.resetToastText() }
    }
    val lazyListState = rememberLazyListState()
    val shouldShowTitle by remember {
        derivedStateOf { lazyListState.firstVisibleItemIndex > 0 }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                windowInsets =
                    WindowInsets.systemBars.only(WindowInsetsSides.Start + WindowInsetsSides.Top),
                navigationIcon = {
                    BackButton {
                        onBackClick()
                    }
                },
                title = {
                    AnimatedContent(
                        shouldShowTitle,
                        label = EMPTY_STRING,
                    ) {
                        if (it) {
                            Text(text = viewModel.title)
                        } else {
                            Text(text = stringResource(R.string.collection_title))
                        }
                    }
                },
            )
        },
    ) { paddingValues ->
        top.yukonga.miuix.kmp.basic.PullToRefresh(
            refreshTexts = pullToRefreshTexts(),
            modifier =
                Modifier.padding(
                    top = paddingValues.calculateTopPadding(),
                    start = paddingValues.calculateLeftPadding(layoutDirection),
                ),
            isRefreshing =
                viewModel.isRefreshing ||
                    viewModel.collectionState is LoadingState.Loading ||
                    (viewModel.collectionState is LoadingState.Success &&
                        viewModel.loadingState is LoadingState.Loading),
            onRefresh = {
                viewModel.isPull = true
                viewModel.refresh()
            },
        ) {
            TopBarScrollEffect { lazyListState.animateScrollToItem(0) }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(bottom = 10.dp + paddingValues.calculateBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                state = lazyListState,
            ) {
                when (viewModel.collectionState) {
                    LoadingState.Loading -> Unit
                    LoadingState.Empty,
                    is LoadingState.Error -> {
                        item(key = "collectionState") {
                            Box(modifier = Modifier.fillParentMaxSize()) {
                                LoadingCard(
                                    modifier =
                                        Modifier.align(Alignment.Center)
                                            .padding(horizontal = 10.dp),
                                    state = viewModel.collectionState,
                                    onClick = viewModel::refresh,
                                )
                            }
                        }
                    }

                    is LoadingState.Success -> {
                        val response = (viewModel.collectionState as LoadingState.Success).response
                        item(key = "title") {
                            Text(
                                text = viewModel.title,
                                style =
                                    MiuixTheme.textStyles.title3.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 20.sp,
                                    ),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            )
                        }
                        item(key = "info") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CoilLoader(
                                        url = response.userAvatar,
                                        modifier =
                                            Modifier.size(30.dp).clip(CircleShape).clickable {
                                                onViewUser(response.uid.orEmpty())
                                            },
                                    )
                                    Text(
                                        text = response.username.orEmpty(),
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        style =
                                            MiuixTheme.textStyles.body1.copy(
                                                fontSize = 16.sp,
                                            ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(start = 10.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.stat_updated_at, fromToday(response.lastupdate ?: 0)),
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        style = MiuixTheme.textStyles.body1,
                                        modifier = Modifier.weight(1f).padding(start = 10.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = stringResource(R.string.stat_followed_by, response.followNum.toString()),
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        style = MiuixTheme.textStyles.body1,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                response.description?.let {
                                    Text(
                                        text = it,
                                        style = MiuixTheme.textStyles.headline2,
                                        modifier = Modifier.padding(top = 10.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (viewModel.collectionState is LoadingState.Success) {

                    ItemCard(
                        onRemoveFromCollection = if (canRemove) viewModel.removals::removeFeed else null,
                        removingFromCollection = viewModel.removals.pending,
                        loadingState = viewModel.loadingState,
                        loadMore = viewModel::loadMore,
                        isEnd = viewModel.stopAutomaticLoading,
                        contentFilter = contentFilter,
                        onViewUser = onViewUser,
                        onViewFeed = onViewFeed,
                        onOpenLink = onOpenLink,
                        onCopyText = onCopyText,
                        onReport = onReport,
                        onLike = viewModel::onLike,
                        onDelete = { id, deleteType, _ ->
                            viewModel.onDelete(id, deleteType)
                        },
                        onBlockUser = { uid, _ ->
                            viewModel.onBlockUser(uid)
                        },
                    )

                    FooterCard(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        footerState = viewModel.footerState,
                        loadMore = viewModel::loadMore,
                    )
                }
            }
        }
    }
}
