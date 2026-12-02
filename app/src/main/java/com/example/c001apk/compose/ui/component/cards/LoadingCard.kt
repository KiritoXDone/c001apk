package com.example.c001apk.compose.ui.component.cards

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.state.FooterState
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.logic.state.State
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Created by bggRGjQaUbCoE on 2024/6/5 */
@Composable
fun LoadingCard(
    modifier: Modifier = Modifier,
    state: State,
    onClick: (() -> Unit)? = null,
    isFeed: Boolean = false,
) {

    val message = when (state) {
        FooterState.End -> stringResource(R.string.loading_end)
        LoadingState.Empty -> stringResource(R.string.loading_empty)
        is FooterState.Error -> state.errMsg
        is LoadingState.Error -> state.errMsg
        FooterState.Loading, LoadingState.Loading -> null
        FooterState.Success, is LoadingState.Success<*> -> {
            Spacer(modifier.fillMaxWidth().height(0.dp))
            return
        }
    }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(80.dp)
                .squircleClip(if (isFeed) 0.dp else 16.dp)
                .clickable(
                    enabled = onClick != null,
                    onClick = onClick ?: {},
                ),
        contentAlignment = Alignment.Center,
    ) {
        if (message == null) {
            CircularProgressIndicator()
        } else {
            Text(
                modifier = Modifier.padding(16.dp),
                text = if (message == "response body is null") {
                    stringResource(if (onClick != null) R.string.loading_error_retry else R.string.loading_error)
                } else message,
                textAlign = TextAlign.Center,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}
