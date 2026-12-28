package com.example.c001apk.compose.ui.user

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.component.LocalDialogClose
import com.example.c001apk.compose.ui.component.MiuixAlertDialog
import com.example.c001apk.compose.ui.component.MiuixDialogButton
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun EditUserRemarkButton(uid: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = modifier.testTag("edit_remark_$uid")) {
        Icon(MiuixIconVectors.edit, stringResource(R.string.user_remark_edit), Modifier.size(22.dp))
    }
}

@Composable
internal fun EditUserRemarkDialog(uid: String, username: String, onDismiss: () -> Unit) {
    val prefs = LocalUserPreferences.current
    val model = hiltViewModel<UserRemarkViewModel>(key = "remark:${prefs.accountRevision}")
    val remarks by model.remarks.collectAsStateWithLifecycle()
    val current = remarks?.takeIf { it.accountRevision == prefs.accountRevision && it.ownerUid == prefs.uid }
    UserRemarkDialog(
        username = username,
        initial = current?.state ?: LoadingState.Loading,
        uid = uid,
        saveState = model.saveState,
        onRetry = model::retry,
        onSave = { model.save(uid, it) },
        onDismiss = {
            model.reset()
            onDismiss()
        },
    )
}

@Composable
internal fun UserRemarkDialog(
    username: String,
    uid: String,
    initial: LoadingState<Map<String, String>>,
    saveState: LoadingState<Unit>,
    onRetry: () -> Unit,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val original = (initial as? LoadingState.Success)?.response?.get(uid).orEmpty()
    val field = if (initial is LoadingState.Success) rememberTextFieldState(original) else null
    val name = field?.text?.toString()?.trim().orEmpty()
    val isSaving = saveState == LoadingState.Loading || saveState is LoadingState.Success
    val isValid = name.codePointCount(0, name.length) < 15 &&
        name.firstOrNull()?.let { it == '_' || it.isDigit() } != true
    val canSave = field != null && isValid && !isSaving && name != original
    MiuixAlertDialog(
        onDismissRequest = onDismiss,
        dismissEnabled = !isSaving,
        title = { Text(stringResource(R.string.user_remark_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = username.ifBlank { "UID $uid" },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (field != null) {
                    TextField(
                        state = field,
                        modifier = Modifier.fillMaxWidth().testTag("user_remark_input"),
                        label = stringResource(R.string.user_remark_name),
                        useLabelAsPlaceholder = true,
                        enabled = !isSaving,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        onKeyboardAction = { if (canSave) onSave(name) },
                    )
                    Text(
                        text = stringResource(if (isValid) R.string.user_remark_hint else R.string.user_remark_invalid),
                        style = MiuixTheme.textStyles.footnote1,
                        color = if (isValid) MiuixTheme.colorScheme.onSurfaceVariantSummary else MiuixTheme.colorScheme.error,
                    )
                } else if (initial is LoadingState.Error) {
                    Text(initial.errMsg, color = MiuixTheme.colorScheme.error)
                } else {
                    InfiniteProgressIndicator()
                }
                if (saveState is LoadingState.Error) Text(saveState.errMsg, color = MiuixTheme.colorScheme.error)
            }
        },
        dismissButton = {
            MiuixDialogButton(onClick = onDismiss, enabled = !isSaving) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            val close = checkNotNull(LocalDialogClose.current)
            LaunchedEffect(saveState) {
                if (saveState is LoadingState.Success) close(onDismiss)
            }
            if (initial is LoadingState.Error) {
                MiuixDialogButton(onClick = onRetry, dismissOnClick = false) {
                    Text(stringResource(R.string.action_retry))
                }
            } else {
                MiuixDialogButton(
                    onClick = { onSave(name) },
                    enabled = canSave,
                    dismissOnClick = false,
                    modifier = Modifier.testTag("user_remark_save"),
                ) {
                    Text(stringResource(if (isSaving) R.string.status_saving else R.string.action_save))
                }
            }
        },
    )
}
