package com.example.c001apk.compose.ui.message

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.accounts.SavedAccount
import com.example.c001apk.compose.ui.accounts.AccountsViewModel
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.GroupedListItem
import com.example.c001apk.compose.ui.component.MiuixBottomSheet
import com.example.c001apk.compose.ui.component.UserLevelBadge
import com.example.c001apk.compose.ui.component.settings.BasicListItem
import com.example.c001apk.compose.ui.component.settings.PreferenceGroup
import com.example.c001apk.compose.ui.component.settings.PreferenceSpacing
import com.example.c001apk.compose.util.decodeCookieValue
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.AddCircle
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.icon.glass.ContactsBook
import top.yukonga.miuix.kmp.icon.glass.ContactsCircle
import top.yukonga.miuix.kmp.icon.glass.Ok
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ProfileAccountPill(account: ProfileAccount?, onClick: () -> Unit) {
    val name = account?.name?.takeIf(String::isNotBlank)
        ?: stringResource(if (account == null) R.string.accounts_guest else R.string.accounts_default_name)
    Row(
        modifier = Modifier.testTag("profile_header").heightIn(min = 48.dp).clip(CircleShape)
            .clickable(
                onClickLabel = stringResource(R.string.accounts_switch),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(end = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileAvatar(account?.avatar.orEmpty(), 36.dp)
        Text(
            text = name,
            modifier = Modifier.weight(1f, fill = false),
            style = MiuixTheme.textStyles.headline2,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        account?.level?.takeIf(String::isNotBlank)?.let {
            UserLevelBadge(it, Modifier.testTag("profile_level"))
        }
        Icon(
            MiuixIcons.Glass.ChevronForward,
            contentDescription = null,
            modifier = Modifier.size(13.dp).rotate(90f),
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
internal fun ProfileAccountSwitcher(
    accounts: List<SavedAccount>,
    accountId: String?,
    onDismiss: () -> Unit,
    onLogin: () -> Unit,
    onManageAccounts: () -> Unit,
) {
    val model = hiltViewModel<AccountsViewModel>()
    val closeAndLogin = {
        onDismiss()
        onLogin()
    }
    MiuixBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 448.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 12.dp),
        ) {
            item("title") {
                Text(
                    stringResource(R.string.accounts_switch),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    style = MiuixTheme.textStyles.title4,
                )
            }
            itemsIndexed(accounts, key = { _, account -> account.uid }) { index, account ->
                val isCurrent = account.uid == accountId
                GroupedListItem(
                    first = index == 0,
                    last = index == accounts.lastIndex,
                ) {
                    BasicComponent(
                        modifier = Modifier.testTag("profile_switch_saved_account"),
                        title = decodeCookieValue(account.username).ifBlank {
                            stringResource(R.string.accounts_default_name)
                        },
                        summary = when {
                            account.needsLogin -> stringResource(R.string.accounts_expired)
                            isCurrent -> stringResource(R.string.accounts_current)
                            else -> null
                        },
                        startAction = { ProfileAvatar(account.avatar, 40.dp) },
                        endActions = {
                            if (isCurrent) {
                                Icon(MiuixIcons.Glass.Ok, contentDescription = null, tint = MiuixTheme.colorScheme.primary)
                            }
                        },
                        enabled = !model.busy,
                        onClick = {
                            when {
                                account.needsLogin -> closeAndLogin()
                                isCurrent -> onDismiss()
                                else -> model.switch(account.uid)
                            }
                        },
                    )
                }
            }
            item("actions") {
                PreferenceSpacing(horizontal = 12.dp, spacing = 0.dp) {
                    PreferenceGroup(modifier = Modifier.padding(top = if (accounts.isEmpty()) 0.dp else 12.dp)) {
                        BasicListItem(
                            modifier = Modifier.testTag("profile_switch_add_account"),
                            headlineText = stringResource(R.string.accounts_add),
                            leadingImageVector = MiuixIcons.Glass.AddCircle,
                            enabled = !model.busy,
                            onClick = closeAndLogin,
                        )
                        BasicListItem(
                            headlineText = stringResource(R.string.accounts_guest),
                            supportingText = if (accountId == null) stringResource(R.string.accounts_guest_active) else null,
                            leadingImageVector = MiuixIcons.Glass.ContactsCircle,
                            enabled = !model.busy && accountId != null,
                            onClick = model::guest,
                        )
                        BasicListItem(
                            headlineText = stringResource(R.string.settings_accounts),
                            leadingImageVector = MiuixIcons.Glass.ContactsBook,
                            enabled = !model.busy,
                            onClick = {
                                onDismiss()
                                onManageAccounts()
                            },
                        )
                    }
                }
                if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(16.dp))
                model.errorRes?.let {
                    Text(
                        stringResource(it),
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        color = MiuixTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileAvatar(url: String, size: Dp) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(colors.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            MiuixIcons.Glass.ContactsCircle,
            contentDescription = null,
            modifier = Modifier.size(size * 0.62f),
            tint = colors.onSecondaryContainer,
        )
        if (url.isNotBlank()) CoilLoader(modifier = Modifier.fillMaxSize(), url = url)
    }
}
