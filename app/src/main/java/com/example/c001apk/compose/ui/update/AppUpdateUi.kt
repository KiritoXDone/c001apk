package com.example.c001apk.compose.ui.update

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.update.AppUpdates
import com.example.c001apk.compose.logic.update.UpdateInstaller
import com.example.c001apk.compose.logic.update.UpdateState
import com.example.c001apk.compose.logic.update.UpdateStatus
import com.example.c001apk.compose.ui.component.MiuixAlertDialog
import com.example.c001apk.compose.ui.component.MiuixDialogButton
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.settings.BasicListItem
import com.example.c001apk.compose.ui.component.settings.SwitchListItem
import com.example.c001apk.compose.ui.main.AppDestination
import com.example.c001apk.compose.ui.main.AppNavigator
import com.example.c001apk.compose.util.makeToast
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import top.yukonga.miuix.kmp.basic.Text

@HiltViewModel
class AppUpdateViewModel @Inject constructor(
    val updates: AppUpdates,
    val installer: UpdateInstaller,
) : ViewModel()

@Composable
fun AppUpdateHost(navigator: AppNavigator, model: AppUpdateViewModel = hiltViewModel()) {
    val updates = model.updates
    val state by updates.state.collectAsStateWithLifecycle()
    val download by updates.download.collectAsStateWithLifecycle()
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) model.installer.display()
    }
    LaunchedEffect(Unit) { updates.coldStart() }
    if (!lifecycle.isAtLeast(Lifecycle.State.RESUMED) || !state.manual && navigator.currentDestination != AppDestination.Main) return
    val release = state.release
    if (release != null) {
        val matching = download.takeIf { it.matches(release) } ?: UpdateState()
        val cannotOpen = stringResource(R.string.update_cannot_open)
        if (release.asset == null) {
            val missingAsset = stringResource(R.string.update_missing_asset)
            LaunchedEffect(release) { context.makeToast(missingAsset) }
        }
        key(release) {
            AppUpdateDialog(
                release = release,
                download = matching,
                starting = state.starting,
                onConfirm = {
                    when {
                        matching.ready -> updates.install(release)
                        matching.status == UpdateStatus.DOWNLOADING -> updates.cancelDownload(matching.downloadId)
                        else -> {
                            if (updates.startDownload(release) && Build.VERSION.SDK_INT >= 33 &&
                                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
                                updates.shouldAskForNotifications()
                            ) {
                                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    }
                },
                onIgnore = { updates.dismiss(skip = true) },
                onOpenRelease = {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, release.page.toUri()))
                        updates.dismiss()
                    } catch (_: RuntimeException) {
                        context.makeToast(cannotOpen)
                    }
                },
                onDismiss = { updates.dismiss() },
            )
        }
    } else {
        state.message?.let { message ->
            MiuixAlertDialog(
                onDismissRequest = { updates.dismiss() },
                title = { Text(stringResource(R.string.update_check_title)) },
                text = { Text(message) },
                confirmButton = {
                    MiuixDialogButton(onClick = { updates.dismiss() }) { Text(stringResource(R.string.update_got_it)) }
                },
            )
        }
    }
}

@Composable
fun AppUpdateSettings(onViewDownloads: () -> Unit, model: AppUpdateViewModel = hiltViewModel()) {
    val updates = model.updates
    val prefs by updates.preferences.collectAsStateWithLifecycle()
    val state by updates.state.collectAsStateWithLifecycle()
    val download by updates.download.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val ready = download.release.takeIf { download.ready }
    val candidate = state.available?.takeUnless { ready != null && download.matches(it) }
    BasicListItem(
        modifier = Modifier.testTag("item_settings_about_check_updates"),
        headlineText = stringResource(if (state.checking) R.string.update_checking else R.string.update_check),
        supportingText = when {
            download.status == UpdateStatus.VERIFYING -> stringResource(R.string.update_verifying)
            download.busy -> stringResource(R.string.update_progress, download.percent)
            state.starting -> stringResource(R.string.update_progress, 0)
            candidate != null -> listOfNotNull(
                stringResource(R.string.update_new_version, candidate.version),
                candidate.asset?.let { stringResource(R.string.update_size, Formatter.formatFileSize(context, it.sizeBytes)) },
            ).joinToString("\n")
            else -> null
        },
        leadingImageVector = MiuixIconVectors.refresh,
        enabled = !state.checking && !state.starting,
        onClick = { updates.check() },
    )
    if (ready != null && !state.starting) {
        BasicListItem(
            modifier = Modifier.testTag("item_settings_about_downloaded_update"),
            headlineText = stringResource(R.string.update_notification_title, ready.version),
            supportingText = listOfNotNull(
                ready.asset?.let { stringResource(R.string.update_size, Formatter.formatFileSize(context, it.sizeBytes)) },
                stringResource(R.string.update_download_ready),
            ).joinToString("\n"),
            leadingImageVector = MiuixIconVectors.update,
            onClick = updates::showDownload,
        )
    }
    SwitchListItem(
        value = prefs.includeBeta,
        leadingImageVector = MiuixIconVectors.tags,
        headlineText = stringResource(R.string.update_include_beta),
        onValueChanged = updates::setIncludeBeta,
    )
    SwitchListItem(
        value = prefs.automatic,
        leadingImageVector = MiuixIconVectors.update,
        headlineText = stringResource(R.string.update_auto_check),
        supportingText = stringResource(R.string.update_auto_check_summary),
        onValueChanged = updates::setAutomatic,
    )
    BasicListItem(
        headlineText = stringResource(R.string.apk_downloads),
        leadingImageVector = MiuixIconVectors.download,
        onClick = onViewDownloads,
    )
}
