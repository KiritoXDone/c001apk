package com.example.c001apk.compose.ui.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.main.AppNavigator
import com.example.c001apk.compose.ui.main.AppDestination
import com.example.c001apk.compose.logic.update.AppUpdates
import com.example.c001apk.compose.ui.component.*
import com.example.c001apk.compose.ui.component.settings.*
import com.example.c001apk.compose.util.makeToast
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import top.yukonga.miuix.kmp.basic.*
import com.example.c001apk.compose.ui.component.MiuixIconVectors

@HiltViewModel class AppUpdateViewModel @Inject constructor(val updates: AppUpdates) : ViewModel()

private fun Context.openUpdate(url: String, fallback: String = url) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallback)))
        } catch (_: Exception) {
            makeToast(getString(R.string.update_cannot_open))
        }
    }
}

@Composable
fun AppUpdateHost(navigator: AppNavigator, model: AppUpdateViewModel = hiltViewModel()) {
    val state by model.updates.state.collectAsStateWithLifecycle()
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(Unit) { model.updates.coldStart() }
    // Queue an automatic result until the home page is in the foreground; verification activities
    // pause this host.
    if (
        !lifecycle.isAtLeast(Lifecycle.State.RESUMED) ||
            (!state.manual && navigator.currentDestination != AppDestination.Main)
    )
        return
    val release = state.release
    if (release != null) {
        var isMenuExpanded by remember { mutableStateOf(false) }
        var isMenuHeldDown by remember { mutableStateOf(false) }
        val skippedMessage = stringResource(R.string.update_skipped, release.version)
        MiuixAlertDialog(
            onDismissRequest = { model.updates.dismiss() },
            title = { Text(stringResource(R.string.update_new_version, release.version)) },
            titleActions = {
                val close = checkNotNull(LocalDialogClose.current)
                Box {
                    IconButton(
                        onClick = {
                            isMenuHeldDown = true
                            isMenuExpanded = true
                        },
                        holdDownState = isMenuHeldDown,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(MiuixIconVectors.more, stringResource(R.string.update_more), Modifier.size(24.dp))
                    }
                    MiuixMenu(
                        expanded = isMenuExpanded,
                        onDismissRequest = { isMenuExpanded = false },
                        alignment = PopupPositionProvider.Align.End,
                        onDismissFinished = { isMenuHeldDown = false },
                    ) {
                        MiuixMenuItem(
                            text = { Text(stringResource(R.string.update_view_page)) },
                            onClick = { isMenuExpanded = false; context.openUpdate(release.page) },
                        )
                        MiuixMenuItem(
                            text = { Text(stringResource(R.string.update_skip_version)) },
                            onClick = {
                                isMenuExpanded = false
                                close { model.updates.dismiss(skip = true); context.makeToast(skippedMessage) }
                            },
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (release.publishedAt.isNotEmpty())
                        Text(
                            stringResource(
                                R.string.update_published_at,
                                release.publishedAt.replace('T', ' ').removeSuffix("Z"),
                            ),
                        )
                    RichPostText(
                        text = release.notes.ifBlank { stringResource(R.string.update_notes_empty) },
                        explicit = true,
                        coolapk = false,
                        selectable = true,
                        onOpenLink = { url, _ -> context.openUpdate(url) },
                    )
                }
            },
            dismissButton = {
                MiuixDialogButton(onClick = { model.updates.dismiss() }) { Text(stringResource(android.R.string.cancel)) }
            },
            confirmButton = {
                MiuixDialogButton(
                    onClick = {
                        context.openUpdate(release.download ?: release.page, release.page)
                        model.updates.dismiss()
                    },
                ) {
                    Text(stringResource(R.string.update_title))
                }
            },
        )
    } else
        state.message?.let { message ->
            MiuixAlertDialog(
                onDismissRequest = { model.updates.dismiss() },
                title = { Text(stringResource(R.string.update_check_title)) },
                text = { Text(message) },
                confirmButton = {
                    MiuixDialogButton(onClick = { model.updates.dismiss() }) { Text(stringResource(R.string.action_cancel)) }
                },
            )
        }
}

@Composable
fun AppUpdateSettings(model: AppUpdateViewModel = hiltViewModel()) {
    val prefs by model.updates.preferences.collectAsStateWithLifecycle()
    val state by model.updates.state.collectAsStateWithLifecycle()
    SwitchListItem(
        value = prefs.automatic,
        leadingImageVector = MiuixIconVectors.update,
        headlineText = stringResource(R.string.update_auto_check),
        supportingText = stringResource(R.string.update_auto_check_summary),
        onValueChanged = model.updates::setAutomatic,
    )
    SwitchListItem(
        value = prefs.includeBeta,
        leadingImageVector = MiuixIconVectors.tags,
        headlineText = stringResource(R.string.update_include_beta),
        onValueChanged = model.updates::setIncludeBeta,
    )
    BasicListItem(
        headlineText =
            if (state.checking) stringResource(R.string.update_checking)
            else stringResource(R.string.update_check),
        leadingImageVector = MiuixIconVectors.refresh,
        enabled = !state.checking,
        onClick = { model.updates.check() },
    )
}
