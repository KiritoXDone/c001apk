package com.example.c001apk.compose.logic.update

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.net.URI
import kotlinx.serialization.Serializable

@Serializable
data class AppVersion(
    val major: Long,
    val minor: Long,
    val patch: Long,
    val betaNumber: Long? = null,
) : Comparable<AppVersion> {
    override fun compareTo(other: AppVersion) =
        compareValuesBy(
            this, other,
            AppVersion::major, AppVersion::minor, AppVersion::patch,
            { it.betaNumber == null }, AppVersion::betaNumber,
        )

    override fun toString() = "$major.$minor.$patch" + (betaNumber?.let { "-beta.$it" } ?: "")

    companion object {
        private const val VERSION_PART = "(0|[1-9][0-9]*)"
        private val pattern = Regex(
            """v?$VERSION_PART\.$VERSION_PART\.$VERSION_PART(?:-beta\.([1-9][0-9]*))?""" +
                """(?:\+[A-Za-z0-9-]+(?:\.[A-Za-z0-9-]+)*)?""",
        )

        fun parse(value: String): AppVersion? {
            val match = pattern.matchEntire(value.trim()) ?: return null
            val (major, minor, patch, beta) = match.destructured
            return AppVersion(
                major.toLongOrNull() ?: return null,
                minor.toLongOrNull() ?: return null,
                patch.toLongOrNull() ?: return null,
                if (beta.isEmpty()) null else beta.toLongOrNull() ?: return null,
            )
        }
    }
}

@Serializable
data class UpdateAsset(val id: Long, val sizeBytes: Long, val sha256: String, val url: String)

@Serializable
data class ReleaseInfo(
    val version: AppVersion,
    val tag: String,
    val notes: String,
    val page: String,
    val asset: UpdateAsset?,
) {
    internal fun canDownload(repository: String, abis: List<String>): Boolean =
        tag == "v$version" && "arm64-v8a" in abis && validUrl(page, repository, "tag/$tag") &&
            asset != null && asset.id > 0 && asset.sizeBytes > 0 && sha256.matches(asset.sha256) &&
            validUrl(asset.url, repository, "download/$tag/${apkName(tag)}")

    companion object {
        private val sha256 = Regex("[a-f0-9]{64}")

        private fun apkName(tag: String) = "c001apk-$tag-android-arm64.apk"

        private fun validUrl(value: String, repository: String, path: String): Boolean =
            runCatching {
                val uri = URI(value)
                uri.scheme == "https" && uri.host == "github.com" && uri.userInfo == null &&
                    uri.port == -1 && uri.rawQuery == null && uri.rawFragment == null &&
                    uri.rawPath.startsWith("/$repository/", ignoreCase = true) &&
                    uri.rawPath.drop(repository.length + 2) == "releases/$path"
            }.getOrDefault(false)

        private fun asset(item: JsonObject, tag: String): UpdateAsset? {
            fun field(key: String) = item.get(key)?.takeIf { it.isJsonPrimitive }?.asString
            if (field("state") != "uploaded" || field("name") != apkName(tag)) return null
            val digest = field("digest")?.takeIf { it.startsWith("sha256:") } ?: return null
            val url = field("browser_download_url") ?: return null
            return UpdateAsset(
                id = field("id")?.toLongOrNull() ?: return null,
                sizeBytes = field("size")?.toLongOrNull() ?: return null,
                sha256 = digest.substringAfter(':').lowercase(),
                url = url.substringBefore('?').substringBefore('#'),
            )
        }

        fun parse(json: String, repository: String, abis: List<String>): ReleaseInfo {
            require(json.length <= 1024 * 1024)
            val obj = JsonParser.parseString(json).asJsonObject
            val version = requireNotNull(publishedVersion(obj))
            require(version.betaNumber == null)
            return fromRelease(obj, version, repository, abis)
        }

        fun latestOnPage(json: String, repository: String, abis: List<String>): ReleaseInfo? {
            require(json.length <= 1024 * 1024)
            val (version, release) = JsonParser.parseString(json).asJsonArray.asSequence()
                .filter { it.isJsonObject }.map { it.asJsonObject }
                .mapNotNull { obj -> publishedVersion(obj)?.let { version -> version to obj } }
                .maxByOrNull { it.first } ?: return null
            return fromRelease(release, version, repository, abis)
        }

        private fun publishedVersion(obj: JsonObject): AppVersion? {
            if (obj.get("draft")?.asBoolean != false) return null
            val version = AppVersion.parse(obj.get("tag_name")?.asString.orEmpty()) ?: return null
            return version.takeIf { obj.get("prerelease")?.asBoolean == (it.betaNumber != null) }
        }

        private fun fromRelease(
            obj: JsonObject,
            version: AppVersion,
            repository: String,
            abis: List<String>,
        ): ReleaseInfo {
            val tag = obj.get("tag_name")?.asString.orEmpty()
            val page = obj.get("html_url")?.asString.orEmpty().substringBefore('?').substringBefore('#')
            require(validUrl(page, repository, "tag/$tag"))
            val release = ReleaseInfo(version, tag, obj.get("body")?.takeUnless { it.isJsonNull }?.asString.orEmpty(), page, null)
            return obj.get("assets")?.takeIf { it.isJsonArray }?.asJsonArray?.asSequence()
                ?.filter { it.isJsonObject }
                ?.mapNotNull { asset(it.asJsonObject, tag) }
                ?.map { release.copy(asset = it) }
                ?.firstOrNull { it.canDownload(repository, abis) } ?: release
        }
    }
}
