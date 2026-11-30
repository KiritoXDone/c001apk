package com.example.c001apk.compose.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.LeftSplitScreenFill
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ReadingSidebarButton(hidden: Boolean, onToggle: (() -> Unit)?) {
    if (onToggle == null) return
    MiuixToolbarIconButton(onClick = onToggle) {
        Icon(
            imageVector = MiuixIcons.Glass.LeftSplitScreenFill,
            contentDescription = stringResource(if (hidden) R.string.sidebar_show else R.string.sidebar_hide),
            tint = if (hidden) LocalContentColor.current else MiuixTheme.colorScheme.primary,
        )
    }
}
