package com.example.c001apk.compose.logic.model

import com.example.c001apk.compose.IgnoredAppUpdateRecord

data class IgnoredAppUpdate(
    val packageName: String,
    val ignoredVersionCode: String = "",
) {
    val isPermanent: Boolean
        get() = ignoredVersionCode.isEmpty()

    fun matches(remoteVersionKey: String): Boolean =
        isPermanent || (remoteVersionKey.isNotEmpty() && ignoredVersionCode == remoteVersionKey)

    fun toProto(): IgnoredAppUpdateRecord =
        IgnoredAppUpdateRecord.newBuilder()
            .setPackageName(packageName)
            .setIgnoredVersionCode(ignoredVersionCode)
            .build()

    companion object {
        fun fromProto(record: IgnoredAppUpdateRecord): IgnoredAppUpdate =
            IgnoredAppUpdate(
                packageName = record.packageName.trim(),
                ignoredVersionCode = record.ignoredVersionCode.trim(),
            )

        fun remoteVersionKey(versionCode: String?, versionName: String?): String =
            versionCode?.trim()?.takeIf { it.isNotEmpty() }
                ?: versionName?.trim().orEmpty()

        fun normalize(items: List<IgnoredAppUpdate>): List<IgnoredAppUpdate> {
            val byPackage = LinkedHashMap<String, IgnoredAppUpdate>()
            items.forEach { raw ->
                val pkg = raw.packageName.trim()
                if (pkg.isEmpty()) return@forEach
                byPackage[pkg] = IgnoredAppUpdate(pkg, raw.ignoredVersionCode.trim())
            }
            return byPackage.values.toList()
        }
    }
}
