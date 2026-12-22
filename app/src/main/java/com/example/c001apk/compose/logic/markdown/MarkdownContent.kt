package com.example.c001apk.compose.logic.markdown

import com.example.c001apk.compose.util.CoolapkLink
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.IdentityHashMap
import org.commonmark.ext.gfm.strikethrough.Strikethrough
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.ext.task.list.items.TaskListItemMarker
import org.commonmark.ext.task.list.items.TaskListItemsExtension
import org.commonmark.node.*
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.AttributeProvider
import org.commonmark.renderer.html.HtmlRenderer
import org.jsoup.Jsoup

class MarkdownContent private constructor(
    val source: String,
    val normalized: String,
    val document: Node?,
    val isMarkdown: Boolean,
    htmlProvider: () -> String,
    val preview: String,
    val imageUrls: List<String>,
    val headings: Map<Node, String>,
) {
    constructor(
        source: String,
        normalized: String,
        document: Node?,
        isMarkdown: Boolean,
        html: String,
        preview: String,
        imageUrls: List<String>,
        headings: Map<Node, String>,
    ) : this(source, normalized, document, isMarkdown, { html }, preview, imageUrls, headings)

    private val htmlLazy = lazy(LazyThreadSafetyMode.PUBLICATION, htmlProvider)
    val html: String
        get() = htmlLazy.value

    companion object {
        private val extensions =
            listOf(
                TablesExtension.builder().maxCells(4096).build(),
                // 保留表示语气和数值范围的单个波浪号。
                StrikethroughExtension.builder().requireTwoTildes(true).build(),
                TaskListItemsExtension.create(),
            )
        private val parser =
            Parser.builder()
                .extensions(extensions)
                .customInlineContentParserFactory(LiteralInlineParser)
                .maxOpenBlockParsers(64)
                .build()
        private val plainHtmlRenderer =
            HtmlRenderer.builder().extensions(extensions).escapeHtml(true).build()

        private val COOLMARKET_ROUTES =
            CoolapkLink.feedRoutes +
                setOf(
                    "event",
                    "u",
                    "user",
                    "apk",
                    "game",
                    "t",
                    "topic",
                    "product",
                    "dyh",
                    "collection",
                    "link",
                    "page",
                    "search",
                    "v6",
                )

        private val FENCE_REGEX = Regex("^ {0,3}(`{3,}|~{3,})")
        private val BACKTICK_RUNS_REGEX = Regex("`+")
        private val MARKDOWN_ANCHOR_DEST_REGEX =
            Regex(
                "\\]\\(\\s*(<a\\b[^>]*>[\\s\\S]*?</a>)(?=\\s*(?:(?:\"[^\"\\n]*\"|'[^'\\n]*')\\s*)?\\))",
                RegexOption.IGNORE_CASE,
            )
        private val ANCHOR_TAG_REGEX = Regex("<a\\b[^>]*>[\\s\\S]*?</a>", RegexOption.IGNORE_CASE)
        private val BR_TAG_REGEX = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
        private val P_TAG_REGEX = Regex("</?p\\s*>", RegexOption.IGNORE_CASE)
        private val BLOCKQUOTE_PREFIX_REGEX = Regex("^(?: {0,3}>[ \\t]?)+")
        private val LIST_PREFIX_REGEX = Regex("^ {0,3}(?:[-+*]|[0-9]+[.)])[ \\t]+")
        private val BLOCKQUOTE_DETECT_REGEX = Regex("(?m)^\\s*>\\s")
        private val LINK_BRACKET_REGEX = Regex("\\[[^]\\n]+]")
        private val HEADING_STRIP_REGEX = Regex("[^\\p{L}\\p{N}\\p{M}_\\s-]")
        private val HEADING_SPACE_REGEX = Regex("\\s")

        private const val MAX_CACHE_ENTRIES = 256
        private const val MAX_CACHE_CHARS = 500_000

        private data class Key(val text: String, val explicit: Boolean, val coolapk: Boolean)

        private val cache = LinkedHashMap<Key, MarkdownContent>()
        private var cachedChars = 0

        fun children(node: Node): List<Node> = buildList {
            var child = node.firstChild
            while (child != null) {
                add(child)
                child = child.next
            }
        }

        fun plainText(node: Node): String =
            when (node) {
                is Text -> node.literal
                is Code -> node.literal
                is FencedCodeBlock -> node.literal
                is IndentedCodeBlock -> node.literal
                is SoftLineBreak,
                is HardLineBreak -> "\n"
                is HtmlInline -> node.literal
                else ->
                    children(node).joinToString(
                        if (node is Block && node !is Paragraph && node !is Heading) "\n" else "",
                    ) {
                        plainText(it)
                    }
            }

        /** Fragments use percent encoding, not form encoding: a literal '+' stays a '+'. */
        internal fun anchorKey(url: String): String? {
            if (!url.startsWith("#")) return null
            return try {
                val anchor = URLDecoder.decode(url.substring(1).replace("+", "%2B"), "UTF-8")
                URLEncoder.encode(anchor, "UTF-8").replace("+", "%20")
            } catch (_: IllegalArgumentException) {
                null
            }
        }

        fun allowsUrl(value: String, image: Boolean = false): Boolean {
            if (value.isBlank() || value.any { it.code < 32 || it.code == 127 || it == '\\' })
                return false
            val trimmed = value.trim()
            if (trimmed.startsWith("//")) return false
            if (!image && trimmed.startsWith("#")) return true
            if (!image && (trimmed.startsWith("coolmarket://", ignoreCase = true) || trimmed.startsWith("coolapk://", ignoreCase = true))) {
                val parsed = CoolapkLink.parse(trimmed) ?: return false
                val route = parsed.segments.firstOrNull()?.lowercase() ?: return false
                return route in COOLMARKET_ROUTES &&
                    (parsed.segments.size >= 2 || parsed.query.isNotEmpty())
            }
            if (!image && CoolapkLink.normalizeAppLink(trimmed) != null) return true
            if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
                return CoolapkLink.normalizeExternal(trimmed) != null
            }
            if (!image && trimmed.startsWith("/") && CoolapkLink.parse(trimmed) != null) return true
            val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
            if (!uri.userInfo.isNullOrEmpty()) return false
            if (uri.scheme == null) return !image && !trimmed.startsWith("//")
            val scheme = uri.scheme.lowercase()
            return (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        }

        fun parse(
            source: String,
            explicit: Boolean = false,
            coolapk: Boolean = true,
        ): MarkdownContent {
            val key = Key(source, explicit, coolapk)
            synchronized(cache) {
                cache.remove(key)?.let {
                    cache[key] = it
                    return it
                }
            }
            fun plain(raw: String = source, norm: String = raw): MarkdownContent {
                val trimmed = norm.trim()
                val preview = if (trimmed.length > 240) "${trimmed.take(240)}…" else trimmed
                return MarkdownContent(
                    source = raw,
                    normalized = norm,
                    document = null,
                    isMarkdown = false,
                    htmlProvider = {
                        "<p>${org.jsoup.nodes.Entities.escape(norm).replace("\n", "<br>")}</p>"
                    },
                    preview = preview,
                    imageUrls = emptyList(),
                    headings = emptyMap(),
                )
            }
            if (source.length > 200000) return plain()
            // 纯文本不含任何 Markdown 或 HTML 触发字符时直接短路，避免构造 AST 与 Jsoup DOM。
            if (!explicit && isPlainTextFastPath(source)) {
                val normalizedPlain = if ('\r' in source) source.replace("\r\n", "\n") else source
                val fast = plain(source, normalizedPlain)
                putCache(key, fast)
                return fast
            }
            val result = runCatching {
                val nativeLinks = mutableMapOf<String, String>()
                val normalized = if (coolapk) normalize(source, nativeLinks) else source
                val document = parser.parse(normalized)
                val images = mutableListOf<String>()
                val headings = IdentityHashMap<Node, String>()
                val slugs = mutableMapOf<String, Int>()
                var count = 0
                var listItems = 0
                var detected = explicit
                var checkedBlockQuote = false
                var hasBlockQuoteSyntax = false
                var checkedLinkBracket = false
                var hasLinkBracketSyntax = false
                fun visit(node: Node, depth: Int) {
                    check(++count <= 10000 && depth <= 64)
                    if (
                        node is Heading ||
                            node is Code ||
                            node is FencedCodeBlock ||
                            node is IndentedCodeBlock ||
                            node is ThematicBreak ||
                            node is TableBlock ||
                            node is Emphasis ||
                            node is StrongEmphasis ||
                            node is Strikethrough ||
                            node is Image ||
                            node is TaskListItemMarker
                    )
                        detected = true
                    if (node is BlockQuote && !detected) {
                        if (!checkedBlockQuote) {
                            checkedBlockQuote = true
                            hasBlockQuoteSyntax = BLOCKQUOTE_DETECT_REGEX.containsMatchIn(normalized)
                        }
                        if (hasBlockQuoteSyntax) detected = true
                    }
                    if (node is ListItem) listItems++
                    if (node is Link) {
                        if (!detected) {
                            val label = plainText(node)
                            if (label !in nativeLinks) {
                                if (!checkedLinkBracket) {
                                    checkedLinkBracket = true
                                    hasLinkBracketSyntax = LINK_BRACKET_REGEX.containsMatchIn(source)
                                }
                                if (hasLinkBracketSyntax) detected = true
                            }
                        }
                        if (!allowsUrl(node.destination)) node.destination = ""
                    }
                    if (node is Image) {
                        if (allowsUrl(node.destination, image = true)) images.add(node.destination)
                        else node.destination = ""
                    }
                    if (node is Text && nativeLinks.isNotEmpty()) {
                        nativeLinks[node.literal]?.let { node.literal = it }
                    }
                    var child = node.firstChild
                    while (child != null) {
                        visit(child, depth + 1)
                        child = child.next
                    }
                    if (node is Heading) {
                        val slug =
                            plainText(node)
                                .trim()
                                .lowercase(java.util.Locale.ROOT)
                                .replace(HEADING_STRIP_REGEX, "")
                                .replace(HEADING_SPACE_REGEX, "-")
                        val index = slugs[slug] ?: 0
                        slugs[slug] = index + 1
                        headings[node] =
                            URLEncoder.encode(
                                    if (index == 0) slug else "$slug-$index",
                                    "UTF-8",
                                )
                                .replace("+", "%20")
                    }
                }
                visit(document, 0)
                detected = detected || listItems >= 2
                val text = plainText(document).trim()
                val restoredNormalized =
                    if (nativeLinks.isEmpty()) normalized
                    else
                        nativeLinks.entries.fold(normalized) { value, (marker, label) ->
                            val escaped = buildString(label.length) {
                                label.forEach { char ->
                                    if (char in "\\[]`*_") append('\\')
                                    append(char)
                                }
                            }
                            value.replace(marker, escaped)
                        }
                MarkdownContent(
                    source = source,
                    normalized = restoredNormalized,
                    document = document,
                    isMarkdown = detected,
                    htmlProvider = { renderSafeHtml(document, headings) },
                    preview = if (text.length > 240) "${text.take(240)}…" else text,
                    imageUrls = if (images.size <= 1) images else images.distinct(),
                    headings = headings,
                )
            }
                .getOrElse { plain() }
            putCache(key, result)
            return result
        }

        private fun putCache(key: Key, value: MarkdownContent) {
            synchronized(cache) {
                val existed = cache.remove(key) != null
                cache[key] = value
                if (!existed) {
                    cachedChars += key.text.length
                }
                while (cache.size > MAX_CACHE_ENTRIES || cachedChars > MAX_CACHE_CHARS) {
                    val first = cache.keys.first()
                    cachedChars -= first.text.length
                    cache.remove(first)
                }
            }
        }

        private fun renderSafeHtml(document: Node, headings: Map<Node, String>): String {
            val renderer =
                if (headings.isEmpty()) plainHtmlRenderer
                else
                    HtmlRenderer.builder()
                        .extensions(extensions)
                        .escapeHtml(true)
                        .attributeProviderFactory {
                            AttributeProvider { node, _, attributes ->
                                headings[node]?.let { attributes["id"] = it }
                            }
                        }
                        .build()
            val html = renderer.render(document)
            val safe = Jsoup.parseBodyFragment(html)
            safe.outputSettings().prettyPrint(false)
            safe.select("a[href='']").forEach { it.unwrap() }
            safe.select("img[src='']").forEach {
                it.replaceWith(org.jsoup.nodes.TextNode(it.attr("alt")))
            }
            return safe.body().html()
        }

        private fun isPlainTextFastPath(source: String): Boolean {
            var consecutiveSpaces = 0
            for (i in 0 until source.length) {
                val c = source[i]
                if (c == ' ') {
                    if (++consecutiveSpaces >= 4) return false
                    continue
                }
                consecutiveSpaces = 0
                when (c) {
                    '<', '&', '#', '*', '_', '`', '~', '[', ']', '>', '|', '-', '+', '=', '\t', '\\' ->
                        return false
                    '.', ')' -> if (i > 0 && source[i - 1] in '0'..'9') return false
                }
            }
            return true
        }

        private fun hasExactBacktickRun(text: String, fromIndex: Int, targetLength: Int): Boolean {
            var i = fromIndex
            val len = text.length
            while (i < len) {
                if (text[i] == '`') {
                    val start = i
                    while (i < len && text[i] == '`') i++
                    if (i - start == targetLength) return true
                } else {
                    i++
                }
            }
            return false
        }

        private fun normalize(source: String, nativeLinks: MutableMap<String, String>): String {
            var input = if ("<!--break-->" in source) source.replace("<!--break-->", "") else source
            if ('\r' in input) input = input.replace("\r\n", "\n")
            val output = StringBuilder(input.length + 16)
            var fenceChar: Char? = null
            var fenceLength = 0
            var inlineDelimiter: String? = null
            var offset = 0
            fun normal(text: String): String {
                if (text.isEmpty()) return text
                var current = text
                if (current.contains("<a", ignoreCase = true)) {
                    // 酷安会把 Markdown 链接/图片括号内的 URL 改写成 <a>，先还原真实 href 避免破坏语法。
                    if ("](" in current) {
                        current =
                            MARKDOWN_ANCHOR_DEST_REGEX.replace(current) { match ->
                                val anchor = Jsoup.parseBodyFragment(match.groupValues[1]).selectFirst("a")
                                val href = anchor?.attr("href")?.trim().orEmpty()
                                val isFeedLink =
                                    anchor?.classNames()?.any { it.startsWith("feed-link-") } == true
                                if (isFeedLink && href.isNotEmpty() && allowsUrl(href)) {
                                    "](${href.replace(" ", "%20").replace("(", "%28").replace(")", "%29")}"
                                } else {
                                    match.value
                                }
                            }
                    }
                    current =
                        ANCHOR_TAG_REGEX.replace(current) { match ->
                            val anchor = Jsoup.parseBodyFragment(match.value).selectFirst("a")
                            if (
                                anchor == null ||
                                    anchor.classNames().none { it.startsWith("feed-link-") }
                            )
                                match.value
                            else if (!allowsUrl(anchor.attr("href"))) anchor.text()
                            else {
                                val href = anchor.attr("href").trim()
                                val marker = "\uE000C001${nativeLinks.size}\uE001"
                                nativeLinks[marker] = anchor.text()
                                "[$marker](${href.replace(" ", "%20").replace("(", "%28").replace(")", "%29")})"
                            }
                        }
                }
                if (current.contains("<br", ignoreCase = true)) {
                    current = BR_TAG_REGEX.replace(current, "\n")
                }
                if (current.contains("<p", ignoreCase = true) || current.contains("</p", ignoreCase = true)) {
                    current = P_TAG_REGEX.replace(current, "\n\n")
                }
                return if ('&' in current) {
                    org.jsoup.parser.Parser.unescapeEntities(current, false)
                } else {
                    current
                }
            }
            for (line in input.split('\n')) {
                val hasPotentialFence = '`' in line || '~' in line
                val container =
                    if (hasPotentialFence) {
                        LIST_PREFIX_REGEX.replace(BLOCKQUOTE_PREFIX_REGEX.replace(line, ""), "")
                    } else {
                        line
                    }
                val opening = if (hasPotentialFence) FENCE_REGEX.find(container) else null
                if (fenceChar != null) {
                    output.appendLine(line)
                    if (
                        opening != null &&
                            opening.groupValues[1][0] == fenceChar &&
                            opening.groupValues[1].length >= fenceLength &&
                            container.substring(opening.range.last + 1).isBlank()
                    )
                        fenceChar = null
                } else if (inlineDelimiter == null && opening != null) {
                    fenceChar = opening.groupValues[1][0]
                    fenceLength = opening.groupValues[1].length
                    output.appendLine(line)
                } else if (
                    inlineDelimiter == null && (line.startsWith("    ") || line.startsWith('\t'))
                )
                    output.appendLine(line)
                else if ('`' !in line) {
                    output.appendLine(if (inlineDelimiter == null) normal(line) else line)
                } else {
                    var position = 0
                    for (run in BACKTICK_RUNS_REGEX.findAll(line)) {
                        val text = line.substring(position, run.range.first)
                        output.append(if (inlineDelimiter == null) normal(text) else text)
                        val delimiter = run.value
                        if (inlineDelimiter == delimiter) inlineDelimiter = null
                        else if (inlineDelimiter == null) {
                            var slashes = 0
                            var idx = run.range.first - 1
                            while (idx >= 0 && line[idx] == '\\') {
                                slashes++
                                idx--
                            }
                            if (
                                slashes % 2 == 0 &&
                                    hasExactBacktickRun(
                                        input,
                                        offset + run.range.last + 1,
                                        delimiter.length,
                                    )
                            )
                                inlineDelimiter = delimiter
                        }
                        output.append(delimiter)
                        position = run.range.last + 1
                    }
                    val rest = line.substring(position)
                    output.appendLine(if (inlineDelimiter == null) normal(rest) else rest)
                }
                offset += line.length + 1
            }
            return output.toString()
        }
    }
}
