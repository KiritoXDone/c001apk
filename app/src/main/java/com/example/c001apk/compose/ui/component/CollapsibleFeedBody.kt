package com.example.c001apk.compose.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

// 列表页长正文折叠：按自然高度测量，超过 foldAbove 时裁切到 maxHeight 并附带渐变与展开按钮。
@Composable
internal fun CollapsibleFeedBody(
    feedKey: String?,
    maxHeight: Dp,
    foldAbove: Dp,
    fadeColor: Color,
    modifier: Modifier = Modifier,
    onFadeClick: (() -> Unit)? = null,
    onFadeLongClick: (() -> Unit)? = null,
    content: @Composable (allowRemoteMedia: Boolean) -> Unit,
) {
    val density = LocalDensity.current
    val maxHeightPx = with(density) { maxHeight.roundToPx() }.coerceAtLeast(1)
    val foldAbovePx = with(density) { foldAbove.roundToPx() }.coerceAtLeast(maxHeightPx)
    var expanded by remember(feedKey) {
        mutableStateOf(CollapsibleFeedMemory.isExpanded(feedKey))
    }
    var confirmedShort by remember(feedKey, foldAbovePx) { mutableStateOf(false) }
    val naturalHeightRef = remember(feedKey) { IntArray(1) }
    val allowRemoteMedia = expanded || confirmedShort
    val onToggle = rememberHapticClick {
        val next = !expanded
        expanded = next
        CollapsibleFeedMemory.setExpanded(feedKey, next)
    }

    SubcomposeLayout(modifier = modifier) { constraints ->
        val isExpanded = expanded
        val bodyConstraints = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val bodyPlaceables = subcompose("body") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .layout { measurable, c ->
                        val placeable = measurable.measure(c.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                        naturalHeightRef[0] = placeable.height
                        val visibleHeight = if (!isExpanded && placeable.height > foldAbovePx) {
                            minOf(placeable.height, maxHeightPx)
                        } else {
                            placeable.height
                        }
                        layout(placeable.width, visibleHeight) {
                            placeable.placeRelative(0, 0)
                        }
                    },
            ) {
                content(allowRemoteMedia)
            }
        }.map { it.measure(bodyConstraints) }

        val layoutWidth = maxOf(
            constraints.minWidth,
            bodyPlaceables.maxOfOrNull { it.width } ?: 0,
        )
        val bodyHeight = bodyPlaceables.maxOfOrNull { it.height } ?: 0
        val naturalHeight = naturalHeightRef[0].coerceAtLeast(bodyHeight)
        val overflows = naturalHeight > foldAbovePx
        val isCollapsed = overflows && !isExpanded

        val fadeHeightPx = if (isCollapsed) {
            minOf((maxHeightPx * 0.28f).roundToInt(), bodyHeight).coerceAtLeast(1)
        } else {
            0
        }
        val fadePlaceables = if (isCollapsed && fadeHeightPx > 0 && layoutWidth > 0) {
            subcompose("fade") {
                // 拦截渐变遮罩下的链接点按，同时转发卡片原有的点击与长按操作。
                Box(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                1f to fadeColor,
                            ),
                        )
                        .pointerInput(onFadeClick, onFadeLongClick) {
                            detectTapGestures(
                                onTap = { onFadeClick?.invoke() },
                                onLongPress = onFadeLongClick?.let { handler -> { handler() } },
                            )
                        },
                )
            }.map { it.measure(Constraints.fixed(layoutWidth, fadeHeightPx)) }
        } else {
            emptyList()
        }

        val togglePlaceables = if (overflows) {
            subcompose("toggle") {
                Box(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clickable(role = Role.Button, onClick = onToggle)
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = stringResource(if (isExpanded) R.string.action_collapse else R.string.action_expand),
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }
            }.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity)) }
        } else {
            emptyList()
        }

        val toggleHeight = togglePlaceables.maxOfOrNull { it.height } ?: 0
        val totalHeight = (bodyHeight + toggleHeight).coerceIn(constraints.minHeight, constraints.maxHeight)

        layout(layoutWidth, totalHeight) {
            bodyPlaceables.forEach { it.placeRelative(0, 0) }
            val fadeTop = (bodyHeight - fadeHeightPx).coerceAtLeast(0)
            fadePlaceables.forEach { it.placeRelative(0, fadeTop, zIndex = 1f) }
            togglePlaceables.forEach { it.placeRelative(0, bodyHeight) }
        }
    }

    // 确认正文未触发折叠时放行远程图片加载，避免长正文在折叠态提前发起隐藏图片请求。
    SideEffect {
        val measured = naturalHeightRef[0]
        if (measured > 0 && measured <= foldAbovePx && !confirmedShort) {
            confirmedShort = true
        }
    }
}

private object CollapsibleFeedMemory {
    private const val MAX_ENTRIES = 512
    private val expandedByKey = object : LinkedHashMap<String, Boolean>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean =
            size > MAX_ENTRIES
    }

    @Synchronized
    fun isExpanded(key: String?): Boolean =
        if (key.isNullOrBlank()) false else expandedByKey[key] == true

    @Synchronized
    fun setExpanded(key: String?, expanded: Boolean) {
        if (key.isNullOrBlank()) return
        if (expanded) expandedByKey[key] = true else expandedByKey.remove(key)
    }
}
