package com.example.c001apk.compose.ui.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.StringEntity
import com.example.c001apk.compose.ui.component.MiuixAlertDialog as AlertDialog
import com.example.c001apk.compose.ui.component.MiuixDialogButton as TextButton
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.MiuixScaffold
import com.example.c001apk.compose.ui.component.MiuixSearchCircleButton
import com.example.c001apk.compose.ui.component.MiuixSearchField
import com.example.c001apk.compose.ui.component.MiuixSearchTopBar
import com.example.c001apk.compose.ui.component.TopBarScrollEffect
import com.example.c001apk.compose.ui.component.cards.SearchHistoryCard
import com.example.c001apk.compose.ui.component.rememberHapticClick
import com.example.c001apk.compose.ui.theme.cardBg
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.NavRole
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.SinkFeedback
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private const val DEFAULT_VISIBLE_HISTORY_COUNT = 12
private const val MAX_MATCHING_HISTORY_COUNT = 6

/** Created by bggRGjQaUbCoE on 2024/6/6 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    onBackClick: () -> Unit,
    title: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String, Int) -> Unit,
    pageType: String? = null,
) {
    val viewModel = hiltViewModel<SearchViewModel>(key = title)
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle(initialValue = emptyList())
    var searchExpanded by rememberSaveable(title) { mutableStateOf(false) }
    var isInitialFocusPending by rememberSaveable(title) { mutableStateOf(true) }
    var isHistoryExpanded by rememberSaveable(title) { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val layoutDirection = LocalLayoutDirection.current
    val topBarScrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    TopBarScrollEffect { listState.animateScrollToItem(0) }
    val transition = LocalNavTransitionScope.current
    val isAutoFocusReady by remember(transition) {
        derivedStateOf {
            transition.role == NavRole.Incoming || transition.role == NavRole.Top
        }
    }
    val searchHint = if (!title.isNullOrEmpty()) stringResource(R.string.search_hint_in, title)
    else stringResource(R.string.search_all_hint)
    val searchTextStyle = MiuixTheme.textStyles.main
    val trimmedQuery = query.trim()
    val matchingHistory = remember(searchHistory, trimmedQuery) {
        if (trimmedQuery.isEmpty()) emptyList()
        else searchHistory.filter { it.data.contains(trimmedQuery, ignoreCase = true) }
            .take(MAX_MATCHING_HISTORY_COUNT)
    }

    fun dismissInput() {
        isInitialFocusPending = false
        searchExpanded = false
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    fun onCheckSearch(keyword: String = query, initialTab: Int = 0) {
        if (keyword.isNotBlank()) {
            onQueryChange(keyword)
            dismissInput()
            viewModel.saveHistory(keyword)
            onSearch(keyword, initialTab)
        }
    }

    MiuixScaffold(
        topBar = {
            MiuixSearchTopBar(
                title = stringResource(R.string.search_hint),
                scrollBehavior = topBarScrollBehavior,
                trailingAction = {
                    MiuixSearchCircleButton(
                        onClick = {
                            dismissInput()
                            onBackClick()
                        },
                    ) {
                        Icon(
                            imageVector = MiuixIconVectors.close1,
                            contentDescription = stringResource(R.string.action_close),
                            modifier = Modifier.size(20.dp),
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                },
            ) {
                MiuixSearchField(
                    query = query,
                    onQueryChange = onQueryChange,
                    onSearch = { onCheckSearch(it) },
                    expanded = searchExpanded,
                    onExpandedChange = {
                        searchExpanded = it
                        if (it) isInitialFocusPending = false
                    },
                    shouldAutoFocus = isInitialFocusPending,
                    isAutoFocusReady = isAutoFocusReady,
                    minimumAutoFocusState = Lifecycle.State.STARTED,
                    textStyle = searchTextStyle,
                    label = searchHint,
                    modifier = Modifier.fillMaxWidth().testTag("search_input")
                        .semantics { contentDescription = searchHint },
                )
            }
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .scrollEndHaptic()
                .nestedScroll(topBarScrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                start = padding.calculateLeftPadding(layoutDirection),
                end = padding.calculateRightPadding(layoutDirection),
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!title.isNullOrEmpty()) {
                item(key = "scope_line") {
                    SearchScopeLine(pageType = pageType, title = title)
                }
            }

            item(key = "search_body") {
                AnimatedContent(
                    targetState = trimmedQuery.isNotEmpty(),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "searchBodyMode",
                ) { isTyping ->
                    if (isTyping) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            DirectSearchCard(
                                query = trimmedQuery,
                                scopeTitle = title,
                                isGlobal = pageType.isNullOrEmpty(),
                                onSearch = { tabIndex -> onCheckSearch(trimmedQuery, tabIndex) },
                            )
                            if (matchingHistory.isNotEmpty()) {
                                MatchingHistorySection(
                                    items = matchingHistory,
                                    onSearch = { onCheckSearch(it) },
                                    onFill = { keyword ->
                                        onQueryChange(keyword)
                                        searchExpanded = true
                                    },
                                )
                            }
                        }
                    } else {
                        if (searchHistory.isNotEmpty()) {
                            SearchHistorySection(
                                items = searchHistory,
                                isExpanded = isHistoryExpanded,
                                onToggleExpand = { isHistoryExpanded = !isHistoryExpanded },
                                onRequestClear = { showClearDialog = true },
                                onSearch = { onCheckSearch(it) },
                                onDelete = viewModel::delete,
                            )
                        } else {
                            SearchEmptyHint(pageType = pageType)
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        viewModel.clearAll()
                    },
                    destructive = true,
                ) {
                    Text(stringResource(R.string.action_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            title = {
                Text(
                    text = stringResource(id = R.string.search_clear_history_confirm),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            },
        )
    }
}

@Composable
private fun SearchScopeLine(
    pageType: String?,
    title: String,
) {
    val meta = remember(pageType) { resolveSearchScopeMeta(pageType) }
    val subtitle = searchScopeSubtitle(pageType, title)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = meta.icon(),
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Text(
            text = subtitle,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DirectSearchCard(
    query: String,
    scopeTitle: String?,
    isGlobal: Boolean,
    onSearch: (Int) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val submitLabel = if (!scopeTitle.isNullOrEmpty()) {
        stringResource(R.string.search_submit_in_scope, scopeTitle, query)
    } else {
        stringResource(R.string.search_submit_query, query)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 4.dp)
            .squircleSurface(cardBg(), 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(role = Role.Button, onClick = rememberHapticClick { onSearch(0) })
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = MiuixIconVectors.search,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = colors.onSurfaceVariantSummary,
            )
            Text(
                text = submitLabel,
                style = MiuixTheme.textStyles.body1.copy(fontWeight = FontWeight.Medium),
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = MiuixIconVectors.chevronForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = colors.onSurfaceVariantSummary,
            )
        }
        if (isGlobal) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = colors.dividerLine,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchType.entries.forEachIndexed { index, type ->
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 40.dp)
                            .clickable(
                                interactionSource = null,
                                indication = SinkFeedback(),
                                role = Role.Button,
                                onClick = rememberHapticClick { onSearch(index) },
                            )
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(searchTypeTitleRes(type)),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurfaceVariantSummary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchingHistorySection(
    items: List<StringEntity>,
    onSearch: (String) -> Unit,
    onFill: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.search_matching_history),
            style = MiuixTheme.textStyles.title4.copy(fontWeight = FontWeight.SemiBold),
            color = colors.onSurface,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .squircleSurface(cardBg(), 16.dp),
        ) {
            items.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = colors.dividerLine,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button) { onSearch(item.data) }
                        .padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = MiuixIconVectors.recent,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = colors.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = item.data,
                        style = MiuixTheme.textStyles.body1,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .squircleClip(10.dp)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.search_fill_query),
                            ) { onFill(item.data) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MiuixIconVectors.edit,
                            contentDescription = stringResource(R.string.search_fill_query),
                            modifier = Modifier.size(16.dp),
                            tint = colors.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchHistorySection(
    items: List<StringEntity>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onRequestClear: () -> Unit,
    onSearch: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val canCollapse = items.size > DEFAULT_VISIBLE_HISTORY_COUNT
    val visibleItems = if (canCollapse && !isExpanded) items.take(DEFAULT_VISIBLE_HISTORY_COUNT) else items

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.search_history),
                style = MiuixTheme.textStyles.title4.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clickable(
                        interactionSource = null,
                        indication = SinkFeedback(),
                        role = Role.Button,
                        onClick = onRequestClear,
                    )
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.action_clear),
                    style = MiuixTheme.textStyles.body1.copy(fontWeight = FontWeight.Medium),
                    color = colors.primary,
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        ) {
            visibleItems.forEach { item ->
                key(item.data) {
                    SearchHistoryCard(
                        data = item.data,
                        onSearch = { onSearch(item.data) },
                        onDelete = { onDelete(item.data) },
                    )
                }
            }
            if (canCollapse) {
                Box(
                    modifier = Modifier
                        .squircleClip(14.dp)
                        .background(colors.surfaceContainerHigh)
                        .clickable(role = Role.Button, onClick = onToggleExpand)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(
                            if (isExpanded) R.string.action_collapse else R.string.search_history_expand,
                        ),
                        style = MiuixTheme.textStyles.body1.copy(fontWeight = FontWeight.Medium),
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchEmptyHint(pageType: String?) {
    val meta = remember(pageType) { resolveSearchScopeMeta(pageType) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(meta.hintRes),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
        )
    }
}
