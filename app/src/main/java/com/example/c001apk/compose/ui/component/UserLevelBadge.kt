package com.example.c001apk.compose.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun UserLevelBadge(
    level: String,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Text(
        "Lv.$level",
        modifier = modifier.squircleBackground(colors.tertiaryContainer, 6.dp)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        fontSize = 11.sp,
        color = colors.onTertiaryContainer,
        maxLines = 1,
    )
}
