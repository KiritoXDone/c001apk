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
    companion object {
        private fun validUrl(value: String, repository: String, path: String): Boolean =
            runCatching {
                val uri = URI(value)
                uri.scheme == "https" && uri.host == "github.com" && uri.userInfo == null &&
                    uri.port == -1 && uri.rawPath.equals("/$repository/releases/$path", ignoreCase = true)
            }.getOrDefault(false)

        private fun asset(item: JsonObject, repository: String, tag: String): Pair<String, UpdateAsset>? {
            fun field(key: String) = item.get(key)?.takeIf { it.isJsonPrimitive }?.asString
            val name = field("name") ?: return null
            val lower = name.lowercase()
            if (!lower.endsWith(".apk") || "debug" in lower || "unsigned" in lower || '/' in name) return null
            val url = field("browser_download_url") ?: return null
            if (!validUrl(url, repository, "download/$tag/$name")) return null
            val id = field("id")?.toLongOrNull() ?: return null
            val size = field("size")?.toLongOrNull() ?: return null
            val digest = field("digest") ?: return null
            if (id <= 0 || size <= 0 || !digest.matches(Regex("sha256:[a-fA-F0-9]{64}"))) return null
            return lower to UpdateAsset(id, size, digest.substringAfter(':').lowercase(), url.substringBefore('?').substringBefore('#'))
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
                .map { it.asJsonObject }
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
            val page = obj.get("html_url")?.asString.orEmpty()
            require(validUrl(page, repository, "tag/$tag"))
            val candidates = obj.getAsJsonArray("assets")?.mapNotNull { asset(it.asJsonObject, repository, tag) }.orEmpty()
            val download =
                abis.firstNotNullOfOrNull { abi ->
                    val aliases =
                        when (abi) {
                            "arm64-v8a" -> listOf("arm64-v8a", "arm64", "aarch64")
                            "armeabi-v7a" -> listOf("armeabi-v7a", "armv7")
                            else -> listOf(abi)
                        }
                    candidates
                        .firstOrNull { (name, _) ->
                            aliases.any { name.contains(it) } && !(abi == "x86" && "x86_64" in name)
                        }
                        ?.second
                }
                    ?: candidates
                        .firstOrNull { (name, _) ->
                            name.contains("universal") ||
                                listOf("arm64", "aarch64", "armeabi", "armv7", "x86").none {
                                    name.contains(it)
                                }
                        }
                        ?.second
            return ReleaseInfo(
                version,
                tag,
                obj.get("body")?.takeUnless { it.isJsonNull }?.asString.orEmpty(),
                page,
                download,
            )
        }
    }
}
