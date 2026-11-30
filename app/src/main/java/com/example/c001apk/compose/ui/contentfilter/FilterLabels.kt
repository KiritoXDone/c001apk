package com.example.c001apk.compose.ui.contentfilter

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.filter.FilterKind
import com.example.c001apk.compose.logic.filter.FilterScope
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.ContactsCircle
import top.yukonga.miuix.kmp.icon.glass.Filter
import top.yukonga.miuix.kmp.icon.glass.NotesFill
import top.yukonga.miuix.kmp.icon.glass.RemoveContact
import top.yukonga.miuix.kmp.icon.glass.Reply
import top.yukonga.miuix.kmp.icon.glass.Tags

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

internal val FilterKind.icon: ImageVector
    get() = when (this) {
        FilterKind.TEXT -> MiuixIcons.Glass.Filter
        FilterKind.AUTHOR -> MiuixIcons.Glass.RemoveContact
        FilterKind.TOPIC -> MiuixIcons.Glass.Tags
    }

internal val FilterScope.icon: ImageVector
    get() = when (this) {
        FilterScope.FEED -> MiuixIcons.Glass.NotesFill
        FilterScope.COMMENT -> MiuixIcons.Glass.Reply
        FilterScope.USER -> MiuixIcons.Glass.ContactsCircle
    }
