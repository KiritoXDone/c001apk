package com.example.c001apk.compose.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.component.settings.BasicListItem
import com.example.c001apk.compose.ui.component.settings.PreferenceGroup
import com.example.c001apk.compose.ui.component.settings.SwitchListItem
import com.example.c001apk.compose.ui.component.MiuixIconVectors

@Composable
internal fun HomeContentPreferences(
    autoLoadHomeFeed: Boolean,
    showCarousel: Boolean,
    showChannels: Boolean,
    showTopics: Boolean,
    showEmoji: Boolean,
    foldLongFeeds: Boolean,
    onHomeTabsClick: () -> Unit,
    onAutoLoadHomeFeed: (Boolean) -> Unit,
    onShowCarousel: (Boolean) -> Unit,
    onShowChannels: (Boolean) -> Unit,
    onShowTopics: (Boolean) -> Unit,
    onShowEmoji: (Boolean) -> Unit,
    onFoldLongFeeds: (Boolean) -> Unit,
) {
    PreferenceGroup(title = stringResource(R.string.settings_group_home_content)) {
        BasicListItem(
            leadingImageVector = MiuixIconVectors.listView,
            headlineText = stringResource(R.string.settings_home_tabs),
            supportingText = stringResource(R.string.settings_home_tabs_summary),
            onClick = onHomeTabsClick,
        )
        SwitchListItem(
            value = autoLoadHomeFeed,
            leadingImageVector = MiuixIconVectors.refresh,
            headlineText = stringResource(R.string.settings_auto_load_home_feed),
            supportingText = stringResource(R.string.settings_auto_load_home_feed_summary),
            onValueChanged = onAutoLoadHomeFeed,
        )
        SwitchListItem(
            value = showCarousel,
            leadingImageVector = MiuixIconVectors.slideshow,
            headlineText = stringResource(R.string.settings_show_carousel),
            supportingText = stringResource(R.string.settings_show_carousel_summary),
            onValueChanged = onShowCarousel,
        )
        SwitchListItem(
            value = showChannels,
            leadingImageVector = MiuixIconVectors.gridView,
            headlineText = stringResource(R.string.settings_show_channels),
            supportingText = stringResource(R.string.settings_show_channels_summary),
            onValueChanged = onShowChannels,
        )
        SwitchListItem(
            value = showTopics,
            leadingImageVector = MiuixIconVectors.tags,
            headlineText = stringResource(R.string.settings_show_topics),
            supportingText = stringResource(R.string.settings_show_topics_summary),
            onValueChanged = onShowTopics,
        )
        SwitchListItem(
            value = showEmoji,
            leadingImageVector = MiuixIconVectors.smile,
            headlineText = stringResource(R.string.settings_show_emoji),
            supportingText = stringResource(R.string.settings_show_emoji_summary),
            onValueChanged = onShowEmoji,
        )
        SwitchListItem(
            value = foldLongFeeds,
            leadingImageVector = MiuixIconVectors.collapseList,
            headlineText = stringResource(R.string.settings_fold_long_feeds),
            supportingText = stringResource(R.string.settings_fold_long_feeds_summary),
            onValueChanged = onFoldLongFeeds,
        )
    }
}
