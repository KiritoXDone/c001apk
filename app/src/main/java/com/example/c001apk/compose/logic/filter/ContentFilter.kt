package com.example.c001apk.compose.logic.filter

import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.markdown.MarkdownContent
import java.text.Normalizer
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.jsoup.Jsoup

@Serializable
enum class FilterKind(val title: String) { TEXT("关键词"), AUTHOR("用户"), TOPIC("话题") }

@Serializable
enum class FilterScope(val title: String) { FEED("动态"), COMMENT("评论"), USER("用户卡片") }

@Serializable
data class ContentRule(
    val id: String,
    val title: String,
    val kind: FilterKind = FilterKind.TEXT,
    val terms: List<String>,
    val exceptions: List<String> = emptyList(),
    val scopes: Set<FilterScope> = FilterScope.entries.toSet(),
    val enabled: Boolean = true,
) {
    fun validate() {
        require(id.isNotBlank() && id.length <= 100 && title.isNotBlank() && title.length <= 80) { "请填写规则名称" }
        require(terms.isNotEmpty() && terms.size <= 50 && exceptions.size <= 50) { "匹配词需为 1 至 50 项" }
        require((terms + exceptions).all { normalizeFilterText(it).isNotBlank() && it.length <= 128 }) { "每项需为 1 至 128 个可见字符" }
        require(scopes.isNotEmpty()) { "请至少选择一个生效范围" }
        if (kind == FilterKind.AUTHOR) require(terms.all { AUTHOR_UID_REGEX.matches(it) }) { "用户规则请填写数字 UID" }
    }
}

@Serializable
data class ContentFilterPreferences(
    val enabled: Boolean = false,
    val hideFiltered: Boolean = false,
    val scopes: Set<FilterScope> = FilterScope.entries.toSet(),
    val rules: List<ContentRule> = emptyList(),
    val allowedAuthors: Set<String> = emptySet(),
    val allowedContent: Set<String> = emptySet(),
    val twilight: TwilightRuleSet? = null,
    val twilightStrict: Boolean = false,
    val disabledTwilightRules: Set<String> = emptySet(),
) {
    internal fun validateStructure() {
        require(rules.size <= 200 && rules.map { it.id }.distinct().size == rules.size) { "最多保存 200 条不同规则" }
        require(allowedAuthors.size <= 1000 && allowedContent.size <= 1000) { "例外已达上限，请先清理" }
        rules.forEach { it.validate() }
        twilight?.validate()
        require(disabledTwilightRules.size <= 10000 && disabledTwilightRules.all { it.startsWith("twilight:") && it.length <= 109 })
    }

    private fun validatePersonalSize(totalChars: Int) {
        if (totalChars > MAX_PERSONAL_JSON_CHARS) {
            val personal = copy(twilight = null, twilightStrict = false, disabledTwilightRules = emptySet())
            require(codec.encodeToString(personal).length <= MAX_PERSONAL_JSON_CHARS) {
                "个人规则内容过多，请减少匹配词或例外"
            }
        }
    }

    fun encode(): String {
        validateStructure()
        val encoded = codec.encodeToString(this)
        validatePersonalSize(encoded.length)
        require(encoded.length <= MAX_JSON_CHARS) { "规则内容过多，请减少匹配词或例外" }
        // 写入编码后顺带回填解码缓存，避免紧随其后的 UI 订阅在主线程重复解析校验。
        cachedDecode = encoded to this
        return encoded
    }

    companion object {
        private const val MAX_PERSONAL_JSON_CHARS = 512 * 1024
        private const val MAX_JSON_CHARS = 2 * 1024 * 1024
        private val codec = Json { ignoreUnknownKeys = true }
        private val emptyPreferences = ContentFilterPreferences()

        @Volatile
        private var cachedDecode: Pair<String, ContentFilterPreferences>? = null

        fun decode(value: String): ContentFilterPreferences {
            if (value.isEmpty()) return emptyPreferences
            cachedDecode?.let { (raw, prefs) ->
                if (raw === value || raw == value) return prefs
            }
            val decoded = runCatching {
                require(value.length <= MAX_JSON_CHARS)
                codec.decodeFromString<ContentFilterPreferences>(value).also {
                    it.validateStructure()
                    it.validatePersonalSize(value.length)
                }
            }.getOrElse { emptyPreferences }
            cachedDecode = value to decoded
            return decoded
        }
    }
}

