package com.example.c001apk.compose.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.mcp.McpServer
import com.example.c001apk.compose.logic.mcp.isCgnatIpv4
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.LocalDialogClose
import com.example.c001apk.compose.ui.component.MiuixAlertDialog as AlertDialog
import com.example.c001apk.compose.ui.component.MiuixDialogButton as DialogButton
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.MiuixScaffold as Scaffold
import com.example.c001apk.compose.ui.component.MiuixToolbarIconButton
import com.example.c001apk.compose.ui.component.MiuixTopBar as TopAppBar
import com.example.c001apk.compose.ui.component.TopBarScrollEffect
import com.example.c001apk.compose.ui.component.settings.BasicListItem
import com.example.c001apk.compose.ui.component.settings.PreferenceGroup
import com.example.c001apk.compose.ui.component.settings.PreferenceSpacing
import com.example.c001apk.compose.ui.component.settings.SwitchListItem
import com.example.c001apk.compose.util.makeToast
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun McpScreen(
    onBackClick: () -> Unit,
    viewModel: McpViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val layoutDirection = LocalLayoutDirection.current
    val listState = rememberLazyListState()

    var showPortDialog by remember { mutableStateOf(false) }
    var showResetTokenDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshRemoteAddresses()
    }

    LaunchedEffect(viewModel) {
        viewModel.toastMessages.collect { resId ->
            context.makeToast(resources.getString(resId))
        }
    }

    TopBarScrollEffect { listState.animateScrollToItem(0) }

    val locked = state.running || state.busy
    val errorRes = state.errorRes
    val enableSummary = when {
        errorRes != null -> stringResource(errorRes)
        state.running -> stringResource(R.string.mcp_status_running, state.localUrl)
        else -> stringResource(R.string.mcp_enable_summary)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    BackButton { onBackClick() }
                },
                title = stringResource(R.string.settings_mcp_server),
                actions = {
                    if (state.running && state.allowRemote) {
                        MiuixToolbarIconButton(onClick = viewModel::refreshRemoteAddresses) {
                            Icon(
                                MiuixIconVectors.refresh,
                                contentDescription = stringResource(R.string.menu_refresh),
                            )
                        }
                    }
                },
            )
        },
    ) { paddingValues ->
        PreferenceSpacing(horizontal = 16.dp, spacing = 12.dp) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().scrollEndHaptic(),
                contentPadding = PaddingValues(
                    top = paddingValues.calculateTopPadding() + 10.dp,
                    bottom = paddingValues.calculateBottomPadding() + 24.dp,
                    start = paddingValues.calculateLeftPadding(layoutDirection),
                    end = paddingValues.calculateRightPadding(layoutDirection),
                ),
            ) {
                item(key = "mcp_service") {
                    PreferenceGroup {
                        SwitchListItem(
                            value = state.running,
                            headlineText = stringResource(R.string.mcp_enable_title),
                            supportingText = enableSummary,
                            enabled = !state.busy,
                            onValueChanged = viewModel::setEnabled,
                        )
                        if (state.disablePersistPending && !state.running) {
                            BasicListItem(
                                leadingImageVector = MiuixIconVectors.refresh,
                                headlineText = stringResource(R.string.mcp_retry_save_disable),
                                enabled = !state.busy,
                                onClick = { viewModel.setEnabled(false) },
                            )
                        }
                        BasicListItem(
                            leadingImageVector = MiuixIconVectors.tune,
                            headlineText = stringResource(R.string.mcp_port_title),
                            supportingText = if (locked) stringResource(R.string.mcp_port_locked_summary) else null,
                            trailingContent = {
                                Text(
                                    text = state.port.toString(),
                                    style = MiuixTheme.textStyles.body2,
                                    color = if (locked) {
                                        MiuixTheme.colorScheme.disabledOnSecondaryVariant
                                    } else {
                                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    },
                                )
                            },
                            enabled = !locked,
                            onClick = if (locked) null else ({ showPortDialog = true }),
                        )
                        SwitchListItem(
                            value = state.allowLan,
                            leadingImageVector = MiuixIconVectors.desktop,
                            headlineText = stringResource(R.string.mcp_allow_lan_title),
                            supportingText = stringResource(R.string.mcp_allow_lan_summary),
                            enabled = !locked,
                            onValueChanged = viewModel::setAllowLan,
                        )
                        SwitchListItem(
                            value = state.allowCgnat,
                            leadingImageVector = MiuixIconVectors.link,
                            headlineText = stringResource(R.string.mcp_allow_cgnat_title),
                            supportingText = stringResource(R.string.mcp_allow_cgnat_summary),
                            enabled = !locked,
                            onValueChanged = viewModel::setAllowCgnat,
                        )
                    }
                }

                if (state.running) {
                    item(key = "mcp_connection") {
                        PreferenceGroup(title = stringResource(R.string.mcp_group_connection)) {
                            BasicListItem(
                                leadingImageVector = MiuixIconVectors.copy,
                                headlineText = stringResource(R.string.mcp_copy_config),
                                supportingText = stringResource(R.string.mcp_copy_local_summary),
                                onClick = { viewModel.copyConfig() },
                            )
                            if (state.allowRemote) {
                                if (state.remoteAddresses.isEmpty()) {
                                    val (emptyTitleRes, emptyHintRes) = when {
                                        state.allowLan && state.allowCgnat ->
                                            R.string.mcp_remote_unavailable to R.string.mcp_remote_refresh_hint
                                        state.allowCgnat ->
                                            R.string.mcp_cgnat_unavailable to R.string.mcp_cgnat_refresh_hint
                                        else ->
                                            R.string.mcp_lan_unavailable to R.string.mcp_lan_refresh_hint
                                    }
                                    BasicListItem(
                                        leadingImageVector = MiuixIconVectors.refresh,
                                        headlineText = stringResource(emptyTitleRes),
                                        supportingText = stringResource(emptyHintRes),
                                        onClick = viewModel::refreshRemoteAddresses,
                                    )
                                } else {
                                    state.remoteAddresses.forEach { host ->
                                        BasicListItem(
                                            leadingImageVector = MiuixIconVectors.link,
                                            headlineText = stringResource(
                                                if (isCgnatIpv4(host)) R.string.mcp_copy_cgnat_config
                                                else R.string.mcp_copy_lan_config,
                                            ),
                                            supportingText = state.remoteUrl(host),
                                            onClick = { viewModel.copyConfig(host) },
                                        )
                                    }
                                }
                            }
                            BasicListItem(
                                leadingImageVector = MiuixIconVectors.lock,
                                headlineText = stringResource(R.string.mcp_copy_token),
                                supportingText = stringResource(R.string.mcp_copy_token_summary),
                                onClick = viewModel::copyToken,
                            )
                            BasicListItem(
                                leadingImageVector = MiuixIconVectors.refresh,
                                headlineText = stringResource(R.string.mcp_reset_token),
                                onClick = { showResetTokenDialog = true },
                            )
                        }
                    }
                }

                item(key = "mcp_history") {
                    PreferenceGroup(title = stringResource(R.string.mcp_history_title)) {
                        if (state.history.isEmpty()) {
                            BasicListItem(
                                headlineText = stringResource(R.string.mcp_history_empty),
                                supportingText = stringResource(R.string.mcp_history_hint),
                            )
                        } else {
                            BasicListItem(
                                leadingImageVector = MiuixIconVectors.delete,
                                headlineText = stringResource(R.string.mcp_history_clear),
                                supportingText = stringResource(R.string.mcp_history_hint),
                                onClick = viewModel::clearHistory,
                            )
                            state.history.forEach { record ->
                                BasicListItem(
                                    headlineText = "${record.timeText} · ${record.toolName}",
                                    trailingContent = {
                                        Text(
                                            text = stringResource(
                                                if (record.succeeded) R.string.mcp_call_success
                                                else R.string.mcp_call_failed,
                                            ),
                                            style = MiuixTheme.textStyles.body2,
                                            color = if (record.succeeded) {
                                                MiuixTheme.colorScheme.primary
                                            } else {
                                                MiuixTheme.colorScheme.error
                                            },
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPortDialog) {
        McpPortDialog(
            currentPort = state.port,
            onDismiss = { showPortDialog = false },
            onSave = { port ->
                showPortDialog = false
                viewModel.setPort(port)
            },
        )
    }

    if (showResetTokenDialog) {
        AlertDialog(
            onDismissRequest = { showResetTokenDialog = false },
            title = {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(R.string.mcp_reset_token_confirm_title),
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                Text(text = stringResource(R.string.mcp_reset_token_confirm_body))
            },
            dismissButton = {
                DialogButton(onClick = { showResetTokenDialog = false }, primary = false) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                val close = checkNotNull(LocalDialogClose.current)
                DialogButton(
                    onClick = {
                        close {
                            showResetTokenDialog = false
                            viewModel.rotateToken()
                        }
                    },
                    dismissOnClick = false,
                ) {
                    Text(stringResource(R.string.menu_reset))
                }
            },
        )
    }
}

@Composable
private fun McpPortDialog(
    currentPort: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    val textState = rememberTextFieldState(currentPort.toString())
    val validPort = textState.text.toString().toIntOrNull()?.takeIf {
        it in McpServer.MIN_PORT..McpServer.MAX_PORT
    }
    val isValid = validPort != null

    fun submit(close: (() -> Unit) -> Unit) {
        if (validPort != null) {
            close { onSave(validPort) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.mcp_port_title),
                textAlign = TextAlign.Center,
            )
        },
        text = {
            val close = checkNotNull(LocalDialogClose.current)
            val focusRequester = remember { FocusRequester() }
            var laidOut by remember { mutableStateOf(false) }
            val windowFocused = LocalWindowInfo.current.isWindowFocused
            LaunchedEffect(laidOut, windowFocused) {
                if (laidOut && windowFocused) focusRequester.requestFocus()
            }
            Column(Modifier.fillMaxWidth()) {
                TextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onGloballyPositioned { laidOut = true },
                    state = textState,
                    inputTransformation = InputTransformation {
                        val digitsOnly = asCharSequence().all { it in '0'..'9' }
                        if (length > 5 || !digitsOnly) {
                            revertAllChanges()
                        }
                    },
                    label = McpServer.DEFAULT_PORT.toString(),
                    useLabelAsPlaceholder = true,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    onKeyboardAction = { submit(close) },
                )
                if (!isValid) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.mcp_port_validation_error),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        },
        dismissButton = {
            DialogButton(onClick = onDismiss, primary = false) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            val close = checkNotNull(LocalDialogClose.current)
            DialogButton(
                onClick = { submit(close) },
                enabled = isValid,
                dismissOnClick = false,
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
    )
}
