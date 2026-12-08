package com.example.c001apk.compose.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.component.MiuixSearchFieldDefaults
import com.example.c001apk.compose.ui.component.MiuixSearchPillContainer
import com.example.c001apk.compose.ui.component.MiuixSearchTextField
import com.example.c001apk.compose.ui.component.MiuixSearchTopBar
import com.example.c001apk.compose.ui.component.SearchFieldIcon
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SearchResultHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onBackClick: () -> Unit,
    subtitle: String,
    actions: (@Composable RowScope.() -> Unit)? = null,
    scopeIcon: ImageVector? = null,
    headerTitle: String? = null,
    scrollBehavior: ScrollBehavior? = null,
    bottomContent: (@Composable () -> Unit)? = null,
) {
    val editDescription = stringResource(R.string.search_edit_query)
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var editing by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) editing = false
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(windowFocused) {
        if (!windowFocused) editing = false
    }
    LaunchedEffect(editing) {
        if (editing) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }
    val searchTextStyle = MiuixTheme.textStyles.main
    val colors = MiuixTheme.colorScheme
    val hasHeaderTitle = !headerTitle.isNullOrEmpty()

    fun submit(value: String) {
        if (value.isBlank()) return
        editing = false
        focusManager.clearFocus()
        keyboardController?.hide()
        onSearch(value)
    }

    Column(Modifier.fillMaxWidth()) {
        MiuixSearchTopBar(
            title = headerTitle,
            subtitle = if (hasHeaderTitle) subtitle else "",
            scrollBehavior = scrollBehavior,
            trailingAction = actions?.let { actionSlot ->
                { Row(verticalAlignment = Alignment.CenterVertically, content = actionSlot) }
            },
            extraBottomContent = bottomContent,
        ) {
            // 普通展示态不持有输入连接，只有显式点击后才挂载编辑器。
            if (!editing) {
                MiuixSearchPillContainer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { editing = true }
                        .semantics { contentDescription = editDescription },
                ) {
                    SearchFieldIcon()
                    Text(
                        text = query.ifEmpty { stringResource(R.string.search_hint) },
                        style = searchTextStyle,
                        color = if (query.isEmpty()) colors.onSurfaceContainerHigh else colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(
                                top = MiuixSearchFieldDefaults.ContentVerticalPadding,
                                bottom = MiuixSearchFieldDefaults.ContentVerticalPadding,
                                end = MiuixSearchFieldDefaults.ContentEndPadding,
                            ),
                    )
                }
            } else {
                MiuixSearchTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .semantics { contentDescription = editDescription },
                    label = stringResource(R.string.search_hint),
                    textStyle = searchTextStyle,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit(query) }),
                )
            }
        }
        if (!hasHeaderTitle && subtitle.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (scopeIcon != null) {
                    Icon(
                        imageVector = scopeIcon,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = colors.onSurfaceVariantSummary,
                    )
                }
                Text(
                    text = subtitle,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