data class FilterInput(
    val scope: FilterScope,
    val key: String?,
    val author: String?,
    val text: String,
    val topics: List<String> = emptyList(),
    val topicIds: List<String> = emptyList(),
)

data class ContentFilterMatch(val ruleId: String, val reason: String)

/** Public TG-Twilight filtering semantics, implemented with native models; no remote regex. */
class ContentFilterEngine(private val preferences: ContentFilterPreferences) {
    private class CompiledRule(
        val rule: ContentRule,
        val termList: List<String>,
        val termSet: Set<String>,
        val rawTermSet: Set<String>,
        val exceptions: List<String>,
    )

    val isEnabled = preferences.enabled && preferences.scopes.isNotEmpty() &&
        (preferences.rules.any { it.enabled } || preferences.twilight?.rules?.isNotEmpty() == true)
    val shouldHideFiltered = isEnabled && preferences.hideFiltered
    private val twilight by lazy { TwilightFilterEngine(preferences) }
    private val rules by lazy {
        preferences.rules.filter { it.enabled }.map { rule ->
            val normalizedTerms = if (rule.kind == FilterKind.AUTHOR) emptyList() else rule.terms.map(::normalizeFilterText)
            CompiledRule(
                rule = rule,
                termList = normalizedTerms,
                termSet = if (rule.kind == FilterKind.TOPIC) normalizedTerms.toHashSet() else emptySet(),
                rawTermSet = if (rule.kind == FilterKind.AUTHOR) rule.terms.toHashSet() else emptySet(),
                exceptions = if (rule.kind == FilterKind.TEXT) rule.exceptions.map(::normalizeFilterText) else emptyList(),
            )
        }
    }

    fun match(input: FilterInput): ContentFilterMatch? {
        if (!isEnabled || input.scope !in preferences.scopes ||
            input.author in preferences.allowedAuthors || input.key in preferences.allowedContent) return null
        var cachedSentences: List<String>? = null
        fun sentences(): List<String> =
            cachedSentences ?: visibleFilterText(input.text).split(SENTENCE_SPLIT_REGEX).also { cachedSentences = it }
        var cachedNormalizedTopics: List<String>? = null
        fun normalizedTopics(): List<String> =
            cachedNormalizedTopics ?: input.topics.map(::normalizeFilterText).also { cachedNormalizedTopics = it }

        for (compiled in rules) {
            val rule = compiled.rule
            if (input.scope !in rule.scopes) continue
            val matched = when (rule.kind) {
                FilterKind.AUTHOR -> input.author != null && input.author in compiled.rawTermSet
                FilterKind.TOPIC -> input.topics.isNotEmpty() && normalizedTopics().any { it in compiled.termSet }
                FilterKind.TEXT -> sentences().any { sentence ->
                    compiled.exceptions.none(sentence::contains) && compiled.termList.any(sentence::contains)
                }
            }
            if (matched) return ContentFilterMatch(rule.id, rule.title)
        }
        return twilight.match(input, ::sentences)
    }

    fun match(item: HomeFeedResponse.Data, scope: FilterScope? = null): ContentFilterMatch? =
        if (isEnabled) item.filterInput(scope)?.let(::match) else null

    fun shouldHide(input: FilterInput): Boolean = shouldHideFiltered && match(input) != null

    fun shouldHide(item: HomeFeedResponse.Data, scope: FilterScope? = null): Boolean =
        shouldHideFiltered && match(item, scope) != null

    companion object {
        val EMPTY = ContentFilterEngine(ContentFilterPreferences())
        @Volatile
        private var cachedJsonEngine: Pair<String, ContentFilterEngine>? = null

        @Volatile
        private var cachedPrefsEngine: Pair<ContentFilterPreferences, ContentFilterEngine>? = null

        fun forJson(json: String): ContentFilterEngine {
            cachedJsonEngine?.let { (raw, engine) ->
                if (raw === json || raw == json) return engine
            }
            val engine = forPreferences(ContentFilterPreferences.decode(json))
            cachedJsonEngine = json to engine
            return engine
        }

        fun forPreferences(preferences: ContentFilterPreferences): ContentFilterEngine {
            cachedPrefsEngine?.let { (cached, engine) ->
                if (cached === preferences || cached == preferences) return engine
            }
            val engine = ContentFilterEngine(preferences)
            cachedPrefsEngine = preferences to engine
            return engine
        }
    }
}

private val AUTHOR_UID_REGEX = Regex("[1-9][0-9]{0,19}")
private val SENTENCE_SPLIT_REGEX = Regex("[。！？!?；;\\r\\n]+")

