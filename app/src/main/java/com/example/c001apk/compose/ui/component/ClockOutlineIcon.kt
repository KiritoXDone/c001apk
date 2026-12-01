// Copyright 2026, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0

package com.example.c001apk.compose.ui.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

// 沿用 Miuix rc02 的 Glass.Regular.ClockOutline 路径。
internal val clockOutlineIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ClockOutline.Glass.Regular",
        defaultWidth = 28.dp,
        defaultHeight = 28.dp,
        viewportWidth = 1333.3333f,
        viewportHeight = 1333.3333f,
    ).apply {
        group(scaleY = -1f, translationX = 2.1667f, translationY = 1042.1667f) {
            addPath(
                pathData = listOf(
                    PathNode.MoveTo(622f, 675f),
                    PathNode.VerticalTo(346f),
                    PathNode.QuadTo(622f, 331f, 630f, 323.5f),
                    PathNode.QuadTo(638f, 316f, 652f, 316f),
                    PathNode.HorizontalTo(925f),
                    PathNode.QuadTo(939f, 316f, 947f, 324f),
                    PathNode.QuadTo(955f, 332f, 955f, 346f),
                    PathNode.VerticalTo(371f),
                    PathNode.QuadTo(955f, 385f, 947f, 393f),
                    PathNode.QuadTo(939f, 401f, 925f, 401f),
                    PathNode.HorizontalTo(708f),
                    PathNode.VerticalTo(675f),
                    PathNode.QuadTo(708f, 689f, 700f, 697f),
                    PathNode.QuadTo(692f, 705f, 678f, 705f),
                    PathNode.HorizontalTo(652f),
                    PathNode.QuadTo(638f, 705f, 630f, 697.5f),
                    PathNode.QuadTo(622f, 690f, 622f, 675f),
                    PathNode.Close,
                    PathNode.MoveTo(1175f, 375f),
                    PathNode.QuadTo(1175f, 514f, 1106.5f, 631f),
                    PathNode.QuadTo(1038f, 748f, 921f, 817f),
                    PathNode.QuadTo(804f, 886f, 665f, 886f),
                    PathNode.QuadTo(526f, 886f, 409f, 817f),
                    PathNode.QuadTo(292f, 748f, 223f, 631f),
                    PathNode.QuadTo(154f, 514f, 154f, 375f),
                    PathNode.QuadTo(154f, 236f, 223f, 119f),
                    PathNode.QuadTo(292f, 2f, 409f, -66.5f),
                    PathNode.QuadTo(526f, -135f, 665f, -135f),
                    PathNode.QuadTo(804f, -135f, 921f, -66.5f),
                    PathNode.QuadTo(1038f, 2f, 1106.5f, 119f),
                    PathNode.QuadTo(1175f, 236f, 1175f, 375f),
                    PathNode.Close,
                    PathNode.MoveTo(240f, 375f),
                    PathNode.QuadTo(240f, 491f, 297f, 588.5f),
                    PathNode.QuadTo(354f, 686f, 451.5f, 743f),
                    PathNode.QuadTo(549f, 800f, 665f, 800f),
                    PathNode.QuadTo(780f, 800f, 877.5f, 743f),
                    PathNode.QuadTo(975f, 686f, 1032.5f, 588.5f),
                    PathNode.QuadTo(1090f, 491f, 1090f, 375f),
                    PathNode.QuadTo(1090f, 259f, 1032.5f, 161.5f),
                    PathNode.QuadTo(975f, 64f, 877.5f, 7f),
                    PathNode.QuadTo(780f, -50f, 665f, -50f),
                    PathNode.QuadTo(549f, -50f, 451.5f, 7f),
                    PathNode.QuadTo(354f, 64f, 297f, 161.5f),
                    PathNode.QuadTo(240f, 259f, 240f, 375f),
                    PathNode.Close,
                ),
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.NonZero,
            )
        }
    }.build()
}
