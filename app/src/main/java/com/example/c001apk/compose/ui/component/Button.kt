package com.example.c001apk.compose.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import com.example.c001apk.compose.util.composeClick
import top.yukonga.miuix.kmp.basic.Icon

/** Created by bggRGjQaUbCoE on 2024/6/2 */
@Composable
fun BackButton(
    onBackClick: () -> Unit,
) {
    MiuixToolbarIconButton(
        onClick =
            composeClick {
                onBackClick()
            },
    ) {
        Icon(
            imageVector = MiuixIconVectors.chevronBackward,
            contentDescription = stringResource(R.string.action_back),
        )
    }
}
