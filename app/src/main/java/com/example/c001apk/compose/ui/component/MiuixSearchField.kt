package com.example.c001apk.compose.ui.component

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withStateAtLeast
import com.example.c001apk.compose.R
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SearchClearButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
        modifier = modifier.heightIn(min = 45.dp),
        enabled = enabled,
        interactionSource = interactionSource,
        textStyle = textStyle.copy(color = textStyle.color.takeOrElse { contentColor }),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = true,
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { input ->
            Row(
                modifier = Modifier.fillMaxWidth()
                    .squircleBackground(colors.surfaceContainerHigh, 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchFieldIcon()
                Box(
                    modifier = Modifier.weight(1f).padding(vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (inputValue.text.isEmpty() && label.isNotEmpty()) {
                        Text(
                            text = label,
                            color = colors.onSurfaceContainerHigh,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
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
private fun SearchFieldIcon() {
    Icon(
        imageVector = MiuixIconVectors.search,
        contentDescription = null,
        modifier = Modifier.padding(start = 16.dp, end = 8.dp).size(28.dp)
            .testTag("miuix_search_icon"),
        tint = MiuixTheme.colorScheme.onSurfaceContainerHigh,
    )
}

@Composable
private fun SearchFieldClearButton(value: String, enabled: Boolean, onClear: () -> Unit) {
    AnimatedVisibility(visible = value.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
        val contentDescription = stringResource(R.string.search_clear)
        val modifier = Modifier.padding(end = 4.dp)
        if (enabled) {
            SearchClearButton(
                onClick = onClear,
                modifier = modifier.size(36.dp),
                contentDescription = contentDescription,
            )
        } else {
            IconButton(
                onClick = onClear,
                modifier = modifier,
                enabled = false,
                backgroundColor = MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 1f),
                minHeight = 36.dp,
                minWidth = 36.dp,
            ) {
                Icon(
                    imageVector = MiuixIconVectors.closeSetCircleBottom,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(24.dp),
                    tint = MiuixTheme.colorScheme.onSurfaceContainerHigh,
                )
            }
        }
    }
}
