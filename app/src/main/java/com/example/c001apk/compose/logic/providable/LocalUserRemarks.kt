package com.example.c001apk.compose.logic.providable

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R

val LocalUserRemarks = compositionLocalOf<Map<String, String>> { emptyMap() }

// 只改变界面显示，提及、私信、复制和分享仍使用原用户名。
@Composable
internal fun userDisplayName(uid: String?, username: String?): String {
    val name = username.orEmpty()
    val remark = LocalUserRemarks.current[uid] ?: return name
    return if (name.isBlank() || name == remark) remark
    else stringResource(R.string.user_remark_display, remark, name)
}
