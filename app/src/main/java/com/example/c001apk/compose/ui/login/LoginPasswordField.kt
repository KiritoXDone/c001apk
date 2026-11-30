// Copyright 2025, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0

package com.example.c001apk.compose.ui.login

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.c001apk.compose.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Hide
import top.yukonga.miuix.kmp.icon.glass.Show
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

// Miuix 暂未封装安全密码框，装饰沿用固定版本 TextField 的布局与动画。
@Composable
internal fun LoginPasswordField(
    state: TextFieldState,
    isPasswordHidden: Boolean,
    onTogglePasswordVisibility: () -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val colors = TextFieldDefaults.textFieldColors()
    val margin = TextFieldDefaults.InsideMargin
    val isFloating = state.text.isNotEmpty()
    val borderWidth by animateDpAsState(if (isFocused) 2.dp else 0.dp)
    val borderColor by animateColorAsState(if (isFocused) colors.borderColor else colors.backgroundColor)
    val labelOffset by animateDpAsState(if (isFloating) -margin.height / 2 else 0.dp)
    val labelScale by animateFloatAsState(if (isFloating) 10f / 17f else 1f)
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val textStyle = MiuixTheme.textStyles.main
    val contentColor = LocalContentColor.current

    BasicSecureTextField(
        state = state,
        modifier = modifier,
        textStyle = textStyle.copy(color = textStyle.color.takeOrElse { contentColor }),
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
        ),
        onKeyboardAction = { onLogin() },
        interactionSource = interactionSource,
        cursorBrush = SolidColor(colors.borderColor),
        textObfuscationMode = if (isPasswordHidden) TextObfuscationMode.Hidden else TextObfuscationMode.Visible,
        decorator = TextFieldDecorator { innerTextField ->
            Box(
                modifier = Modifier
                    .squircleBackground(colors.backgroundColor, TextFieldDefaults.CornerRadius)
                    .squircleBorder(
                        width = { borderWidth },
                        color = { borderColor },
                        cornerRadius = TextFieldDefaults.CornerRadius,
                    ),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.weight(1f)
                            .padding(start = margin.width)
                            .padding(vertical = margin.height),
                        contentAlignment = Alignment.TopStart,
                    ) {
                        Text(
                            text = stringResource(R.string.login_password),
                            fontSize = 17.sp,
                            color = colors.labelColor,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.offset { IntOffset(0, labelOffset.roundToPx()) }
                                .graphicsLayer {
                                    scaleX = labelScale
                                    scaleY = labelScale
                                    transformOrigin = TransformOrigin(if (isLtr) 0f else 1f, 0f)
                                },
                            textAlign = TextAlign.Start,
                        )
                        Box(
                            modifier = Modifier.offset(y = if (isFloating) margin.height / 2 else 0.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            innerTextField()
                        }
                    }
                    IconButton(onClick = onTogglePasswordVisibility) {
                        Icon(
                            imageVector = if (isPasswordHidden) MiuixIcons.Glass.Show else MiuixIcons.Glass.Hide,
                            contentDescription = stringResource(
                                if (isPasswordHidden) R.string.login_show_password else R.string.login_hide_password,
                            ),
                        )
                    }
                }
            }
        },
    )
}
