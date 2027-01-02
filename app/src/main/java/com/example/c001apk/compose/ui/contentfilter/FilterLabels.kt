package com.example.c001apk.compose.ui.contentfilter

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.filter.FilterKind
import com.example.c001apk.compose.logic.filter.FilterScope
import com.example.c001apk.compose.ui.component.MiuixIconVectors

@get:StringRes
internal val FilterKind.titleRes: Int
    get() = when (this) {
        FilterKind.TEXT -> R.string.filter_keywords
        FilterKind.AUTHOR -> R.string.label_user
        FilterKind.TOPIC -> R.string.label_topic
    }

@get:StringRes
internal val FilterScope.titleRes: Int
    get() = when (this) {
        FilterScope.FEED -> R.string.label_feed
        FilterScope.COMMENT -> R.string.label_comment
        FilterScope.USER -> R.string.label_user_card
    }

@get:Composable
internal val FilterKind.icon: ImageVector
    get() = when (this) {
        FilterKind.TEXT -> MiuixIconVectors.filter
        FilterKind.AUTHOR -> MiuixIconVectors.removeContact
        FilterKind.TOPIC -> MiuixIconVectors.tags
    }

@get:Composable
internal val FilterScope.icon: ImageVector
    get() = when (this) {
        FilterScope.FEED -> MiuixIconVectors.notes
        FilterScope.COMMENT -> MiuixIconVectors.reply
        FilterScope.USER -> MiuixIconVectors.contactsBook
    }