fun normalizeFilterText(value: String): String {
    if (value.isEmpty()) return ""
    val nfkc = if (Normalizer.isNormalized(value, Normalizer.Form.NFKC)) value
    else Normalizer.normalize(value, Normalizer.Form.NFKC)
    val lowered = nfkc.lowercase(Locale.ROOT)
    val out = StringBuilder(lowered.length)
    var inHorizontalSpace = false
    for (i in 0 until lowered.length) {
        val c = lowered[i]
        if (isInvisibleFilterChar(c)) continue
        if (c == ' ' || c == '\t' || c == '\u000B' || c == '\u000C') {
            if (!inHorizontalSpace) {
                out.append(' ')
                inHorizontalSpace = true
            }
        } else {
            inHorizontalSpace = false
            out.append(c)
        }
    }
    return out.toString().trim()
}

private fun isInvisibleFilterChar(c: Char): Boolean =
    (c in '\u200b'..'\u200f') || (c in '\u202a'..'\u202e') || c == '\u2060' || c == '\ufeff'

private fun mayContainMarkupOrHtml(value: String): Boolean {
    var consecutiveSpaces = 0
    for (i in 0 until value.length) {
        val c = value[i]
        if (c == ' ') {
            if (++consecutiveSpaces >= 4) return true
            continue
        }
        consecutiveSpaces = 0
        when (c) {
            '<', '&', '#', '*', '_', '`', '~', '[', ']', '>', '|', '-', '+', '=', '\t', '\\' -> return true
            '.', ')' -> if (i > 0 && value[i - 1] in '0'..'9') return true
        }
    }
    return false
}

fun visibleFilterText(value: String): String {
    if (value.isEmpty()) return ""
    if (!mayContainMarkupOrHtml(value)) return normalizeFilterText(value)
    val markdown = MarkdownContent.parse(value)
    if (!markdown.isMarkdown && '<' !in value && '&' !in value) {
        return normalizeFilterText(value)
    }
    val document = Jsoup.parseBodyFragment(if (markdown.isMarkdown) markdown.html else value)
    document.select("script,style,template,noscript,[hidden],[aria-hidden=true]").remove()
    document.select("br,p,div,li,blockquote,h1,h2,h3").forEach { it.appendText("\n") }
    return normalizeFilterText(document.body().wholeText())
}

fun HomeFeedResponse.Data.filterInput(scope: FilterScope? = null): FilterInput? {
    val resolved = scope ?: when (entityType) {
        "feed" -> FilterScope.FEED
        "feed_reply" -> FilterScope.COMMENT
        "user" -> FilterScope.USER
        else -> return null // Messages, notices and server control cards are never filtered as posts.
    }
    return FilterInput(
        resolved, id?.takeIf(String::isNotBlank)?.let { "${resolved.name}:$it" },
        uid?.takeIf(String::isNotBlank) ?: id.takeIf { resolved == FilterScope.USER },
        if (resolved == FilterScope.USER) listOfNotNull(username, bio, description).joinToString("\n")
        else listOfNotNull(messageTitle, title, message, articleFilterText(messageRawOutput)).joinToString("\n"),
        tags.orEmpty().split(',', '#').map(String::trim).filter(String::isNotBlank) +
            listOfNotNull(ttitle) + relationRows.orEmpty().mapNotNull { it.title },
        relationRows.orEmpty().filter { it.entityType == "topic" }.mapNotNull { it.id },
    )
}

/** Only rendered fields count; image URLs and article metadata must not trigger text rules. */
internal fun articleFilterText(raw: String?): String? = runCatching {
    if (raw.isNullOrBlank()) return null
    val rows = Json.parseToJsonElement(raw) as? JsonArray ?: return null
    rows.mapNotNull { it as? JsonObject }.joinToString("\n") { row ->
        fun text(key: String) = (row[key] as? JsonPrimitive)?.contentOrNull
        when (text("type")) {
            "text" -> text("message").orEmpty()
            "image" -> text("description").orEmpty()
            "shareUrl" -> listOfNotNull(text("title"), text("subTitle")).joinToString("\n")
            else -> ""
        }
    }
}.getOrNull()

fun HomeFeedResponse.ForwardSourceFeed.filterInput() = FilterInput(
    FilterScope.FEED, id?.takeIf(String::isNotBlank)?.let { "FEED:$it" }, uid,
    listOfNotNull(messageTitle, message).joinToString("\n"),
)
