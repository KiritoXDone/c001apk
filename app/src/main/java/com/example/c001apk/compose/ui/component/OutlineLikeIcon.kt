// Copyright 2026, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0

package com.example.c001apk.compose.ui.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.icon.MiuixIcons

// 对齐同版本 Regular.ClockOutline 和 BookmarkOutline 的 85～86 单位边框。
private const val OUTLINE_LIKE_STROKE_WIDTH = 86f

// 沿用 Miuix Regular.LikeSelected 的路径，以描边补齐未点赞状态。
internal val MiuixIcons.Glass.OutlineLike: ImageVector
    get() = outlineLikeIcon

private val outlineLikeIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "OutlineLike",
        defaultWidth = 28.dp,
        defaultHeight = 28.dp,
        viewportWidth = 1333.3333f,
        viewportHeight = 1333.3333f,
        autoMirror = false,
    ).apply {
        group(scaleY = -1f, translationX = -0.9061f, translationY = 1065.1667f) {
            addPath(
                pathData = listOf(
                    PathNode.MoveTo(524f, 783f),
                    PathNode.LineTo(424f, 492f),
                    PathNode.QuadTo(424f, 489f, 423f, 486f),
                    PathNode.VerticalTo(-68f),
                    PathNode.QuadTo(423f, -72f, 425.5f, -74.5f),
                    PathNode.QuadTo(428f, -77f, 432f, -77f),
                    PathNode.HorizontalTo(859f),
                    PathNode.QuadTo(928f, -77f, 983.5f, -35.5f),
                    PathNode.QuadTo(1039f, 6f, 1060f, 73f),
                    PathNode.LineTo(1171f, 431f),
                    PathNode.QuadTo(1184f, 474f, 1169.5f, 515f),
                    PathNode.QuadTo(1155f, 556f, 1119.5f, 582f),
                    PathNode.QuadTo(1084f, 608f, 1039f, 608f),
                    PathNode.HorizontalTo(726f),
                    PathNode.QuadTo(724f, 608f, 722f, 609.5f),
                    PathNode.QuadTo(720f, 611f, 721f, 613f),
                    PathNode.LineTo(741f, 730f),
                    PathNode.QuadTo(748f, 769f, 738.5f, 801.5f),
                    PathNode.QuadTo(729f, 834f, 704.5f, 854f),
                    PathNode.QuadTo(680f, 874f, 643f, 874f),
                    PathNode.QuadTo(601f, 874f, 570f, 849.5f),
                    PathNode.QuadTo(539f, 825f, 524f, 783f),
                    PathNode.Close,
                ),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = OUTLINE_LIKE_STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
            addPath(
                pathData = listOf(
                    PathNode.MoveTo(158f, 398f),
                    PathNode.VerticalTo(13f),
                    PathNode.QuadTo(158f, -24f, 184.5f, -50.5f),
                    PathNode.QuadTo(211f, -77f, 248f, -77f),
                    PathNode.HorizontalTo(328f),
                    PathNode.QuadTo(332f, -77f, 334.5f, -74.5f),
                    PathNode.QuadTo(337f, -72f, 337f, -68f),
                    PathNode.VerticalTo(479f),
                    PathNode.QuadTo(337f, 483f, 334.5f, 486f),
                    PathNode.QuadTo(332f, 489f, 328f, 489f),
                    PathNode.HorizontalTo(248f),
                    PathNode.QuadTo(224f, 489f, 203f, 476.5f),
                    PathNode.QuadTo(182f, 464f, 170f, 443.5f),
                    PathNode.QuadTo(158f, 423f, 158f, 398f),
                    PathNode.Close,
                ),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = OUTLINE_LIKE_STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()
}
