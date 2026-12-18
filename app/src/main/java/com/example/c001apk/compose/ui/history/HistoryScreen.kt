package com.example.c001apk.compose.ui.history

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.component.MiuixToolbarIconButton
import com.example.c001apk.compose.ui.component.MiuixMoreMenu
import com.example.c001apk.compose.ui.component.MiuixMenuItem
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.MiuixDialogButton
import com.example.c001apk.compose.ui.component.MiuixAlertDialog as AlertDialog
import com.example.c001apk.compose.ui.component.MiuixScaffold as Scaffold
import com.example.c001apk.compose.ui.component.MiuixTopBar as TopAppBar
import com.example.c001apk.compose.util.ReportType
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import com.example.c001apk.compose.ui.component.MiuixIconVectors

/** Created by bggRGjQaUbCoE on 2024/6/17 */
enum class HistoryType {
    FAV,
    HISTORY,
}

@Composable
fun HistoryScreen(
    onBackClick: () -> Unit,
    onViewUser: (String) -> Unit,
    onReport: (String, ReportType) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onViewFeed: (String, Boolean) -> Unit,
    onCopyText: (String?) -> Unit,
) {

    val viewModel =
        hiltViewModel<HistoryViewModel, HistoryViewModel.ViewModelFactory>(key = HistoryType.HISTORY.name) { factory ->
            factory.create(HistoryType.HISTORY)
        }
    val dataList by viewModel.dataList.collectAsStateWithLifecycle(initialValue = emptyList())

    var cloudSelected by rememberSaveable { mutableStateOf(false) }
    var sourceMenu by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Start + WindowInsetsSides.Top),
                navigationIcon = { BackButton { onBackClick() } },
                title = stringResource(R.string.profile_history),
                actions = {
                    AnimatedVisibility(
                        visible = !cloudSelected,
                        enter = fadeIn(), exit = fadeOut(),
                    ) {
                        MiuixToolbarIconButton(onClick = { showClearDialog = true }, enabled = dataList.isNotEmpty()) {
                            Icon(MiuixIconVectors.delete, contentDescription = stringResource(R.string.history_clear))
                        }
                    }
                    MiuixMoreMenu(expanded = sourceMenu, onExpandedChange = { sourceMenu = it }) {
                        listOf(false to stringResource(R.string.history_local), true to stringResource(R.string.history_cloud)).forEach { (cloud, label) ->
                            val selected = cloudSelected == cloud
                            MiuixMenuItem(
                                text = { Text(label) },
                                isSelected = selected,
                                onClick = {
                                    cloudSelected = cloud
                                    sourceMenu = false
                                    showClearDialog = false
                                },
                            )
                        }
                    }
                },
            )
        },
    ) { paddingValues ->
        if (cloudSelected) {
            CloudHistoryList(paddingValues, onOpenLink)
        } else {
            LocalHistoryList(
                records = dataList, padding = paddingValues,
                onViewFeed = onViewFeed, onViewUser = onViewUser, onCopyText = onCopyText,
                onDelete = viewModel::delete, onBlockUser = viewModel::blockUser, onReport = onReport,
            )
        }
    }

    if (!cloudSelected && showClearDialog) {
        HistoryClearDialog(
            type = HistoryType.HISTORY,
            onDismiss = { showClearDialog = false },
            onClear = viewModel::clearAll,
        )
    }
}

@Composable
internal fun HistoryClearDialog(
    type: HistoryType,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    @StringRes titleRes: Int =
        if (type == HistoryType.HISTORY) R.string.history_clear_title else R.string.favorites_clear_title,
    @StringRes summaryRes: Int =
        if (type == HistoryType.HISTORY) R.string.history_clear_summary else R.string.favorites_clear_summary,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            MiuixDialogButton(
                destructive = true,
                onClick = {
                    onDismiss()
                    onClear()
                },
            ) { Text(stringResource(R.string.action_clear)) }
        },
        dismissButton = {
            MiuixDialogButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
        title = { Text(stringResource(titleRes)) },
        text = { Text(stringResource(summaryRes)) },
    )
}
