package com.example.c001apk.compose.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.component.settings.BasicListItem
import com.example.c001apk.compose.ui.component.settings.PreferenceGroup
import com.example.c001apk.compose.ui.component.settings.SwitchListItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.GridView
import top.yukonga.miuix.kmp.icon.glass.ListView
import top.yukonga.miuix.kmp.icon.glass.Slideshow
import top.yukonga.miuix.kmp.icon.glass.Smile
import top.yukonga.miuix.kmp.icon.glass.Tags

@Composable
internal fun HomeContentPreferences(
    showCarousel: Boolean,
    showChannels: Boolean,
    showTopics: Boolean,
    showEmoji: Boolean,
    onHomeTabsClick: () -> Unit,
    onShowCarousel: (Boolean) -> Unit,
    onShowChannels: (Boolean) -> Unit,
    onShowTopics: (Boolean) -> Unit,
    onShowEmoji: (Boolean) -> Unit,
) {
    PreferenceGroup(title = stringResource(R.string.settings_group_home_content)) {
        BasicListItem(
            leadingImageVector = MiuixIcons.Glass.ListView,
            headlineText = stringResource(R.string.settings_home_tabs),
            supportingText = stringResource(R.string.settings_home_tabs_summary),
            onClick = onHomeTabsClick,
        )
        SwitchListItem(
            value = showCarousel,
            leadingImageVector = MiuixIcons.Glass.Slideshow,
            headlineText = stringResource(R.string.settings_show_carousel),
            supportingText = stringResource(R.string.settings_show_carousel_summary),
            onValueChanged = onShowCarousel,
        )
        SwitchListItem(
            value = showChannels,
            leadingImageVector = MiuixIcons.Glass.GridView,
            headlineText = stringResource(R.string.settings_show_channels),
            supportingText = stringResource(R.string.settings_show_channels_summary),
            onValueChanged = onShowChannels,
        )
        SwitchListItem(
            value = showTopics,
            leadingImageVector = MiuixIcons.Glass.Tags,
            headlineText = stringResource(R.string.settings_show_topics),
            supportingText = stringResource(R.string.settings_show_topics_summary),
            onValueChanged = onShowTopics,
        )
        SwitchListItem(
            value = showEmoji,
            leadingImageVector = MiuixIcons.Glass.Smile,
            headlineText = stringResource(R.string.settings_show_emoji),
            supportingText = stringResource(R.string.settings_show_emoji_summary),
            onValueChanged = onShowEmoji,
        )
    }
}
