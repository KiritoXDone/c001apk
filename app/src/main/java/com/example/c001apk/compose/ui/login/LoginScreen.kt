package com.example.c001apk.compose.ui.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.constant.Constants.EMPTY_STRING
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.MiuixActionButton as TextButton
import com.example.c001apk.compose.ui.component.MiuixScaffold as Scaffold
import com.example.c001apk.compose.ui.component.MiuixTopBar as TopAppBar
import com.example.c001apk.compose.util.createRandomNumber
import com.example.c001apk.compose.util.makeToast
import top.yukonga.miuix.kmp.basic.Button as FilledTonalButton
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import com.example.c001apk.compose.ui.component.MiuixIconVectors

/** Created by bggRGjQaUbCoE on 2024/6/10 */
@Composable
fun LoginScreen(
    onBackClick: () -> Unit,
    onWebLogin: () -> Unit,
) {

    val viewModel = hiltViewModel<LoginViewModel>()

    val context = LocalContext.current
    val resources = LocalResources.current
    val layoutDirection = LocalLayoutDirection.current
    val prefs = LocalUserPreferences.current
    val initialAccountRevision = remember { prefs.accountRevision }
    val account = remember { TextFieldState() }
    val password = remember { TextFieldState() }
    val captcha = remember { TextFieldState() }
    var passwordHidden by remember { mutableStateOf(true) }

    fun onLogin() {
        if (account.text.isNotEmpty() && password.text.isNotEmpty()) {
            context.makeToast(resources.getString(R.string.login_progress))
            viewModel.loginData["submit"] = "1"
            viewModel.loginData["randomNumber"] = createRandomNumber()
            viewModel.loginData["requestHash"] = viewModel.requestHash
            viewModel.loginData["login"] = account.text.toString()
            viewModel.loginData["password"] = password.text.toString()
            viewModel.loginData["captcha"] = captcha.text.toString()
            viewModel.loginData["code"] = EMPTY_STRING
            viewModel.onLogin()
        } else {
            context.makeToast(resources.getString(R.string.login_empty))
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                windowInsets =
                    WindowInsets.systemBars.only(WindowInsetsSides.Start + WindowInsetsSides.Top),
                navigationIcon = {
                    BackButton { onBackClick() }
                },
                title = stringResource(R.string.login_title),
                actions = {
                    TextButton(
                        onClick = onWebLogin,
                        modifier = Modifier.padding(end = 20.dp),
                    ) {
                        Text(text = stringResource(R.string.login_web))
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier =
                Modifier.padding(
                    top = paddingValues.calculateTopPadding(),
                    start = paddingValues.calculateLeftPadding(layoutDirection),
                ),
        ) {
            HorizontalDivider()

            TextField(
                state = account,
                lineLimits = TextFieldLineLimits.SingleLine,
                label = stringResource(R.string.login_account),
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp).padding(horizontal = 20.dp),
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next,
                    ),
                trailingIcon = {
                    AnimatedVisibility(
                        visible = account.text.isNotEmpty(),
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        IconButton(
                            onClick = {
                                account.clearText()
                            },
                        ) {
                            Icon(
                                imageVector = MiuixIconVectors.close1,
                                contentDescription = stringResource(R.string.action_clear),
                            )
                        }
                    }
                },
            )
            LoginPasswordField(
                state = password,
                isPasswordHidden = passwordHidden,
                onTogglePasswordVisibility = { passwordHidden = !passwordHidden },
                onLogin = ::onLogin,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 5.dp),
            )
            AnimatedVisibility(
                visible = viewModel.captchaImg != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(IntrinsicSize.Min)
                            .padding(top = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    viewModel.captchaImg?.let { bitmap ->
                        val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = null,
                            modifier =
                                Modifier.weight(1f).clickable {
                                    viewModel.onGetCaptcha()
                                },
                        )
                    }
                    TextField(
                        state = captcha,
                        modifier = Modifier.weight(1f),
                        lineLimits = TextFieldLineLimits.SingleLine,
                        trailingIcon = {
                            AnimatedVisibility(
                                visible = captcha.text.isNotEmpty(),
                                enter = fadeIn(),
                                exit = fadeOut(),
                            ) {
                                IconButton(
                                    onClick = {
                                        captcha.clearText()
                                    },
                                ) {
                                    Icon(
                                        imageVector = MiuixIconVectors.close1,
                                        contentDescription = stringResource(R.string.action_clear),
                                    )
                                }
                            }
                        },
                    )
                }
            }

            FilledTonalButton(
                enabled = viewModel.requestHash.isNotEmpty(),
                onClick = {
                    onLogin()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 5.dp),
            ) {
                Text(text = stringResource(R.string.login_title))
            }
        }
    }

    LaunchedEffect(prefs.accountRevision) {
        if (prefs.accountRevision != initialAccountRevision) {
            onBackClick()
        }
    }

    val toastText = viewModel.toastText
    LaunchedEffect(toastText) {
        toastText?.let {
            context.makeToast(it)
            viewModel.reset()
        }
    }
}
