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

    data class FeedWriter(
        val targetType: String?,
        val targetId: String?,
        val tag: String?,
        val message: String?,
    ) : CoolapkLinkTarget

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
        private val blockedExternalSchemes =
            setOf("javascript", "vbscript", "file", "content", "data", "about", "blob", "intent")
        private val opaqueExternalSchemes = setOf("mailto", "tel", "sms", "magnet")
        private val schemeNameRegex = Regex("[a-z][a-z0-9+.-]*")
        private val plainUrlRegex =
            Regex(
                "(?:https?://|coolmarket://|coolapk://|legado://|yuedu://|(?<![\\w.@])www\\.)[^\\s<>\"'，。！？；：、（）【】《》]+",
                RegexOption.IGNORE_CASE,
            )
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

        private val detailPlaceholders = setOf("detail", "share", "index", "info", "view", "show")
        private val topicQueryActions = setOf("detail", "newtagdetail", "tagfeedlist")
        private val userQueryActions = setOf("space", "profile", "detail")
        private val supportedWriterTypes = setOf("", "feed", "rating", "topic", "article", "comment")
        private val writerProductTypes = setOf("product", "product_phone", "phone")
        private val writerTopicTypes = setOf("topic", "tag")
        private val writerApkTypes = setOf("apk", "game")

        fun isCoolapkHost(host: String): Boolean {
            val lower = host.trim().lowercase()
            return lower == "coolapk.com" ||
                lower.endsWith(".coolapk.com") ||
                lower == "coolapk1s.com" ||
                lower.endsWith(".coolapk1s.com")
        }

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
                if (isCoolapkHost(firstPart)) {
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

            if (link.path.startsWith("/") && link.segments.isNotEmpty()) {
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
            val third = parts.getOrNull(2).orEmpty()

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

                route == "feed" && second.equals("writer", ignoreCase = true) ->
                    resolveFeedWriter(link)

                route == "feed" && second.equals("multiTagFeedList", ignoreCase = true) -> {
                    val carouselPath = stripLeadingV6(link.path.removePrefix("#"))
                    val resolvedTitle = title?.takeIf(String::isNotBlank) ?: link.query["title"].orEmpty()
                    CoolapkLinkTarget.Carousel(carouselPath, resolvedTitle)
                }

                route == "feed" && second.equals("nodeRatingList", ignoreCase = true) -> {
                    val uid = link.query["uid"]?.trim()?.takeIf { numericIdRegex.matches(it) && it != "0" }
                    if (uid != null) {
                        CoolapkLinkTarget.User(uid)
                    } else {
                        val carouselPath = stripLeadingV6(link.path.removePrefix("#"))
                        val resolvedTitle = title?.takeIf(String::isNotBlank) ?: link.query["title"].orEmpty()
                        CoolapkLinkTarget.Carousel(carouselPath, resolvedTitle)
                    }
                }

                route in feedRoutes -> {
                    val feedId =
                        extractNumericId(second, third, link.query, "id", "fid", "feedId", "feed_id")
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
                        extractNumericId(
                            parts[3],
                            parts.getOrNull(4).orEmpty(),
                            link.query,
                            "id",
                            "fid",
                            "feedId",
                            "feed_id",
                        ) ?: return null
                    CoolapkLinkTarget.Feed(articleId, openReplies = false, replyId = null)
                }

                route == "event" -> {
                    val eventId =
                        extractNumericId(second, third, link.query, "id", "eventId") ?: return null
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

        fun normalizeExternal(value: String): String? {
            val raw = value.trim()
            if (raw.isEmpty() || raw.length > 8192 || raw.any { it.code < 32 || it == '\\' }) {
                return null
            }
            val candidate = if (raw.startsWith("//")) "https:$raw" else raw
            val schemeDelimiter = candidate.indexOf("://")
            if (schemeDelimiter <= 0) return null
            val scheme = candidate.substring(0, schemeDelimiter).lowercase()
            if (scheme != "http" && scheme != "https") return null

            val httpUrl = candidate.toHttpUrlOrNull()
            if (httpUrl != null) {
                if (httpUrl.host.isEmpty()) return null
                if (httpUrl.username.isNotEmpty() || httpUrl.password.isNotEmpty()) return null
                return httpUrl.toString()
            }

            // OkHttp 拒绝非标准字符或域名时仅保留最小安全边界，避免误拦可打开链接。
            val afterScheme = candidate.substring(schemeDelimiter + 3)
            val authority = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
            if (authority.isEmpty() || '@' in authority || authority.any(Char::isWhitespace)) {
                return null
            }
            val host = extractHost(authority)
            if (host.isEmpty()) return null
            return candidate
        }

        fun external(value: String): Boolean = normalizeExternal(value) != null

        fun normalizeAppLink(value: String): String? {
            val raw = value.trim()
            if (raw.isEmpty() || raw.length > 8192 || raw.any { it.code < 32 || it == '\\' }) {
                return null
            }
            val colonIndex = raw.indexOf(':')
            if (colonIndex <= 0) return null
            val scheme = raw.substring(0, colonIndex).lowercase()
            if (!schemeNameRegex.matches(scheme)) return null
            if (
                scheme == "http" ||
                    scheme == "https" ||
                    scheme in coolapkSchemes ||
                    scheme in blockedExternalSchemes
            ) {
                return null
            }
            if (raw.startsWith("$scheme://", ignoreCase = true)) {
                return raw.takeIf { it.length > scheme.length + 3 }
            }
            if (scheme in opaqueExternalSchemes) {
                return raw.takeIf { it.length > scheme.length + 1 }
            }
            return null
        }

        fun isCoolapkImageHost(value: String): Boolean {
            val normalized = normalizeExternal(value) ?: return false
            val afterScheme = normalized.substringAfter("://", "")
            val authority = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
            val host = extractHost(authority).lowercase()
            return host == "image.coolapk.com" || host.endsWith(".image.coolapk.com")
        }

        fun findPlainUrls(text: CharSequence): List<Pair<IntRange, String>> {
            if (!text.contains("://") && !text.contains("www.", ignoreCase = true)) return emptyList()
            return plainUrlRegex.findAll(text).mapNotNull { match ->
                val label = trimPlainUrl(match.value)
                val endExclusive = match.range.first + label.length
                val trimmed = if (label.startsWith("www.", ignoreCase = true)) "https://$label" else label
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

        // 仅截去正文的闭括号，保留路径和查询参数里成对的括号。
        private fun trimPlainUrl(raw: String): String {
            var parentheses = 0
            var brackets = 0
            var braces = 0
            for ((index, char) in raw.withIndex()) {
                when (char) {
                    '(' -> parentheses++
                    '[' -> brackets++
                    '{' -> braces++
                    ')' -> parentheses--
                    ']' -> brackets--
                    '}' -> braces--
                }
                if (parentheses < 0 || brackets < 0 || braces < 0) {
                    return raw.take(index).trimEnd('.', ',', ';', '!', '?', ':')
                }
            }
            return raw.trimEnd('.', ',', ';', '!', '?', ':')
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
            val schemeDelimiter = raw.indexOf("://")
            if (schemeDelimiter <= 0) return null
            val scheme = raw.substring(0, schemeDelimiter).lowercase()
            if (scheme != "http" && scheme != "https") return null

            val afterScheme = raw.substring(schemeDelimiter + 3)
            val authorityEnd = afterScheme.indexOfAny(charArrayOf('/', '?', '#'))
            val authority =
                if (authorityEnd == -1) afterScheme else afterScheme.substring(0, authorityEnd)
            if (authority.isEmpty() || '@' in authority || authority.any(Char::isWhitespace)) {
                return null
            }
            val host = extractHost(authority).lowercase()
            if (!isCoolapkHost(host)) return null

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
            val host = extractHost(authority).lowercase()
            val tailPath = if (slashIndex == -1) "" else beforeQuery.substring(slashIndex)

            val rawPath =
                if (isCoolapkHost(host) || host == "com.coolapk.market") {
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

        private fun extractHost(authority: String): String {
            if (authority.startsWith('[')) {
                val endBracket = authority.indexOf(']')
                return if (endBracket > 1) authority.substring(0, endBracket + 1) else ""
            }
            return authority.substringBefore(':')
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

        private fun stripLeadingV6(path: String): String =
            if (path.startsWith("/v6/", ignoreCase = true)) path.drop(3) else path

        // /feed/writer 是酷安客户端内置发布器深链，不能回退网页端避免 404 JSON。
        private fun resolveFeedWriter(link: CoolapkLink): CoolapkLinkTarget {
            val query = link.query
            val writerType = query["type"]?.trim()?.lowercase().orEmpty()
            val rawTargetType = (query["targetType"] ?: query["target_type"])
                ?.trim()
                ?.lowercase()
                .orEmpty()
            val rawTargetId =
                (query["targetId"]
                    ?: query["target_id"]
                    ?: query["productId"]
                    ?: query["product_id"]
                    ?: query["id"])
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() && it != "0" }
            val explicitTag = (query["tag"] ?: query["topic"])
                ?.trim()
                ?.trim('#')
                ?.takeIf(String::isNotEmpty)
            val topicTitle = if (rawTargetType in writerTopicTypes || writerType == "topic") {
                query["title"]?.trim()?.trim('#')?.takeIf(String::isNotEmpty)
            } else {
                null
            }
            val tag = explicitTag ?: topicTitle
            val message = (query["message"] ?: query["text"])
                ?.trim()
                ?.takeIf(String::isNotEmpty)
            val hasProductHint =
                rawTargetType in writerProductTypes ||
                    query.containsKey("productId") ||
                    query.containsKey("product_id") ||
                    (writerType == "rating" && rawTargetType.isEmpty() && rawTargetId != null)

            if (writerType !in supportedWriterTypes) {
                if (hasProductHint && rawTargetId != null && numericIdRegex.matches(rawTargetId)) {
                    return CoolapkLinkTarget.Topic(tag = null, id = rawTargetId)
                }
                if (tag != null) {
                    return CoolapkLinkTarget.Topic(tag = tag, id = null)
                }
                return CoolapkLinkTarget.Unsupported
            }

            if (hasProductHint) {
                return if (rawTargetId != null && numericIdRegex.matches(rawTargetId)) {
                    CoolapkLinkTarget.FeedWriter(
                        targetType = "product_phone",
                        targetId = rawTargetId,
                        tag = tag,
                        message = message,
                    )
                } else {
                    CoolapkLinkTarget.FeedWriter(
                        targetType = if (tag != null) "tag" else null,
                        targetId = null,
                        tag = tag,
                        message = message,
                    )
                }
            }

            if (rawTargetType in writerApkTypes) {
                if (rawTargetId != null && numericIdRegex.matches(rawTargetId)) {
                    val numeric = rawTargetId.toLongOrNull()
                    val normalizedId = if (numeric != null && numeric in 1L until 1_000_000_000L) {
                        (1_000_000_000L + numeric).toString()
                    } else {
                        rawTargetId
                    }
                    return CoolapkLinkTarget.FeedWriter(
                        targetType = "apk",
                        targetId = normalizedId,
                        tag = tag,
                        message = message,
                    )
                }
                if (rawTargetId != null) {
                    return CoolapkLinkTarget.App(rawTargetId)
                }
            }

            if (rawTargetType in writerTopicTypes || writerType == "topic") {
                val numericId = rawTargetId?.takeIf { numericIdRegex.matches(it) }
                val resolvedTag = tag ?: rawTargetId?.takeIf { !numericIdRegex.matches(it) }
                return CoolapkLinkTarget.FeedWriter(
                    targetType = "tag",
                    targetId = numericId,
                    tag = resolvedTag,
                    message = message,
                )
            }

            return CoolapkLinkTarget.FeedWriter(
                targetType = if (tag != null) "tag" else null,
                targetId = null,
                tag = tag,
                message = message,
            )
        }

        private fun extractNumericId(
            segment: String,
            nextSegment: String,
            query: Map<String, String>,
            vararg queryKeys: String,
        ): String? {
            val cleaned =
                segment
                    .trim()
                    .replace(htmlSuffixRegex, "")
            if (numericIdRegex.matches(cleaned)) return cleaned
            val nextCleaned =
                nextSegment
                    .trim()
                    .replace(htmlSuffixRegex, "")
            if (cleaned.lowercase() in detailPlaceholders && numericIdRegex.matches(nextCleaned)) {
                return nextCleaned
            }
            for (key in queryKeys) {
                val value = query[key]?.trim()
                if (value != null && numericIdRegex.matches(value)) return value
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
