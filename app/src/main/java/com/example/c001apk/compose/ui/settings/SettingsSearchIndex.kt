package com.example.c001apk.compose.ui.settings

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R

internal data class SettingsSearchMatch(
    val isMatched: Boolean,
    val matchedLabels: List<String>,
)

internal fun matchSettingsEntry(
    query: String,
    title: String,
    itemLabels: List<String>,
): SettingsSearchMatch {
    val normalized = query.trim()
    if (normalized.isEmpty()) return SettingsSearchMatch(isMatched = true, matchedLabels = emptyList())
    val titleMatches = title.contains(normalized, ignoreCase = true)
    val matchingItems = itemLabels.filter { it.contains(normalized, ignoreCase = true) }.distinct()
    return SettingsSearchMatch(
        isMatched = titleMatches || matchingItems.isNotEmpty(),
        matchedLabels = matchingItems.take(3),
    )
}

@StringRes
internal fun settingsSectionSearchLabelRes(section: SettingsSection): List<Int> = when (section) {
    SettingsSection.Appearance -> listOf(
        R.string.settings_material_you,
        R.string.settings_theme_color,
        R.string.settings_palette_style,
        R.string.settings_icon_style,
        R.string.icon_style_solar,
        R.string.settings_dark_theme,
        R.string.settings_pure_black,
        R.string.settings_dim_images,
        R.string.settings_top_bar_style,
        R.string.settings_bottom_bar_style,
        R.string.settings_bar_order,
        R.string.settings_feed_reply_button,
        R.string.settings_feed_reply_floating,
        R.string.settings_blur_bars,
        R.string.settings_pin_category_tabs_only,
        R.string.settings_feed_photo_layout,
        R.string.settings_font_size,
        R.string.settings_content_size,
        R.string.settings_split_reading,
        R.string.settings_predictive_back,
        R.string.settings_haptic_feedback,
        R.string.settings_custom_haptics,
        R.string.settings_haptic_strength,
        R.string.settings_haptic_compat,
    )
    SettingsSection.Content -> listOf(
        R.string.settings_group_home_content,
        R.string.settings_home_tabs,
        R.string.settings_auto_load_home_feed,
        R.string.settings_show_carousel,
        R.string.settings_show_channels,
        R.string.settings_show_topics,
        R.string.settings_show_emoji,
        R.string.settings_fold_long_feeds,
        R.string.settings_group_reading,
        R.string.settings_fold_coin_replies,
        R.string.settings_group_search,
        R.string.settings_default_search_order,
        R.string.settings_group_ai_summary,
        R.string.settings_ai_summary_enable,
        R.string.settings_ai_summary_official,
        R.string.settings_hide_publish_button,
        R.string.settings_local_follow,
        R.string.settings_content_filter,
        R.string.filter_hide_content,
        R.string.settings_user_blocklist,
        R.string.settings_topic_blocklist,
    )
    SettingsSection.Privacy -> listOf(
        R.string.settings_image_quality,
        R.string.settings_disable_hdr,
        R.string.settings_open_in_browser,
        R.string.settings_record_history,
    )
    SettingsSection.Storage -> listOf(
        R.string.settings_clean_cache,
        R.string.settings_clear_cache_on_exit,
        R.string.settings_check_app_updates,
        R.string.settings_auto_open_apk,
    )
    SettingsSection.Device -> listOf(
        R.string.settings_szlm_id,
        R.string.settings_device_params,
    )
}

@StringRes
internal fun mcpSearchLabelRes(): List<Int> = listOf(
    R.string.mcp_enable_title,
    R.string.mcp_port_title,
    R.string.mcp_allow_lan_title,
    R.string.mcp_copy_config,
    R.string.mcp_copy_token,
    R.string.mcp_reset_token,
    R.string.mcp_history_title,
)

@Composable
internal fun rememberSettingsSectionLabels(): Map<SettingsSection, List<String>> =
    SettingsSection.entries.associateWith { section ->
        settingsSectionSearchLabelRes(section).map { stringResource(it) }
    }

@Composable
internal fun rememberMcpSearchLabels(): List<String> =
    mcpSearchLabelRes().map { stringResource(it) }
