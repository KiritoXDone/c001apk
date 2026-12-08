package com.example.c001apk.compose.ui.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.c001apk.compose.util.noRippleClickable
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Created by bggRGjQaUbCoE on 2024/6/9 */
@Composable
fun IconText(
    modifier: Modifier = Modifier,
    imageVector: ImageVector,
    title: String,
    textSize: Float = 14f,
    onClick: (() -> Unit)? = null,
    isLike: Boolean = false,
    contentDescription: String? = null,
) {
    val hapticClick = rememberHapticClick {
        onClick?.invoke()
    }
    val color =
        if (isLike) MiuixTheme.colorScheme.primary
        else MiuixTheme.colorScheme.onSurfaceVariantSummary
    val iconSize = with(LocalDensity.current) { textSize.sp.toDp() }
    val baseModifier =
        if (onClick == null) modifier
        else modifier.noRippleClickable { hapticClick() }
    val resolvedModifier =
        if (contentDescription == null) baseModifier
        else baseModifier.semantics(mergeDescendants = true) {
            this.contentDescription = "$contentDescription $title".trimEnd()
        }

    // 用轻量 Row 替代 Text(inlineContent)，避免列表卡片中批量创建 SubcomposeLayout。
    Row(
        modifier = resolvedModifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (title.isNotEmpty()) {
            Icon(
                imageVector = imageVector,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(iconSize),
            )
        }
        Text(
            text = title,
            lineHeight = textSize.sp,
            fontSize = textSize.sp,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
