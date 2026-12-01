package com.example.c001apk.compose.ui.search

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.component.*
import com.example.c001apk.compose.ui.component.MiuixDialogButton as TextButton
import com.example.c001apk.compose.ui.component.MiuixAlertDialog as AlertDialog
import com.example.c001apk.compose.ui.component.cards.SearchHistoryCard
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.NavRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Created by bggRGjQaUbCoE on 2024/6/6 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    onBackClick: () -> Unit,
    title: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
) {
    val viewModel = hiltViewModel<SearchViewModel>(key = title)
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle(initialValue = emptyList())
    var searchExpanded by rememberSaveable(title) { mutableStateOf(false) }
    var isInitialFocusPending by rememberSaveable(title) { mutableStateOf(true) }
    var showClearDialog by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val transition = LocalNavTransitionScope.current
    val isAutoFocusReady by remember(transition) {
        derivedStateOf {
            transition.role == NavRole.Incoming || transition.role == NavRole.Top
        }
    }
    val searchHint = if (!title.isNullOrEmpty()) stringResource(R.string.search_hint_in, title)
        else stringResource(R.string.search_all_hint)
    val searchTextStyle = MiuixTheme.textStyles.main

    fun dismissInput() {
        isInitialFocusPending = false
        searchExpanded = false
        focusManager.clearFocus()
        keyboardController?.hide()
    }
    fun onCheckSearch(keyword: String = query) {
        if (keyword.isNotBlank()) {
            onQueryChange(keyword)
            dismissInput()
            viewModel.saveHistory(keyword)
            onSearch(keyword)
        }
    }

    MiuixScaffold(
        topBar = {
            MiuixHeader(
                navigationIcon = { BackButton(onBackClick) },
                title = {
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
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberTopBarScrollState())
                .padding(padding).padding(horizontal = 12.dp),
        ) {
            if (searchHistory.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.search_history), Modifier.weight(1f).padding(start = 4.dp),
                        style = MiuixTheme.textStyles.title4.copy(fontWeight = FontWeight.SemiBold))
                    IconButton(onClick = { showClearDialog = true }) {
                        Text(stringResource(R.string.action_clear), color = MiuixTheme.colorScheme.primary,
                            style = MiuixTheme.textStyles.body2)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
                ) {
                    searchHistory.forEach { item ->
                        key(item.data) {
                            SearchHistoryCard(data = item.data,
                                onSearch = { onCheckSearch(item.data) },
                                onDelete = { viewModel.delete(item.data) })
                        }
                    }
                }
            }
        }
    }

    when {
        showClearDialog -> {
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
                    TextButton(
                        onClick = {
                            showClearDialog = false
                        },
                    ) {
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
}
