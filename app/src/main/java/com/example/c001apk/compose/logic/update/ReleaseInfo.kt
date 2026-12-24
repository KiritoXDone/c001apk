package com.example.c001apk.compose.logic.update

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.net.URI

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

data class ReleaseInfo(
    val version: AppVersion,
    val tag: String,
    val publishedAt: String,
    val notes: String,
    val page: String,
    val download: String?,
) {
    companion object {
        private fun validUrl(value: String, repository: String, prefix: String): Boolean =
            runCatching {
                val uri = URI(value)
                uri.scheme == "https" &&
                    uri.host == "github.com" &&
                    uri.userInfo == null &&
                    uri.port == -1 &&
                    uri.rawPath
                        .lowercase()
                        .startsWith("/${repository.lowercase()}/releases/$prefix")
            }
            .getOrDefault(false)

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
            require(validUrl(page, repository, "tag/"))
            val candidates =
                obj.getAsJsonArray("assets")
                    ?.mapNotNull { element ->
                        val item = element.asJsonObject
                        val name = item.get("name")?.asString.orEmpty().lowercase()
                        val url = item.get("browser_download_url")?.asString.orEmpty()
                        if (
                            name.endsWith(".apk") &&
                                !name.contains("debug") &&
                                !name.contains("unsigned") &&
                                validUrl(url, repository, "download/")
                        )
                            name to url
                        else null
                    }
                    .orEmpty()
            val download =
                abis.firstNotNullOfOrNull { abi ->
                    val aliases =
                        when (abi) {
                            "arm64-v8a" -> listOf("arm64-v8a", "arm64", "aarch64")
                            "armeabi-v7a" -> listOf("armeabi-v7a", "armv7")
                            else -> listOf(abi)
                        }
                    candidates
                        .firstOrNull { (name, _) -> aliases.any { name.contains(it) } }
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
                obj.get("published_at")?.takeUnless { it.isJsonNull }?.asString.orEmpty(),
                obj.get("body")?.takeUnless { it.isJsonNull }?.asString.orEmpty(),
                page,
                download,
            )
        }
    }
}
