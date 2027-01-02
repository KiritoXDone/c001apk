package com.example.c001apk.compose.ui.settings

import android.os.Build
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ThemeMode
import com.example.c001apk.compose.ThemeType
import com.example.c001apk.compose.logic.model.HapticStrength
import com.example.c001apk.compose.logic.datastore.UserPreferencesCompat
import com.example.c001apk.compose.ui.component.settings.BasicListItem
import com.example.c001apk.compose.ui.component.settings.PreferenceGroup
import com.example.c001apk.compose.ui.component.settings.SelectionItem
import com.example.c001apk.compose.ui.component.settings.SelectionListItem
import com.example.c001apk.compose.ui.component.settings.SwitchListItem
import com.example.c001apk.compose.ui.theme.paletteStyleOptions
import com.example.c001apk.compose.ui.component.MiuixIconVectors

@Composable
private fun themeModeItems() =
    listOf(
        SelectionItem(stringResource(R.string.settings_theme_follow_system), ThemeMode.FOLLOW_SYSTEM),
        SelectionItem(stringResource(R.string.settings_theme_always_on), ThemeMode.ALWAYS_ON),
        SelectionItem(stringResource(R.string.settings_theme_always_off), ThemeMode.ALWAYS_OFF),
    )

@Composable
private fun readingModeItems() =
    listOf(
        SelectionItem(stringResource(R.string.settings_reading_auto), 0),
        SelectionItem(stringResource(R.string.settings_reading_on), 1),
        SelectionItem(stringResource(R.string.settings_reading_off), 2),
    )

internal fun LazyListScope.appearancePreferences(
    prefs: UserPreferencesCompat,
    viewModel: SettingsViewModel,
    onCustomTheme: () -> Unit,
    onNavigationOrder: () -> Unit,
    onFontSize: () -> Unit,
    onContentScale: () -> Unit,
    onHapticStrength: () -> Unit,
) {
    item(key = "Appearance_theme") {
        PreferenceGroup {
            SwitchListItem(
                value = prefs.materialYou,
                leadingImageVector = MiuixIconVectors.theme,
                headlineText = stringResource(R.string.settings_material_you),
                onValueChanged = viewModel::setMaterialYou,
            )
            if (!prefs.materialYou) {
                SelectionListItem(
                    leadingImageVector = MiuixIconVectors.background,
                    title = stringResource(R.string.settings_theme_color),
                    value = prefs.themeType,
                    selections =
                        ThemeType.entries.filterNot { it == ThemeType.UNRECOGNIZED }.map { type ->
                            SelectionItem(stringResource(themeTypeLabelRes(type)), type)
                        },
                    onSelected = { type ->
                        if (type == ThemeType.Custom) onCustomTheme()
                        viewModel.setThemeType(type)
                    },
                )
                if (prefs.themeType != ThemeType.Default && prefs.themeType != ThemeType.UNRECOGNIZED) {
                    SelectionListItem(
                        leadingImageVector = MiuixIconVectors.colorFilter,
                        title = stringResource(R.string.settings_palette_style),
                        value = prefs.paletteStyle,
                        selections =
                            paletteStyleOptions.mapIndexed { index, option ->
                                SelectionItem(stringResource(option.label), index)
                            },
                        onSelected = viewModel::setPaletteStyle,
                    )
                }
            }
            SelectionListItem(
                leadingImageVector = MiuixIconVectors.iconStyle,
                title = stringResource(R.string.settings_icon_style),
                value = prefs.useSolarIcons,
                selections = listOf(
                    SelectionItem(stringResource(R.string.theme_type_default), false),
                    SelectionItem(stringResource(R.string.icon_style_solar), true),
                ),
                onSelected = viewModel::setUseSolarIcons,
            )
            SelectionListItem(
                leadingImageVector = MiuixIconVectors.lightDarkMode,
                title = stringResource(R.string.settings_dark_theme),
                value = prefs.themeMode,
                selections = themeModeItems(),
                onSelected = viewModel::setDarkTheme,
            )
            if (prefs.themeMode != ThemeMode.ALWAYS_OFF) {
                SwitchListItem(
                    value = prefs.pureBlack,
                    leadingImageVector = MiuixIconVectors.scheduleManagement,
                    headlineText = stringResource(R.string.settings_pure_black),
                    onValueChanged = viewModel::setPureBlack,
                )
                SwitchListItem(
                    value = prefs.imageFilter,
                    leadingImageVector = MiuixIconVectors.eyeProtection,
                    headlineText = stringResource(R.string.settings_dim_images),
                    onValueChanged = viewModel::setImageFilter,
                )
            }
        }
    }
    item(key = "Appearance_bars") {
        PreferenceGroup {
            BarStylePreferences(
                topBarStyle = prefs.topBarStyle,
                bottomBarStyle = prefs.effectiveBottomBarStyle,
                onTopBarStyleChange = viewModel::setTopBarStyle,
                onBottomBarStyleChange = viewModel::setBottomBarStyle,
            )
            BasicListItem(headlineText = stringResource(R.string.settings_bar_order), leadingImageVector = MiuixIconVectors.sort1, onClick = onNavigationOrder)
            SelectionListItem(
                leadingImageVector = MiuixIconVectors.reply,
                title = stringResource(R.string.settings_feed_reply_button),
                value = prefs.useFloatingFeedReplyButton,
                selections = listOf(
                    SelectionItem(stringResource(R.string.settings_feed_reply_top_bar), false),
                    SelectionItem(stringResource(R.string.settings_feed_reply_floating), true),
                ),
                onSelected = viewModel::setUseFloatingFeedReplyButton,
            )
            SwitchListItem(
                value = prefs.blurBars && Build.VERSION.SDK_INT >= 33,
                enabled = Build.VERSION.SDK_INT >= 33,
                leadingImageVector = MiuixIconVectors.backup,
                headlineText = stringResource(R.string.settings_blur_bars),
                supportingText =
                    if (Build.VERSION.SDK_INT < 33) stringResource(R.string.settings_blur_bars_needs_android13)
                    else null,
                onValueChanged = viewModel::setBlurBars,
            )
            SwitchListItem(
                value = prefs.pinCategoryTabsOnly,
                leadingImageVector = MiuixIconVectors.pin,
                headlineText = stringResource(R.string.settings_pin_category_tabs_only),
                supportingText = stringResource(R.string.settings_pin_category_tabs_only_summary),
                onValueChanged = viewModel::setPinCategoryTabsOnly,
            )
        }
    }
    item(key = "Appearance_scale") {
        PreferenceGroup {
            SelectionListItem(
                leadingImageVector = MiuixIconVectors.image,
                title = stringResource(R.string.settings_feed_photo_layout),
                value = prefs.useLargeFeedDetailImages,
                selections = listOf(
                    SelectionItem(stringResource(R.string.settings_feed_photo_layout_original), false),
                    SelectionItem(stringResource(R.string.settings_feed_photo_layout_large), true),
                ),
                onSelected = viewModel::setUseLargeFeedDetailImages,
            )
            BasicListItem(headlineText = stringResource(R.string.settings_font_size), leadingImageVector = MiuixIconVectors.editSubtitle, onClick = onFontSize)
            BasicListItem(headlineText = stringResource(R.string.settings_content_size), leadingImageVector = MiuixIconVectors.screenSize, onClick = onContentScale)
            SelectionListItem(
                leadingImageVector = MiuixIconVectors.sidebar,
                title = stringResource(R.string.settings_split_reading),
                value = prefs.readingMode,
                selections = readingModeItems(),
                onSelected = viewModel::setReadingMode,
            )
        }
    }
    item(key = "Appearance_gesture") {
        PreferenceGroup {
            SwitchListItem(
                value = prefs.predictiveBack,
                leadingImageVector = MiuixIconVectors.chevronBackward,
                headlineText = stringResource(R.string.settings_predictive_back),
                onValueChanged = viewModel::setPredictiveBack,
            )
            SwitchListItem(
                value = prefs.hapticFeedback,
                leadingImageVector = MiuixIconVectors.awareness,
                headlineText = stringResource(R.string.settings_haptic_feedback),
                onValueChanged = viewModel::setHapticFeedback,
            )
            if (prefs.hapticFeedback) {
                SwitchListItem(
                    value = prefs.customHaptics,
                    leadingImageVector = MiuixIconVectors.tune,
                    headlineText = stringResource(R.string.settings_custom_haptics),
                    onValueChanged = viewModel::setCustomHaptics,
                )
                if (prefs.customHaptics) {
                    BasicListItem(
                        leadingImageVector = MiuixIconVectors.signalStrength,
                        headlineText = stringResource(R.string.settings_haptic_strength),
                        supportingText = hapticStrengthLabel(prefs.hapticStrength),
                        onClick = onHapticStrength,
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        SwitchListItem(
                            value = prefs.reverseHapticEffects,
                            leadingImageVector = MiuixIconVectors.rotateLeft,
                            headlineText = stringResource(R.string.settings_haptic_compat),
                            onValueChanged = viewModel::setReverseHapticEffects,
                        )
                    }
                }
            }
        }
    }
}

