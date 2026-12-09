package com.example.c001apk.compose.util

import java.net.URLDecoder
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

sealed interface CoolapkLinkTarget {
    data class Feed(
        val id: String,
        val openReplies: Boolean,
        val replyId: String?,
    ) : CoolapkLinkTarget

    data class Event(val id: String) : CoolapkLinkTarget

    data class User(val uid: String) : CoolapkLinkTarget

    data object UserFollowList : CoolapkLinkTarget

    data class CoolPic(val tag: String) : CoolapkLinkTarget

    data class Topic(val tag: String?, val id: String?) : CoolapkLinkTarget

    data class App(val packageName: String) : CoolapkLinkTarget

    data class Carousel(val url: String, val title: String) : CoolapkLinkTarget

    data class Dyh(val id: String, val title: String) : CoolapkLinkTarget

    data class Collection(val id: String) : CoolapkLinkTarget

    data class Search(val keyword: String) : CoolapkLinkTarget

    data class ExternalWeb(val url: String) : CoolapkLinkTarget

    data class ExternalApp(val url: String) : CoolapkLinkTarget

    data object Unsupported : CoolapkLinkTarget
}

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
                "m.coolapk1s.com",
            )

        private val coolapkSchemes = setOf("coolmarket", "coolapk")
        private val allowedAppSchemes = setOf("legado", "yuedu")
        private val plainUrlRegex =
            Regex("(?:https?://|coolmarket://|coolapk://|legado://|yuedu://)[^\\s<>\"'，。！？；：、（）【】《》]+")
        private val sharedUrlRegex = Regex("(?:https?://|coolmarket://|coolapk://)[^\\s<>\"']+")
        private val numericIdRegex = Regex("[0-9]+")
        private val htmlSuffixRegex = Regex("\\.html?$", RegexOption.IGNORE_CASE)
        private val dyhArticleSegments = setOf("article", "feed", "dyharticle", "dyh_article")

        internal val feedRoutes =
            setOf(
                "feed",
                "article",
                "feedarticle",
                "feed_article",
                "dyharticle",
                "dyh_article",
                "picture",
                "question",
                "answer",
                "vote",
                "video",
                "trade",
                "ershou",
                "secondhand",
                "second_hand",
                "rating",
                "news",
                "discovery",
            )

        private val relativeRoutePrefixes =
            feedRoutes +
                setOf(
                    "link",
                    "event",
                    "u",
                    "user",
                    "t",
                    "topic",
                    "product",
                    "apk",
                    "game",
                    "page",
                    "dyh",
                    "collection",
                    "search",
                    "v6",
                    "s",
                    "qr",
                    "mp",
                    "file",
                    "doc",
                    "download",
                )

        private val coolapkWebFallbackRoutes = setOf("s", "qr", "mp", "file", "doc", "download")
        private val detailPlaceholders = setOf("detail", "share", "index", "info")
        private val topicQueryActions = setOf("detail", "newtagdetail", "tagfeedlist")
        private val userQueryActions = setOf("space", "profile", "detail")
        private val redundantLinkLabelPrefixes = listOf("[链接]", "[网页链接]")

        fun parse(value: String): CoolapkLink? = runCatching {
            if (value.length > 8192 || value.any { it.code < 32 || it == '\\' }) return null
            val raw = value.trim()
            if (raw.isEmpty()) return null

            if (raw.startsWith("#/")) {
                val inner = parseRelativePathAndQuery(raw.removePrefix("#")) ?: return null
                return CoolapkLink(raw, inner.segments, inner.query)
            }

            if (raw.startsWith("//")) {
                return parseHttp("https:$raw")
            }

            if (raw.startsWith('/')) {
                return parseRelativePathAndQuery(raw)
            }

            val schemeDelimiter = raw.indexOf("://")
            if (schemeDelimiter > 0) {
                val scheme = raw.substring(0, schemeDelimiter).lowercase()
                return when (scheme) {
                    "http", "https" -> parseHttp(raw)
                    in coolapkSchemes -> parseCoolapkScheme(raw.substring(schemeDelimiter + 3))
                    else -> null
                }
            }

            if (':' !in raw.substringBefore('/')) {
                val firstPart = raw.substringBefore('/').substringBefore('?').substringBefore('#')
                if (firstPart.lowercase() in hosts) {
                    return parseHttp("https://$raw")
                }
                if ('/' in raw && firstPart.lowercase() in relativeRoutePrefixes) {
                    return parseRelativePathAndQuery("/$raw")
                }
            }

            null
        }
            .getOrNull()

        fun resolve(url: String, title: String? = null): CoolapkLinkTarget =
            resolveInternal(url, title, remainingRedirects = 2)

        private fun resolveInternal(
            url: String,
            title: String?,
            remainingRedirects: Int,
        ): CoolapkLinkTarget {
            val raw = url.trim()
            if (raw.isEmpty()) return CoolapkLinkTarget.Unsupported

            val link = parse(raw)
            if (link == null) {
                return resolveExternal(raw) ?: CoolapkLinkTarget.Unsupported
            }

            if (link.path.startsWith("#/")) {
                val inner = parseRelativePathAndQuery(link.path.removePrefix("#"))
                val direct = inner?.let { resolveNativeRoute(it, title, remainingRedirects) }
                if (direct != null) return direct
                return CoolapkLinkTarget.Carousel(link.path.removePrefix("#"), title.orEmpty())
            }

            resolveNativeRoute(link, title, remainingRedirects)?.let { return it }

            resolveExternal(raw)?.let { return it }

            val route = normalizedSegments(link).firstOrNull()?.lowercase().orEmpty()
            if (route in coolapkWebFallbackRoutes && link.path.startsWith("/")) {
                val webUrl = normalizeExternal("https://www.coolapk.com${link.path}")
                if (webUrl != null) return CoolapkLinkTarget.ExternalWeb(webUrl)
            }

            return CoolapkLinkTarget.Unsupported
        }

        private fun resolveNativeRoute(
            link: CoolapkLink,
            title: String?,
            remainingRedirects: Int,
        ): CoolapkLinkTarget? {
            val parts = normalizedSegments(link)
            val route = parts.firstOrNull()?.lowercase().orEmpty()
            val second = parts.getOrNull(1).orEmpty()

            return when {
                route == "link" -> {
                    val targetUrl =
                        (link.query["url"] ?: link.query["target"])
                            ?.trim()
                            ?.let(::unwrapEncodedRedirect)
                    if (remainingRedirects > 0 && !targetUrl.isNullOrEmpty()) {
                        resolveInternal(targetUrl, title, remainingRedirects - 1)
                    } else null
                }

                route in feedRoutes -> {
                    val feedId = extractNumericId(second, link.query, "id", "fid", "feedId", "feed_id")
                        ?: return null
                    val targetReplyId =
                        (link.query["rid"]
                            ?: link.query["rrid"]
                            ?: link.query["replyId"]
                            ?: link.query["reply_id"])
                            ?.trim()
                            ?.takeIf { numericIdRegex.matches(it) && it != "0" }
                    val openReplies = link.query.containsKey("rid") || targetReplyId != null
                    CoolapkLinkTarget.Feed(feedId, openReplies, targetReplyId)
                }

                route == "dyh" &&
                    parts.size >= 4 &&
                    parts[2].lowercase() in dyhArticleSegments -> {
                    val articleId =
                        extractNumericId(parts[3], link.query, "id", "fid", "feedId", "feed_id")
                            ?: return null
                    CoolapkLinkTarget.Feed(articleId, openReplies = false, replyId = null)
                }

                route == "event" -> {
                    val eventId = extractNumericId(second, link.query, "id", "eventId") ?: return null
                    CoolapkLinkTarget.Event(eventId)
                }

                route == "u" -> {
                    val uid = extractTextId(second, link.query, detailPlaceholders, "uid", "id")
                        ?: return null
                    CoolapkLinkTarget.User(uid)
                }

                route == "user" -> {
                    when {
                        second == "myFollowList" -> CoolapkLinkTarget.UserFollowList
                        else -> {
                            val uid =
                                extractTextId(second, link.query, userQueryActions, "uid", "id")
                                    ?: return null
                            CoolapkLinkTarget.User(uid)
                        }
                    }
                }

                route == "t" || route == "topic" -> {
                    val tag =
                        extractTextId(second, link.query, topicQueryActions, "tag", "title", "name")
                            ?: return null
                    if (link.query["type"] == "8") CoolapkLinkTarget.CoolPic(tag)
                    else CoolapkLinkTarget.Topic(tag = tag, id = null)
                }

                route == "product" -> {
                    val productId =
                        extractTextId(second, link.query, detailPlaceholders, "id", "productId")
                            ?: return null
                    CoolapkLinkTarget.Topic(tag = null, id = productId)
                }

                route == "apk" || route == "game" -> {
                    val pkg =
                        extractTextId(
                            second,
                            link.query,
                            detailPlaceholders,
                            "packageName",
                            "apkName",
                            "id",
                        ) ?: return null
                    CoolapkLinkTarget.App(pkg)
                }

                route == "page" && (parts.size == 1 || second.equals("dataList", ignoreCase = true)) -> {
                    val pageUrl = link.query["url"]?.trim()?.takeIf(String::isNotEmpty) ?: return null
                    CoolapkLinkTarget.Carousel(pageUrl, title.orEmpty())
                }

                route == "dyh" -> {
                    val dyhId = extractTextId(second, link.query, detailPlaceholders, "id", "dyhId")
                        ?: return null
                    CoolapkLinkTarget.Dyh(dyhId, title.orEmpty())
                }

                route == "collection" -> {
                    val collectionId =
                        extractTextId(second, link.query, detailPlaceholders, "id", "collectionId")
                            ?: return null
                    CoolapkLinkTarget.Collection(collectionId)
                }

                route == "search" ||
                    (route == "com.coolapk.market" && second.equals("search", ignoreCase = true)) -> {
                    val keyword =
                        (link.query["searchValue"] ?: link.query["q"] ?: link.query["keyword"]).orEmpty()
                    CoolapkLinkTarget.Search(keyword)
                }

                else -> null
            }
        }

        fun linkLabelPrefixLength(displayText: CharSequence): Int {
            for (prefix in redundantLinkLabelPrefixes) {
                if (displayText.startsWith(prefix)) {
                    val rest = displayText.subSequence(prefix.length, displayText.length)
                    if (rest.isNotBlank()) return prefix.length
                }
            }
            return 0
        }

        fun stripLinkLabelPrefix(displayText: String): String {
            val trimmed = displayText.trim()
            val prefixLength = linkLabelPrefixLength(trimmed)
            return if (prefixLength > 0) trimmed.substring(prefixLength).trimStart() else trimmed
        }

        fun isHighlightedHyperlink(url: String, displayText: String): Boolean {
            val target = url.trim()
            val label = displayText.trim()
            if (target.isEmpty() || label.isEmpty()) return false
            if (label == "查看更多") return false
            if (target.contains("/feed/replyList", ignoreCase = true)) return false
            if (isCoolapkImageHost(target)) return false
            if (target.startsWith("#") && !target.startsWith("#/")) return true

            val parsed = parse(target)
            if (parsed != null) {
                val route = normalizedSegments(parsed).firstOrNull()?.lowercase()
                val isExplicitUrl = target.contains("://") || target.startsWith("//")
                if (route == "u" || route == "user") {
                    return isExplicitUrl && !label.startsWith("@")
                }
                if (route == "t" || route == "topic") {
                    val isHashTag = label.length >= 2 && label.startsWith("#") && label.endsWith("#")
                    return isExplicitUrl && !isHashTag
                }
            }
            return true
        }

        fun normalizeExternal(value: String): String? {
            val raw = value.trim()
            if (raw.isEmpty() || raw.length > 8192 || raw.any { it.code < 32 || it == '\\' }) {
                return null
            }
            val candidate = if (raw.startsWith("//")) "https:$raw" else raw
            val httpUrl = candidate.toHttpUrlOrNull() ?: return null
            if (httpUrl.scheme != "http" && httpUrl.scheme != "https") return null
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

        fun findPlainUrls(text: CharSequence): List<Pair<IntRange, String>> {
            if (!text.contains("://")) return emptyList()
            return plainUrlRegex.findAll(text).mapNotNull { match ->
                val trimmed = match.value.trimEnd('.', ',', ';', ')', ']', '}', '>', '。', '，', '）')
                if (trimmed.isEmpty()) return@mapNotNull null
                val endExclusive = match.range.first + trimmed.length
                val valid =
                    if (
                        trimmed.startsWith("http://", ignoreCase = true) ||
                            trimmed.startsWith("https://", ignoreCase = true)
                    ) {
                        normalizeExternal(trimmed) != null || parse(trimmed) != null
                    } else if (
                        trimmed.startsWith("coolmarket://", ignoreCase = true) ||
                            trimmed.startsWith("coolapk://", ignoreCase = true)
                    ) {
                        parse(trimmed) != null
                    } else {
                        normalizeAppLink(trimmed) != null
                    }
                if (!valid) return@mapNotNull null
                (match.range.first until endExclusive) to trimmed
            }.toList()
        }

        fun fromSharedText(text: String): String? =
            sharedUrlRegex
                .findAll(text.take(32768))
                .map { it.value.trimEnd('。', '，', ')', '）') }
                .firstOrNull { parse(it) != null }

        private fun resolveExternal(rawUrl: String): CoolapkLinkTarget? {
            normalizeExternal(rawUrl)?.let { return CoolapkLinkTarget.ExternalWeb(it) }
            normalizeAppLink(rawUrl)?.let { return CoolapkLinkTarget.ExternalApp(it) }
            return null
        }

        private fun parseHttp(raw: String): CoolapkLink? {
            val httpUrl = raw.toHttpUrlOrNull() ?: return null
            if (httpUrl.scheme != "http" && httpUrl.scheme != "https") return null
            if (httpUrl.username.isNotEmpty() || httpUrl.password.isNotEmpty()) return null
            if (httpUrl.host.lowercase() !in hosts) return null
            if (httpUrl.port != 80 && httpUrl.port != 443) return null

            val afterScheme = raw.substringAfter("://")
            val authorityEnd = afterScheme.indexOfAny(charArrayOf('/', '?', '#'))
            val remainder = if (authorityEnd == -1) "/" else afterScheme.substring(authorityEnd)
            val withoutFragment = remainder.substringBefore('#')
            val fragment = remainder.substringAfter('#', "")
            val rawPath = withoutFragment.substringBefore('?').ifEmpty { "/" }
            val rawQuery = withoutFragment.substringAfter('?', "").takeIf { '?' in withoutFragment }

            if ((rawPath == "/" || rawPath.isEmpty()) && fragment.startsWith("/")) {
                return parseRelativePathAndQuery(fragment)
            }
            return buildLink(rawPath, rawQuery)
        }

        private fun parseCoolapkScheme(afterScheme: String): CoolapkLink? {
            val withoutFragment = afterScheme.substringBefore('#')
            val fragment = afterScheme.substringAfter('#', "")
            val beforeQuery = withoutFragment.substringBefore('?')
            val rawQuery = withoutFragment.substringAfter('?', "").takeIf { '?' in withoutFragment }
            val slashIndex = beforeQuery.indexOf('/')
            val authority = if (slashIndex == -1) beforeQuery else beforeQuery.substring(0, slashIndex)
            if ('@' in authority) return null
            val host = authority.substringBefore(':').lowercase()
            val tailPath = if (slashIndex == -1) "" else beforeQuery.substring(slashIndex)

            val rawPath =
                if (host in hosts || host == "com.coolapk.market") {
                    if ((tailPath.isEmpty() || tailPath == "/") && fragment.startsWith("/")) {
                        return parseRelativePathAndQuery(fragment)
                    }
                    tailPath.ifEmpty { "/" }
                } else if (host.isEmpty()) {
                    tailPath.ifEmpty { "/" }
                } else {
                    "/$host$tailPath"
                }
            return buildLink(rawPath, rawQuery)
        }

        private fun parseRelativePathAndQuery(raw: String): CoolapkLink? {
            if (!raw.startsWith('/') || raw.startsWith("//")) return null
            val withoutFragment = raw.substringBefore('#')
            val rawPath = withoutFragment.substringBefore('?')
            val rawQuery = withoutFragment.substringAfter('?', "").takeIf { '?' in withoutFragment }
            return buildLink(rawPath, rawQuery)
        }

        private fun buildLink(rawPath: String, rawQuery: String?): CoolapkLink? {
            val segments =
                rawPath.trim('/').split('/').filter { it.isNotEmpty() }.map { segment ->
                    decodePathSegment(segment) ?: return null
                }
            if (
                segments.any {
                    it == "." || it == ".." || it.any { c -> c.code < 32 || c == '/' || c == '\\' }
                }
            ) {
                return null
            }
            val query = parseQuery(rawQuery)
            val normalizedPath = rawPath + if (rawQuery != null) "?$rawQuery" else ""
            return CoolapkLink(normalizedPath, segments, query)
        }

        private fun decodePathSegment(segment: String): String? = runCatching {
            URLDecoder.decode(segment.replace("+", "%2B"), "UTF-8")
        }
            .getOrNull()

        private fun parseQuery(rawQuery: String?): Map<String, String> {
            if (rawQuery.isNullOrEmpty()) return emptyMap()
            return rawQuery
                .split('&')
                .filter { it.isNotEmpty() }
                .associate { pair ->
                    decodeQueryComponent(pair.substringBefore('=')) to
                        decodeQueryComponent(pair.substringAfter('=', ""))
                }
        }

        // 单次解码查询参数中的合法 %XX 与 '+'，遇到孤立百分号（如 100%）原样保留避免整条链接失效。
        private fun decodeQueryComponent(value: String): String {
            if ('%' !in value && '+' !in value) return value
            val out = StringBuilder(value.length)
            var i = 0
            while (i < value.length) {
                when (val ch = value[i]) {
                    '+' -> {
                        out.append(' ')
                        i++
                    }
                    '%' -> {
                        val decoded = decodePercentRun(value, i)
                        if (decoded != null) {
                            out.append(decoded.first)
                            i = decoded.second
                        } else {
                            out.append('%')
                            i++
                        }
                    }
                    else -> {
                        out.append(ch)
                        i++
                    }
                }
            }
            return out.toString()
        }

        private fun decodePercentRun(value: String, start: Int): Pair<String, Int>? {
            val bytes = ArrayList<Byte>(4)
            var i = start
            while (i + 2 < value.length && value[i] == '%') {
                val hi = value[i + 1].digitToIntOrNull(16) ?: break
                val lo = value[i + 2].digitToIntOrNull(16) ?: break
                bytes.add(((hi shl 4) or lo).toByte())
                i += 3
            }
            if (bytes.isEmpty()) return null
            val byteArray = ByteArray(bytes.size) { bytes[it] }
            return byteArray.toString(Charsets.UTF_8) to i
        }

        private fun unwrapEncodedRedirect(candidate: String): String {
            val lower = candidate.lowercase()
            return if (
                lower.startsWith("http%3a") ||
                    lower.startsWith("https%3a") ||
                    lower.startsWith("coolmarket%3a") ||
                    lower.startsWith("coolapk%3a") ||
                    lower.startsWith("%2f")
            ) {
                decodeQueryComponent(candidate)
            } else {
                candidate
            }
        }

        private fun normalizedSegments(link: CoolapkLink): List<String> =
            if (link.segments.firstOrNull()?.equals("v6", ignoreCase = true) == true)
                link.segments.drop(1)
            else link.segments

        private fun extractNumericId(
            segment: String,
            query: Map<String, String>,
            vararg queryKeys: String,
        ): String? {
            val cleaned =
                segment
                    .trim()
                    .replace(htmlSuffixRegex, "")
            if (numericIdRegex.matches(cleaned)) return cleaned
            if (cleaned.isEmpty() || cleaned.lowercase() in detailPlaceholders) {
                for (key in queryKeys) {
                    val value = query[key]?.trim()
                    if (value != null && numericIdRegex.matches(value)) return value
                }
            }
            return null
        }

        private fun extractTextId(
            segment: String,
            query: Map<String, String>,
            queryActions: Set<String>,
            vararg queryKeys: String,
        ): String? {
            val trimmed = segment.trim()
            if (trimmed.isNotEmpty() && trimmed.lowercase() !in queryActions) return trimmed
            for (key in queryKeys) {
                val value = query[key]?.trim()
                if (!value.isNullOrEmpty()) return value
            }
            return null
        }
    }
}
