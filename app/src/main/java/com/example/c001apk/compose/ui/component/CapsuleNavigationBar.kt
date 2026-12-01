package com.example.c001apk.compose.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun CapsuleNavigationBar(
    preferredWidth: Dp,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier, Dp) -> Unit,
) {
    val bottomInset =
        WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
            .asPaddingValues()
            .calculateBottomPadding()
    val bottomPadding = if (bottomInset == 0.dp) 32.dp else bottomInset + 16.dp

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = bottomPadding),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val animatedWidth by animateDpAsState(
            targetValue = preferredWidth.coerceIn(0.dp, maxWidth),
            label = "navigationCapsuleWidth",
        )
        val contentWidth = animatedWidth.coerceIn(0.dp, maxWidth)
        // 外边距由父层处理，避免原生底栏把留白也画进胶囊背景。
        Box(Modifier.width(contentWidth), propagateMinConstraints = true) {
            content(Modifier.fillMaxWidth(), contentWidth)
        }
    }
}

@Composable
internal fun capsuleNavigationBarWidth(
    labels: List<String>,
    labelStyle: TextStyle,
    minItemWidth: Dp,
    itemHorizontalPadding: Dp,
    horizontalPadding: Dp,
): Dp {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val labelWidth = remember(labels, labelStyle, measurer, density) {
        with(density) {
            labels.maxOf { measurer.measure(it, labelStyle, maxLines = 1).size.width }.toDp()
        }
    }
    val itemWidth = maxOf(minItemWidth, labelWidth + itemHorizontalPadding * 2)
    return itemWidth * labels.size + horizontalPadding * 2
}
