package com.example.c001apk.compose.ui.component.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.UserLevelBadge
import com.example.c001apk.compose.util.CookieUtil
import com.example.c001apk.compose.util.decodeCookieValue
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.ContactsCircle
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessageHeaderCard(
    modifier: Modifier = Modifier,
    isLogin: Boolean,
    userAvatar: String,
    userName: String,
    level: String,
    experience: String,
    nextLevelExperience: String,
    onLogin: () -> Unit,
    onViewUser: (String) -> Unit,
) {
    val headerDescription = stringResource(if (isLogin) R.string.profile_view_own else R.string.profile_login)
    Card(
        modifier = modifier.fillMaxWidth().testTag("profile_header").semantics(mergeDescendants = true) {
            role = Role.Button
            contentDescription = headerDescription
        },
        colors = CardDefaults.defaultColors(
            color = Color.Transparent,
            contentColor = MiuixTheme.colorScheme.onSurface,
        ),
        onClick = { if (isLogin) onViewUser(CookieUtil.uid) else onLogin() },
        showIndication = true,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = ProfileLayoutDefaults.ContentPadding)
                .padding(vertical = ProfileLayoutDefaults.HeaderContentSpacing),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ProfileLayoutDefaults.HeaderContentSpacing),
        ) {
            Box(
                Modifier.size(ProfileLayoutDefaults.AvatarSize)
                    .squircleBackground(
                        MiuixTheme.colorScheme.secondaryContainer,
                        ProfileLayoutDefaults.AvatarCornerRadius,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    MiuixIcons.Glass.ContactsCircle,
                    null,
                    Modifier.size(32.dp),
                    tint = MiuixTheme.colorScheme.onSecondaryContainer,
                )
                if (isLogin)
                    CoilLoader(
                        url = userAvatar,
                        modifier = Modifier.fillMaxSize()
                            .squircleClip(ProfileLayoutDefaults.AvatarCornerRadius),
                    )
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(
                    ProfileLayoutDefaults.ItemSpacing,
                    Alignment.CenterHorizontally,
                ),
                verticalArrangement = Arrangement.spacedBy(ProfileLayoutDefaults.ItemSpacing),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (isLogin) decodeCookieValue(userName) else stringResource(R.string.profile_login),
                    fontSize = ProfileLayoutDefaults.UserNameFontSize,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                if (isLogin) {
                    UserLevelBadge(
                        level = level.ifBlank { "0" },
                        modifier = Modifier.testTag("profile_level"),
                    )
                }
            }
            if (isLogin) {
                MessageExperienceSummary(
                    level = level,
                    experience = experience,
                    nextLevelExperience = nextLevelExperience,
                )
            } else {
                Text(
                    stringResource(R.string.profile_login_summary),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun MessageExperienceSummary(
    level: String,
    experience: String,
    nextLevelExperience: String,
) {
    val currentExperience = experience.toLongOrNull() ?: 0L
    val requiredExperience = nextLevelExperience.toLongOrNull() ?: 0L
    val nextLevel = level.toIntOrNull()?.plus(1)
    Text(
        if (requiredExperience > currentExperience && nextLevel != null) {
            stringResource(R.string.profile_experience_remaining, requiredExperience - currentExperience, nextLevel)
        } else {
            stringResource(R.string.profile_experience, experience.ifBlank { "0" }, nextLevelExperience.ifBlank { "0" })
        },
        modifier = Modifier.testTag("profile_experience"),
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        textAlign = TextAlign.Center,
    )
}
