package com.example.c001apk.compose.ui.search

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.component.MiuixIconVectors

internal data class SearchScopeMeta(
    @param:StringRes val labelRes: Int?,
    val icon: ImageVector,
    @param:StringRes val hintRes: Int,
)

internal fun resolveSearchScopeMeta(pageType: String?): SearchScopeMeta =
    when (pageType?.lowercase()) {
        "tag", "topic" -> SearchScopeMeta(
            labelRes = R.string.label_topic,
            icon = MiuixIconVectors.tags,
            hintRes = R.string.search_topic_feeds,
        )
        "product_phone", "product" -> SearchScopeMeta(
            labelRes = R.string.label_device,
            icon = MiuixIconVectors.myDevice,
            hintRes = R.string.search_product_feeds,
        )
        "apk", "app" -> SearchScopeMeta(
            labelRes = R.string.label_app,
            icon = MiuixIconVectors.appData,
            hintRes = R.string.search_app_feeds,
        )
        "game" -> SearchScopeMeta(
            labelRes = R.string.label_game,
            icon = MiuixIconVectors.gridView,
            hintRes = R.string.search_app_feeds,
        )
        "user" -> SearchScopeMeta(
            labelRes = R.string.label_user,
            icon = MiuixIconVectors.contactsCircle,
            hintRes = R.string.search_user_feeds,
        )
        "feed" -> SearchScopeMeta(
            labelRes = R.string.label_feed,
            icon = MiuixIconVectors.notes,
            hintRes = R.string.search_all_hint,
        )
        else -> SearchScopeMeta(
            labelRes = null,
            icon = MiuixIconVectors.search,
            hintRes = R.string.search_all_hint,
        )
    }

@Composable
internal fun searchScopeLabel(pageType: String?): String? {
    if (pageType.isNullOrBlank()) return null
    val meta = resolveSearchScopeMeta(pageType)
    return meta.labelRes?.let { stringResource(it) } ?: pageType
}

@Composable
internal fun searchScopeSubtitle(pageType: String?, title: String?): String {
    if (title.isNullOrBlank()) return ""
    val label = searchScopeLabel(pageType)
    return if (label.isNullOrBlank()) title else "$label: $title"
}

internal fun searchTypeIcon(type: SearchType): ImageVector = when (type) {
    SearchType.FEED -> MiuixIconVectors.notes
    SearchType.APP -> MiuixIconVectors.appData
    SearchType.GAME -> MiuixIconVectors.gridView
    SearchType.PRODUCT -> MiuixIconVectors.myDevice
    SearchType.USER -> MiuixIconVectors.contactsCircle
    SearchType.TOPIC -> MiuixIconVectors.tags
}
