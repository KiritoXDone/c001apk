package com.example.c001apk.compose.ui.component

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.currentCompositionLocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withStateAtLeast
import com.example.c001apk.compose.R
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SearchClearButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal object MiuixSearchFieldDefaults {
    val MinHeight = 46.dp
    val CornerRadius = MinHeight / 2
    val IconSize = 20.dp
    val IconStartPadding = 16.dp
    val IconEndPadding = 10.dp
    val ContentVerticalPadding = 11.dp
    val ContentEndPadding = 16.dp
    val BarHorizontalPadding = 12.dp
    val BarVerticalPadding = 8.dp
    val ActionGap = 10.dp
}

@Composable
internal fun MiuixSearchTopBar(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String = "",
    scrollBehavior: ScrollBehavior? = null,
    windowInsets: WindowInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout),
    color: Color = LocalBarColor.current,
    trailingAction: (@Composable () -> Unit)? = null,
    extraBottomContent: (@Composable () -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val searchBarRow: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = MiuixSearchFieldDefaults.BarHorizontalPadding,
                        vertical = MiuixSearchFieldDefaults.BarVerticalPadding,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MiuixSearchFieldDefaults.ActionGap),
            ) {
                Box(modifier = Modifier.weight(1f), content = content)
                trailingAction?.invoke()
            }
            extraBottomContent?.invoke()
        }
    }
    if (!title.isNullOrEmpty()) {
        TopAppBar(
            title = title,
            largeTitle = title,
            subtitle = subtitle,
            modifier = modifier,
            color = color,
            scrollBehavior = scrollBehavior,
            bottomContent = searchBarRow,
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(color)
                .windowInsetsPadding(windowInsets),
        ) {
            searchBarRow()
        }
    }
}

@Composable
internal fun MiuixSearchCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    holdDownState: Boolean = false,
    content: @Composable () -> Unit,
) {
    val size = MiuixSearchFieldDefaults.MinHeight
    val radius = MiuixSearchFieldDefaults.CornerRadius
    val menuAnchor = LocalMiuixMenuAnchor.current
    val compositionContext = currentCompositionLocalContext
    SideEffect {
        menuAnchor?.content = { CompositionLocalProvider(compositionContext) { content() } }
    }
    val anchoredModifier = if (menuAnchor != null) {
        modifier.glassPopupAnchor(menuAnchor.anchor, radius, floating = true)
    } else modifier
    IconButton(
        onClick = onClick,
        modifier = anchoredModifier,
        holdDownState = holdDownState,
        backgroundColor = MiuixTheme.colorScheme.surfaceContainerHigh,
        cornerRadius = radius,
        minHeight = size,
        minWidth = size,
    ) {
        if (menuAnchor == null) {
            content()
        } else {
            Box(
                modifier = Modifier.glassPopupAnchorContent(menuAnchor.anchor),
                contentAlignment = Alignment.Center,
            ) { content() }
        }
    }
}

