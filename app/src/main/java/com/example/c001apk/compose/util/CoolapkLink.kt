package com.example.c001apk.compose.util

import java.net.URI
import java.net.URLDecoder
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Normalize before routing; a host merely containing 'coolapk' is never a first-party link. */
data class CoolapkLink(
    val path: String,
    val segments: List<String>,
    val query: Map<String, String>,
) {
    companion object {
        val hosts =
            setOf(
                "coolapk.com",
                "www.coolapk.com",
                "m.coolapk.com",
                "coolapk1s.com",
                "www.coolapk1s.com",
            )

        private val allowedAppSchemes = setOf("legado", "yuedu")
        private val plainUrlRegex =
            Regex("(?:https?://|coolmarket://|legado://|yuedu://)[^\\s<>\"'，。！？；：、（）【】《》]+")

        fun parse(value: String): CoolapkLink? = runCatching {
            if (value.length > 8192 || value.any { it.code < 32 || it == '\\' }) return null
            val raw = value.trim()
            if (raw.startsWith("#/")) return CoolapkLink(raw, emptyList(), emptyMap())
            val uri = URI(raw)
            if (uri.userInfo != null) return null
            val path =
                when (uri.scheme?.lowercase()) {
                    null ->
                        if (raw.startsWith('/') && !raw.startsWith("//")) uri.rawPath
                        else return null
                    "http",
                    "https" ->
                        if (uri.host?.lowercase() in hosts && uri.port in setOf(-1, 80, 443))
                            uri.rawPath
                        else return null
                    "coolmarket" ->
                        if (uri.host?.lowercase() in hosts || uri.host == "com.coolapk.market")
                            uri.rawPath
                        else "/${uri.host.orEmpty()}${uri.rawPath.orEmpty()}"
                    else -> return null
                }
            fun decode(text: String) = URLDecoder.decode(text.replace("+", "%2B"), "UTF-8")
            val segments = path.trim('/').split('/').filter { it.isNotEmpty() }.map(::decode)
            if (
                segments.any {
                    it in setOf(".", "..") || it.any { c -> c.code < 32 || c == '/' || c == '\\' }
                }
            )
                return null
            val query =
                uri.rawQuery
                    .orEmpty()
                    .split('&')
                    .filter { it.isNotEmpty() }
                    .associate {
                        URLDecoder.decode(it.substringBefore('='), "UTF-8") to
                            URLDecoder.decode(it.substringAfter('=', ""), "UTF-8")
                    }
            CoolapkLink(
                path + if (uri.rawQuery != null) "?${uri.rawQuery}" else "",
                segments,
                query,
            )
        }
            .getOrNull()

        fun normalizeExternal(value: String): String? {
            val raw = value.trim()
            if (raw.isEmpty() || raw.length > 8192 || raw.any { it.code < 32 || it == '\\' }) {
                return null
            }
            val candidate = if (raw.startsWith("//")) "https:$raw" else raw
            val httpUrl = candidate.toHttpUrlOrNull() ?: return null
            if (httpUrl.scheme !in setOf("http", "https")) return null
            if (httpUrl.host.isEmpty()) return null
            if (httpUrl.username.isNotEmpty() || httpUrl.password.isNotEmpty()) return null
            return httpUrl.toString()
        }

        fun external(value: String): Boolean = normalizeExternal(value) != null

        fun normalizeAppLink(value: String): String? {
            val raw = value.trim()
            if (raw.isEmpty() || raw.length > 8192 || raw.any { it.code < 32 || it == '\\' }) {
                return null
            }
            val scheme = raw.substringBefore("://", "").lowercase()
            if (scheme !in allowedAppSchemes) return null
            return raw.takeIf { it.length > scheme.length + 3 }
        }

        fun isCoolapkImageHost(value: String): Boolean {
            val host = normalizeExternal(value)?.toHttpUrlOrNull()?.host?.lowercase() ?: return false
            return host == "image.coolapk.com" || host.endsWith(".image.coolapk.com")
        }

        fun findPlainUrls(text: CharSequence): List<Pair<IntRange, String>> =
            plainUrlRegex.findAll(text).mapNotNull { match ->
                val trimmed = match.value.trimEnd('.', ',', ';', ')', ']', '}', '>', '。', '，', '）')
                if (trimmed.isEmpty()) return@mapNotNull null
                val endExclusive = match.range.first + trimmed.length
                val valid =
                    parse(trimmed) != null ||
                        normalizeExternal(trimmed) != null ||
                        normalizeAppLink(trimmed) != null
                if (!valid) return@mapNotNull null
                (match.range.first until endExclusive) to trimmed
            }.toList()

        fun fromSharedText(text: String): String? =
            Regex("(?:https?://|coolmarket://)[^\\s<>\"']+")
                .findAll(text.take(32768))
                .map { it.value.trimEnd('。', '，', ')', '）') }
                .firstOrNull { parse(it) != null }
    }
}
