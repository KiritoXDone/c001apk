package com.example.c001apk.compose.ui.update

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.BuildConfig
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.update.AppUpdates
import com.example.c001apk.compose.logic.update.ReleaseInfo
import com.example.c001apk.compose.logic.update.UpdateInstaller
import com.example.c001apk.compose.logic.update.UpdateState
import com.example.c001apk.compose.logic.update.UpdateStatus
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.MiuixMenu
import com.example.c001apk.compose.ui.component.MiuixMenuItem
import com.example.c001apk.compose.ui.component.settings.BasicListItem
import com.example.c001apk.compose.ui.component.settings.SwitchListItem
import com.example.c001apk.compose.util.makeToast
import com.example.c001apk.compose.util.openInBrowser
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import top.yukonga.miuix.kmp.basic.Text

@HiltViewModel
class AppUpdateViewModel @Inject constructor(
    val updates: AppUpdates,
    val installer: UpdateInstaller,
) : ViewModel()

@Composable
fun AppUpdateHost(model: AppUpdateViewModel = hiltViewModel()) {
    val updates = model.updates
    val state by updates.state.collectAsStateWithLifecycle()
    val download by updates.download.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) model.installer.display()
    }
    LaunchedEffect(Unit) { updates.coldStart() }
    UpdateDialogHost(state.release) { release, visible, onDismissFinished ->
        val matching = download.takeIf { it.matches(release) } ?: UpdateState()
        val cannotOpen = stringResource(R.string.update_cannot_open)
        if (release.asset == null) {
            val missingAsset = stringResource(R.string.update_missing_asset)
            LaunchedEffect(release) { context.makeToast(missingAsset) }
        }
        key(release) {
            AppUpdateDialog(
                release = release,
                visible = visible,
                onDismissFinished = onDismissFinished,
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
                onOpenGitHub = {
                    // 跳转项目主页点 Star 后保留更新弹窗，方便用户返回后继续更新。
                    context.openInBrowser("https://github.com/${BuildConfig.UPDATE_REPOSITORY}")
                },
                onDismiss = { updates.dismiss() },
            )
        }
    }
}

// 业务状态立即关闭，窗口在退出动画结束后释放内容。
@Composable
internal fun UpdateDialogHost(
    release: ReleaseInfo?,
    content: @Composable (ReleaseInfo, Boolean, () -> Unit) -> Unit,
) {
    var retained by remember { mutableStateOf(release) }
    val latest by rememberUpdatedState(release)
    val current = release ?: retained ?: return
    SideEffect { if (release != null) retained = release }
    content(current, release != null) {
        if (latest == null) retained = null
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
    val candidate = state.available
    BasicListItem(
        modifier = Modifier.testTag("item_settings_about_check_updates"),
        headlineText = stringResource(R.string.update_check),
        supportingText = when {
            state.starting -> stringResource(R.string.update_progress, 0)
            download.status == UpdateStatus.VERIFYING -> stringResource(R.string.update_verifying)
            download.busy -> stringResource(R.string.update_progress, download.percent)
            state.checking -> stringResource(R.string.update_checking)
            candidate != null -> listOfNotNull(
                stringResource(R.string.update_status_available, candidate.version),
                candidate.takeUnless { ready != null && download.matches(it) }?.asset?.let {
                    stringResource(R.string.update_size, Formatter.formatFileSize(context, it.sizeBytes))
                },
            ).joinToString("\n")
            else -> state.message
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
    UpdateChannelMenu(prefs.includeBeta, updates::setIncludeBeta)
    Box(Modifier.testTag("switch_settings_about_check_updates_on_startup")) {
        SwitchListItem(
            value = prefs.automatic,
            leadingImageVector = MiuixIconVectors.update,
            headlineText = stringResource(R.string.update_auto_check),
            supportingText = stringResource(R.string.update_auto_check_summary),
            onValueChanged = updates::setAutomatic,
        )
    }
    BasicListItem(
        headlineText = stringResource(R.string.apk_downloads),
        leadingImageVector = MiuixIconVectors.download,
        onClick = onViewDownloads,
    )
}

@Composable
internal fun UpdateChannelMenu(includeBeta: Boolean, onSelected: (Boolean) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val stable = stringResource(R.string.update_channel_stable)
    val beta = stringResource(R.string.update_channel_test)
    BasicListItem(
        modifier = Modifier.testTag("item_settings_about_update_channel"),
        headlineText = stringResource(R.string.update_channel_title),
        leadingImageVector = MiuixIconVectors.tags,
        holdDownState = expanded,
        onClick = { expanded = true },
        trailingContent = {
            Box {
                Text(if (includeBeta) beta else stable)
                MiuixMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    positionProvider = UpdateMenuPosition,
                ) {
                    listOf(false, true).forEach { test ->
                        val channel = if (test) "test" else "stable"
                        MiuixMenuItem(
                            modifier = Modifier.testTag("option_settings_about_update_channel_$channel"),
                            text = { Text(if (test) beta else stable) },
                            isSelected = includeBeta == test,
                            onClick = {
                                expanded = false
                                onSelected(test)
                            },
                        )
                    }
                }
            }
        },
    )
}
