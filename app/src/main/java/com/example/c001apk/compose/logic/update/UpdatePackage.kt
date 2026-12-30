package com.example.c001apk.compose.logic.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.example.c001apk.compose.R
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.zip.ZipFile

internal enum class UpdateFailure(val message: Int) {
    DOWNLOAD(R.string.update_download_error),
    STORAGE(R.string.update_storage_error),
    VERIFICATION(R.string.update_verification_error),
    INCOMPATIBLE(R.string.update_incompatible),
}

internal class UpdateException(val failure: UpdateFailure, reason: String) : IOException(reason)

internal fun verifyUpdate(context: Context, file: File, release: ReleaseInfo) {
    val asset = requireNotNull(release.asset)
    if (!file.isFile || file.length() != asset.sizeBytes) {
        throw UpdateException(UpdateFailure.VERIFICATION, "Unexpected APK size")
    }
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(65536)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    if (digest.digest().toHexString() != asset.sha256) {
        throw UpdateException(UpdateFailure.VERIFICATION, "Unexpected APK digest")
    }
    val pm = context.packageManager
    @Suppress("DEPRECATION")
    val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
    val archive = pm.getPackageArchiveInfo(file.path, flags)
        ?: throw UpdateException(UpdateFailure.VERIFICATION, "Invalid APK")
    val installed = pm.getPackageInfo(context.packageName, flags)
    if (
        archive.packageName != context.packageName || archive.versionName != release.version.toString() ||
        PackageInfoCompat.getLongVersionCode(archive) < PackageInfoCompat.getLongVersionCode(installed) ||
        (archive.applicationInfo?.minSdkVersion ?: Int.MAX_VALUE) > Build.VERSION.SDK_INT ||
        !archive.hasCompatibleSignature(installed)
    ) {
        throw UpdateException(UpdateFailure.INCOMPATIBLE, "Incompatible package, version or signer")
    }
    ZipFile(file).use { zip ->
        val abis = zip.entries().asSequence().map { it.name }
            .filter { it.startsWith("lib/") && it.endsWith(".so") }
            .map { it.substringAfter('/').substringBefore('/') }.toSet()
        if (abis.isNotEmpty() && Build.SUPPORTED_ABIS.none { it in abis }) {
            throw UpdateException(UpdateFailure.INCOMPATIBLE, "Unsupported APK ABI")
        }
    }
}

@Suppress("DEPRECATION")
private fun PackageInfo.hasCompatibleSignature(installed: PackageInfo): Boolean {
    if (Build.VERSION.SDK_INT < 28) {
        val current = installed.signatures.orEmpty().toSet()
        return current.isNotEmpty() && current == signatures.orEmpty().toSet()
    }
    val current = installed.signingInfo?.apkContentsSigners.orEmpty().toSet()
    val archive = signingInfo ?: return false
    if (current.isEmpty()) return false
    return if (current.size > 1 || archive.hasMultipleSigners()) {
        current == archive.apkContentsSigners.toSet()
    } else {
        current.single() in archive.signingCertificateHistory.orEmpty()
    }
}
