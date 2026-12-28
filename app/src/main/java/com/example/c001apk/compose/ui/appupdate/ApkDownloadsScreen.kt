package com.example.c001apk.compose.ui.appupdate

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.logic.update.ApkDownloadStatus
import com.example.c001apk.compose.logic.update.ApkDownloadTask
import com.example.c001apk.compose.ui.component.AdaptiveCardColumn
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.MiuixAlertDialog
import com.example.c001apk.compose.ui.component.MiuixDialogButton
import com.example.c001apk.compose.ui.component.MiuixHeader
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.MiuixScaffold
import com.example.c001apk.compose.ui.component.MiuixToolbarIconButton
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.ui.theme.cardBg
import com.example.c001apk.compose.util.makeToast
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ApkDownloadsScreen(onBackClick: () -> Unit) {
    val viewModel = hiltViewModel<ApkDownloadsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { context.makeToast(it) }
    }
    MiuixScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixHeader(
                title = { Text(stringResource(R.string.apk_downloads)) },
                navigationIcon = { BackButton(onBackClick) },
                actions = {
                    MiuixToolbarIconButton(onClick = viewModel::refresh) {
                        Icon(MiuixIconVectors.refresh, stringResource(R.string.menu_refresh), Modifier.size(24.dp))
                    }
                },
            )
        },
    ) { padding ->
        when (val current = state) {
            is LoadingState.Success -> AdaptiveCardColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 10.dp,
                    end = 10.dp,
                    top = padding.calculateTopPadding() + 10.dp,
                    bottom = padding.calculateBottomPadding() + 10.dp,
                ),
            ) {
                items(current.response, key = { it.record.fileName }) { task ->
                    ApkDownloadCard(
                        task = task,
                        enabled = task.record.target.key !in viewModel.busy,
                        onAction = { viewModel.perform(task, it) },
                    )
                }
            }
            LoadingState.Empty, LoadingState.Loading, is LoadingState.Error -> Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (current == LoadingState.Empty) {
                    Text(
                        stringResource(R.string.apk_download_empty),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                } else {
                    LoadingCard(state = current, onClick = if (current is LoadingState.Error) viewModel::refresh else null)
                }
            }
        }
    }
}

@Composable
internal fun ApkDownloadCard(
    task: ApkDownloadTask,
    enabled: Boolean,
    onAction: (ApkDownloadAction) -> Unit,
) {
    val target = task.record.target
    val status = task.status
    val primary = when (status) {
        ApkDownloadStatus.PENDING, ApkDownloadStatus.RUNNING, ApkDownloadStatus.WAITING -> ApkDownloadAction.PAUSE
        ApkDownloadStatus.PAUSED -> ApkDownloadAction.RESUME
        ApkDownloadStatus.COMPLETED -> ApkDownloadAction.INSTALL
        ApkDownloadStatus.FAILED -> ApkDownloadAction.RETRY
    }
    val secondary = if (status.isActive || status == ApkDownloadStatus.PAUSED) {
        ApkDownloadAction.CANCEL
    } else {
        ApkDownloadAction.DELETE
    }
    var confirming by remember(task.record.fileName, primary) { mutableStateOf<ApkDownloadAction?>(null) }
    Column(
        modifier = Modifier.fillMaxWidth().squircleSurface(cardBg(), 16.dp).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = target.displayName,
            style = MiuixTheme.textStyles.headline2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = if (target.versionCode.isBlank() || target.versionName.isBlank()) {
                target.versionName.ifBlank { target.versionCode }
            } else {
                stringResource(R.string.app_version, target.versionName, target.versionCode)
            },
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        ApkDownloadProgress(task)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(secondary, primary).forEach { action ->
                Button(
                    modifier = Modifier.weight(1f),
                    enabled = enabled,
                    onClick = {
                        if (action.confirmation != null) confirming = action else onAction(action)
                    },
                    colors = if (action == primary) ButtonDefaults.buttonColorsPrimary() else ButtonDefaults.buttonColors(),
                    insideMargin = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                ) { Text(stringResource(action.label)) }
            }
        }
    }
    confirming?.let { action ->
        MiuixAlertDialog(
            onDismissRequest = { confirming = null },
            title = { Text(stringResource(action.label)) },
            text = { Text(stringResource(checkNotNull(action.confirmation), target.displayName)) },
            dismissButton = {
                MiuixDialogButton(onClick = { confirming = null }) { Text(stringResource(R.string.action_cancel)) }
            },
            confirmButton = {
                MiuixDialogButton(
                    enabled = enabled,
                    onClick = {
                        confirming = null
                        onAction(action)
                    },
                ) { Text(stringResource(R.string.action_confirm)) }
            },
        )
    }
}

@Composable
private fun ApkDownloadProgress(task: ApkDownloadTask) {
    val context = LocalContext.current
    val label = stringResource(
        when (task.status) {
            ApkDownloadStatus.PENDING -> R.string.apk_download_pending
            ApkDownloadStatus.RUNNING -> R.string.apk_download_running
            ApkDownloadStatus.WAITING -> R.string.apk_download_waiting
            ApkDownloadStatus.PAUSED -> R.string.apk_download_paused
            ApkDownloadStatus.COMPLETED -> R.string.apk_download_completed
            ApkDownloadStatus.FAILED -> R.string.download_failed
        },
    )
    val progress = task.progress
    val received = Formatter.formatShortFileSize(context, task.downloadedBytes)
    val size = when {
        task.status.isActive && progress != null -> stringResource(
            R.string.apk_download_progress,
            received,
            Formatter.formatShortFileSize(context, task.totalBytes),
            (progress * 100).toInt(),
        )
        task.downloadedBytes > 0 -> received
        else -> null
    }
    Text(
        text = if (size == null) label else "$label · $size",
        style = MiuixTheme.textStyles.body2,
        color = when (task.status) {
            ApkDownloadStatus.FAILED -> MiuixTheme.colorScheme.error
            ApkDownloadStatus.COMPLETED -> MiuixTheme.colorScheme.primary
            else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
        },
    )
    if (task.status.isActive) {
        if (progress != null) {
            LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
        } else if (task.status != ApkDownloadStatus.WAITING) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}
