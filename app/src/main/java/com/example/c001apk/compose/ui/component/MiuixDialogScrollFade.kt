// 改编自 BoxProxy e7e0b7d（GPL-3.0），来源见 THIRD_PARTY_PORTS.md。
package com.example.c001apk.compose.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private val DIALOG_SCROLL_FADE_SPEC = tween<Float>(
    durationMillis = 150,
    easing = FastOutSlowInEasing,
)

// 仅淡出滚动正文的上下 16 dp 边缘，不影响弹窗标题与底部按钮。
@Composable
internal fun Modifier.miuixDialogScrollFade(state: ScrollableState): Modifier {
    val topAlpha = animateFloatAsState(
        targetValue = if (state.canScrollBackward) 1f else 0f,
        animationSpec = DIALOG_SCROLL_FADE_SPEC,
        label = "dialogScrollFadeTop",
    )
    val bottomAlpha = animateFloatAsState(
        targetValue = if (state.canScrollForward) 1f else 0f,
        animationSpec = DIALOG_SCROLL_FADE_SPEC,
        label = "dialogScrollFadeBottom",
    )
    return this
        .graphicsLayer {
            compositingStrategy = if (topAlpha.value > 0f || bottomAlpha.value > 0f) {
                CompositingStrategy.Offscreen
            } else {
                CompositingStrategy.Auto
            }
        }
        .drawWithCache {
            val edge = minOf(16.dp.toPx(), size.height / 2f)
            val topMask = Brush.verticalGradient(
                colors = listOf(Color.White, Color.Transparent),
                startY = 0f,
                endY = edge.coerceAtLeast(1f),
            )
            val bottomMask = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.White),
                startY = size.height - edge,
                endY = size.height,
            )
            onDrawWithContent {
                drawContent()
                if (edge > 0f) {
                    // 使用 DstOut 按透明度擦除边缘，透明度为 0 时保留全部像素。
                    val currentTopAlpha = topAlpha.value
                    if (currentTopAlpha > 0f) {
                        drawRect(
                            brush = topMask,
                            size = Size(size.width, edge),
                            alpha = currentTopAlpha,
                            blendMode = BlendMode.DstOut,
                        )
                    }
                    val currentBottomAlpha = bottomAlpha.value
                    if (currentBottomAlpha > 0f) {
                        drawRect(
                            brush = bottomMask,
                            topLeft = Offset(0f, size.height - edge),
                            size = Size(size.width, edge),
                            alpha = currentBottomAlpha,
                            blendMode = BlendMode.DstOut,
                        )
                    }
                }
            }
        }
}