private fun themeTypeLabelRes(themeType: ThemeType): Int =
    when (themeType) {
        ThemeType.Default, ThemeType.UNRECOGNIZED -> R.string.theme_type_default
        ThemeType.Red -> R.string.theme_type_red
        ThemeType.Pink -> R.string.theme_type_pink
        ThemeType.Purple -> R.string.theme_type_purple
        ThemeType.Indigo -> R.string.theme_type_indigo
        ThemeType.Blue -> R.string.theme_type_blue
        ThemeType.LightBlue -> R.string.theme_type_light_blue
        ThemeType.Cyan -> R.string.theme_type_cyan
        ThemeType.Teal -> R.string.theme_type_teal
        ThemeType.Green -> R.string.theme_type_green
        ThemeType.LightGreen -> R.string.theme_type_light_green
        ThemeType.Lime -> R.string.theme_type_lime
        ThemeType.Yellow -> R.string.theme_type_yellow
        ThemeType.Amber -> R.string.theme_type_amber
        ThemeType.Orange -> R.string.theme_type_orange
        ThemeType.DeepOrange -> R.string.theme_type_deep_orange
        ThemeType.Brown -> R.string.theme_type_brown
        ThemeType.BlueGrey -> R.string.theme_type_blue_grey
        ThemeType.Sakura -> R.string.theme_type_sakura
        ThemeType.Custom -> R.string.theme_type_custom
    }

@Composable
internal fun hapticStrengthLabel(strength: HapticStrength): String =
    stringResource(
        when (strength) {
            HapticStrength.Light -> R.string.haptic_light
            HapticStrength.Medium -> R.string.haptic_standard
            HapticStrength.Strong -> R.string.haptic_strong
        },
    )
