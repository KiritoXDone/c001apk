package com.example.c001apk.compose.logic.model

import android.content.pm.PackageInfo
import com.example.c001apk.compose.util.longVersionCodeCompat

data class AppItem(
    val label: String,
    val packageInfo: PackageInfo,
    val updateMd5: String,
) {
    fun toUpdateCheckItem() = UpdateCheckItem(
        packageInfo.packageName,
        "0,${packageInfo.longVersionCodeCompat},$updateMd5",
    )
}