@Composable
fun MiuixSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    enabled: Boolean = true,
    shouldAutoFocus: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    isAutoFocusReady: Boolean = true,
    minimumAutoFocusState: Lifecycle.State = Lifecycle.State.RESUMED,
    textStyle: TextStyle = MiuixTheme.textStyles.main,
) {
    if (shouldAutoFocus) {
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        var hasRequestedInitialFocus by rememberSaveable { mutableStateOf(false) }
        val currentOnExpandedChange by rememberUpdatedState(onExpandedChange)
        LaunchedEffect(lifecycle, isAutoFocusReady, minimumAutoFocusState) {
            // 搜索页可在入场首帧展开，其他入口保持原有生命周期门槛；返回时不重复弹键盘。
            if (isAutoFocusReady && !hasRequestedInitialFocus) {
                lifecycle.withStateAtLeast(minimumAutoFocusState) {
                    currentOnExpandedChange(true)
                    hasRequestedInitialFocus = true
                }
            }
        }
    }
    val fieldInteraction = interactionSource ?: remember { MutableInteractionSource() }
    val isFocused by fieldInteraction.collectIsFocusedAsState()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val currentOnExpandedChange by rememberUpdatedState(onExpandedChange)
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    // Android 8 的输入框可能在清焦点后重新获得焦点。
    val isFieldEnabled = enabled && (expanded || Build.VERSION.SDK_INT !in 26..27)
    val expandOnTap = if (enabled && !isFieldEnabled) {
        Modifier.pointerInput(Unit) { detectTapGestures { currentOnExpandedChange(true) } }
    } else {
        Modifier
    }
    MiuixSearchTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.then(expandOnTap).focusRequester(focusRequester).onFocusChanged {
            if (it.isFocused) currentOnExpandedChange(true)
        },
        label = label,
        textStyle = textStyle,
        enabled = isFieldEnabled,
        interactionSource = fieldInteraction,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
    )
    LaunchedEffect(expanded, enabled) {
        if (expanded && enabled) {
            focusRequester.requestFocus()
            keyboardController?.show()
        } else if (isFocused) {
            delay(100)
            if (isFocused) {
                currentOnQueryChange("")
                focusManager.clearFocus()
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
fun MiuixSearchTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    textStyle: TextStyle = MiuixTheme.textStyles.main,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val colors = MiuixTheme.colorScheme
    val contentColor = LocalContentColor.current
    // 外部文本变化时把光标移到末尾，避免重建编辑器后从开头插入。
    var inputValue by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    if (inputValue.text != value) {
        inputValue = TextFieldValue(value, TextRange(value.length))
    }
    BasicTextField(
        value = inputValue,
        onValueChange = {
            inputValue = it
            onValueChange(it.text)
        },
        modifier = modifier.heightIn(min = MiuixSearchFieldDefaults.MinHeight),
        enabled = enabled,
        interactionSource = interactionSource,
        textStyle = textStyle.copy(color = textStyle.color.takeOrElse { contentColor }),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = true,
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { input ->
            MiuixSearchPillContainer(modifier = Modifier.fillMaxWidth()) {
                SearchFieldIcon()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(
                            top = MiuixSearchFieldDefaults.ContentVerticalPadding,
                            bottom = MiuixSearchFieldDefaults.ContentVerticalPadding,
                            end = if (value.isEmpty()) MiuixSearchFieldDefaults.ContentEndPadding else 4.dp,
                        ),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (inputValue.text.isEmpty() && label.isNotEmpty()) {
                        Text(
                            text = label,
                            style = textStyle.copy(color = colors.onSurfaceContainerHigh),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    input()
                }
                SearchFieldClearButton(value, enabled) {
                    inputValue = TextFieldValue()
                    onValueChange("")
                }
            }
        },
    )
}

@Composable
internal fun MiuixSearchPillContainer(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val cornerRadius = MiuixSearchFieldDefaults.CornerRadius
    val clickModifier = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .heightIn(min = MiuixSearchFieldDefaults.MinHeight)
            .squircleClip(cornerRadius)
            .squircleBackground(MiuixTheme.colorScheme.surfaceContainerHigh, cornerRadius)
            .then(clickModifier),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
internal fun SearchFieldIcon(
    tint: Color = MiuixTheme.colorScheme.onSurfaceContainerHigh,
) {
    Icon(
        imageVector = MiuixIconVectors.search,
        contentDescription = null,
        modifier = Modifier
            .padding(
                start = MiuixSearchFieldDefaults.IconStartPadding,
                end = MiuixSearchFieldDefaults.IconEndPadding,
            )
            .size(MiuixSearchFieldDefaults.IconSize)
            .testTag("miuix_search_icon"),
        tint = tint,
    )
}

@Composable
private fun SearchFieldClearButton(value: String, enabled: Boolean, onClear: () -> Unit) {
    AnimatedVisibility(
        visible = value.isNotEmpty(),
        enter = fadeIn(tween(140)) + scaleIn(tween(140), initialScale = 0.85f),
        exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.85f),
    ) {
        val contentDescription = stringResource(R.string.search_clear)
        val modifier = Modifier.padding(end = 6.dp)
        if (enabled && !MiuixIconVectors.isSolar) {
            SearchClearButton(
                onClick = onClear,
                modifier = modifier.size(34.dp),
                contentDescription = contentDescription,
            )
        } else {
            IconButton(
                onClick = onClear,
                modifier = modifier,
                enabled = enabled,
                backgroundColor = Color.Transparent,
                minHeight = 34.dp,
                minWidth = 34.dp,
            ) {
                Icon(
                    imageVector = MiuixIconVectors.closeSetCircleBottom,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(20.dp),
                    tint = MiuixTheme.colorScheme.onSurfaceContainerHigh,
                )
            }
        }
    }
}
