package com.example.c001apk.compose.logic.mcp

import com.example.c001apk.compose.logic.export.ContentExport
import com.example.c001apk.compose.logic.filter.ContentFilterEngine
import com.example.c001apk.compose.logic.filter.ContentFilterStore
import com.example.c001apk.compose.logic.filter.FilterInput
import com.example.c001apk.compose.logic.filter.FilterScope
import com.example.c001apk.compose.logic.filter.articleFilterText
import com.example.c001apk.compose.logic.filter.filterInput
import com.example.c001apk.compose.logic.model.FeedArticleContentBean
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.repository.BlackListRepo
import com.example.c001apk.compose.logic.repository.NetworkRepo
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.util.CookieUtil
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.net.URLDecoder
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.jsoup.Jsoup

@Singleton
class CoolapkMcpReader @Inject constructor(
    private val networkRepo: NetworkRepo,
    private val blackListRepo: BlackListRepo,
    private val contentFilterStore: ContentFilterStore,
) {
    private val gson = Gson()
    private val articleListType = object : TypeToken<List<FeedArticleContentBean>>() {}.type

    suspend fun read(name: String, args: JsonObject): McpToolResult {
        val initialRevision = CookieUtil.accountSession.revision
        val page = args["page"]?.jsonPrimitive?.intOrNull ?: 1
        val queryTag = if (name == "get_topic") {
            args["tag"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        } else {
            null
        }

        return try {
            val filterEngine = ContentFilterEngine.forPreferences(contentFilterStore.data.first())
            if (isSessionChanged(initialRevision)) {
                return finalizeResult(ACCOUNT_SWITCHED_MESSAGE, isError = true)
            }
            val primaryState = fetchPrimary(name, args, page, initialRevision)
            if (isSessionChanged(initialRevision)) {
                return finalizeResult(ACCOUNT_SWITCHED_MESSAGE, isError = true)
            }

            when (primaryState) {
                is LoadingState.Error -> finalizeResult(primaryState.errMsg, isError = true)
                is LoadingState.Empty,
                is LoadingState.Loading,
                -> finalizeResult(EMPTY_CONTENT_MESSAGE, isError = false, initialRevision = initialRevision)

                is LoadingState.Success -> {
                    val items = mutableListOf<HomeFeedResponse.Data>()
                    when (val response = primaryState.response) {
                        is List<*> -> response.filterIsInstanceTo(items)
                        is HomeFeedResponse.Data -> items.add(response)
                    }

                    var preverifiedTopic: HomeFeedResponse.Data? = null
                    if (name == "get_topic") {
                        val topic = items.firstOrNull()
                            ?: return finalizeResult(EMPTY_CONTENT_MESSAGE, isError = false, initialRevision = initialRevision)
                        val normalizedTopic = topic.copy(entityType = "topic")
                        if (!isTopicVisible(normalizedTopic, queryTag, filterEngine)) {
                            return finalizeResult(EMPTY_CONTENT_MESSAGE, isError = false, initialRevision = initialRevision)
                        }
                        if (isSessionChanged(initialRevision)) {
                            return finalizeResult(ACCOUNT_SWITCHED_MESSAGE, isError = true)
                        }
                        items[0] = normalizedTopic
                        preverifiedTopic = normalizedTopic

                        val discussionError = appendTopicDiscussion(
                            topic = normalizedTopic,
                            fallbackTag = queryTag.orEmpty(),
                            page = page,
                            initialRevision = initialRevision,
                            target = items,
                        )
                        if (discussionError != null) return discussionError
                    }

                    formatItems(
                        toolName = name,
                        items = items,
                        queryTag = queryTag,
                        preverifiedTopic = preverifiedTopic,
                        initialRevision = initialRevision,
                        filterEngine = filterEngine,
                    )
                }
            }
        } catch (e: CancellationException) {
            if (currentCoroutineContext().isActive && isSessionChanged(initialRevision)) {
                finalizeResult(ACCOUNT_SWITCHED_MESSAGE, isError = true)
            } else {
                throw e
            }
        }
    }

    private fun isSessionChanged(initialRevision: Long): Boolean =
        CookieUtil.accountSession.revision != initialRevision

    private suspend fun fetchPrimary(
        name: String,
        args: JsonObject,
        page: Int,
        initialRevision: Long,
    ): LoadingState<*> = when (name) {
        "search" -> {
            val query = args["query"]?.jsonPrimitive?.content?.trim().orEmpty()
            val searchType = when (args["type"]?.jsonPrimitive?.contentOrNull) {
                "topic" -> "feedTopic"
                "user" -> "user"
                else -> "feed"
            }
            networkRepo.getSearch(
                type = searchType,
                feedType = "all",
                sort = "default",
                keyWord = query,
                pageType = null,
                pageParam = null,
                page = page,
                lastItem = null,
                verifyCaptcha = false,
                expectedAccountRevision = initialRevision,
            ).first()
        }

        "get_feed" -> {
            val id = args["id"]?.jsonPrimitive?.content.orEmpty()
            networkRepo.getFeedContent(
                url = "/v6/feed/detail?id=$id",
                verifyCaptcha = false,
                expectedAccountRevision = initialRevision,
            ).first()
        }

        "get_replies" -> {
            val id = args["id"]?.jsonPrimitive?.content.orEmpty()
            networkRepo.getFeedContentReply(
                id = id,
                listType = "lastupdate_desc",
                page = page,
                firstItem = null,
                lastItem = null,
                discussMode = 1,
                feedType = "feed",
                blockStatus = 0,
                fromFeedAuthor = 0,
                verifyCaptcha = false,
                expectedAccountRevision = initialRevision,
            ).first()
        }

        "get_user" -> {
            val uid = args["uid"]?.jsonPrimitive?.content.orEmpty()
            networkRepo.getUserSpace(
                uid = uid,
                verifyCaptcha = false,
                expectedAccountRevision = initialRevision,
            ).first()
        }

        "get_topic" -> {
            val tag = args["tag"]?.jsonPrimitive?.content?.trim().orEmpty()
            networkRepo.getTopicLayout(
                url = "/v6/topic/newTagDetail",
                tag = tag,
                id = null,
                verifyCaptcha = false,
                expectedAccountRevision = initialRevision,
            ).first()
        }

        else -> throw IllegalArgumentException("Unsupported MCP tool: $name")
    }

    private suspend fun appendTopicDiscussion(
        topic: HomeFeedResponse.Data,
        fallbackTag: String,
        page: Int,
        initialRevision: Long,
        target: MutableList<HomeFeedResponse.Data>,
    ): McpToolResult? {
        val tabs = topic.tabList.orEmpty()
        var discussionTabUrl: String? = null
        var discussionTabTitle: String? = null
        for (tab in tabs) {
            val normalizedUrl = normalizeTopicDiscussionUrl(tab.url.orEmpty())
            if (normalizedUrl != null) {
                discussionTabUrl = normalizedUrl
                discussionTabTitle = tab.title?.takeIf(String::isNotBlank) ?: "讨论"
                break
            }
        }
        if (discussionTabUrl == null && tabs.isEmpty()) return null

        val discussionState = if (discussionTabUrl != null) {
            networkRepo.getDataList(
                url = discussionTabUrl,
                title = discussionTabTitle.orEmpty(),
                subTitle = "",
                lastItem = null,
                page = page,
                verifyCaptcha = false,
                expectedAccountRevision = initialRevision,
            ).first()
        } else {
            val resolvedTag = topic.title?.takeIf(String::isNotBlank) ?: fallbackTag
            networkRepo.getSearch(
                type = "feed",
                feedType = "all",
                sort = "default",
                keyWord = resolvedTag,
                pageType = "tag",
                pageParam = resolvedTag,
                page = page,
                lastItem = null,
                verifyCaptcha = false,
                expectedAccountRevision = initialRevision,
            ).first()
        }

        if (isSessionChanged(initialRevision)) {
            return finalizeResult(ACCOUNT_SWITCHED_MESSAGE, isError = true)
        }

        return when (discussionState) {
            is LoadingState.Error -> finalizeResult(discussionState.errMsg, isError = true)
            is LoadingState.Success -> {
                target.addAll(discussionState.response.filter { it.entityType == "feed" })
                null
            }
            else -> null
        }
    }

    private suspend fun formatItems(
        toolName: String,
        items: List<HomeFeedResponse.Data>,
        queryTag: String?,
        preverifiedTopic: HomeFeedResponse.Data?,
        initialRevision: Long,
        filterEngine: ContentFilterEngine,
    ): McpToolResult {
        val rows = mutableListOf<String>()
        for (raw in items) {
            if (isSessionChanged(initialRevision)) {
                return finalizeResult(ACCOUNT_SWITCHED_MESSAGE, isError = true)
            }
            val resolvedType = when (toolName) {
                "get_feed" -> "feed"
                "get_user" -> "user"
                else -> raw.entityType
            } ?: continue
            if (resolvedType !in ALLOWED_ENTITY_TYPES) continue

            val sanitized = if (preverifiedTopic != null && raw === preverifiedTopic) {
                preverifiedTopic
            } else {
                val authorUids = collectAuthorUids(raw, resolvedType)
                val normalized = normalizeIdentity(raw, resolvedType)
                sanitizeIfVisible(
                    item = normalized,
                    authorUids = authorUids,
                    queryTag = if (resolvedType == "topic") queryTag else null,
                    filterEngine = filterEngine,
                ) ?: continue
            }

            if (isSessionChanged(initialRevision)) {
                return finalizeResult(ACCOUNT_SWITCHED_MESSAGE, isError = true)
            }

            val uid = sanitized.uid?.takeIf(String::isNotBlank)
            val username = sanitized.username?.takeIf(String::isNotBlank) ?: "匿名用户"
            val author = "$username (UID ${uid ?: "未知"})"

            val formatted = when (resolvedType) {
                "feed" -> if (toolName == "get_feed") {
                    val articles = parseArticleList(sanitized.messageRawOutput)
                    ContentExport.markdown(
                        feed = sanitized,
                        article = articles,
                        comments = emptyList(),
                        note = null,
                        includeComments = false,
                    ).trim()
                } else {
                    val replyCount = sanitized.replynum ?: sanitized.commentnum ?: "未知"
                    val title = plainText(sanitized.messageTitle ?: sanitized.title)
                    val summarySource = sanitized.message?.takeIf(String::isNotBlank)
                        ?: articleFilterText(sanitized.messageRawOutput)
                    val body = plainText(summarySource)
                    listOfNotNull(
                        "### 动态 ${sanitized.id.orEmpty()} · $author · 评论 $replyCount",
                        title.takeIf(String::isNotEmpty),
                        body.takeIf(String::isNotEmpty),
                    ).joinToString("\n")
                }

                "feed_reply" -> listOfNotNull(
                    "### 评论 ${sanitized.id.orEmpty()} · $author",
                    plainText(sanitized.message).takeIf(String::isNotEmpty),
                ).joinToString("\n")

                "user" -> listOfNotNull(
                    "### $author",
                    plainText(sanitized.bio?.takeIf(String::isNotBlank) ?: sanitized.description)
                        .takeIf(String::isNotEmpty),
                ).joinToString("\n")

                "topic" -> listOfNotNull(
                    "### 话题 ${plainText(sanitized.title)}",
                    plainText(
                        sanitized.description?.takeIf(String::isNotBlank)
                            ?: sanitized.intro?.takeIf(String::isNotBlank)
                            ?: sanitized.message,
                    ).takeIf(String::isNotEmpty),
                ).joinToString("\n")

                else -> continue
            }

            if (formatted.isNotEmpty()) {
                rows.add(formatted)
                if (rows.size >= MAX_OUTPUT_ROWS) break
            }
        }

        if (isSessionChanged(initialRevision)) {
            return finalizeResult(ACCOUNT_SWITCHED_MESSAGE, isError = true)
        }

        val output = rows.joinToString("\n\n")
        if (output.isEmpty()) {
            return finalizeResult(EMPTY_CONTENT_MESSAGE, isError = false, initialRevision = initialRevision)
        }
        return finalizeResult(output, isError = false, initialRevision = initialRevision)
    }

    // 保留所有候选作者 UID，避免嵌套 userInfo 或 fromuid 与顶层字段不一致时漏检。
    private fun collectAuthorUids(
        raw: HomeFeedResponse.Data,
        resolvedType: String,
    ): List<String> = buildList {
        raw.uid?.takeIf(String::isNotBlank)?.let(::add)
        raw.userInfo?.uid?.takeIf(String::isNotBlank)?.let(::add)
        raw.fromuid?.takeIf(String::isNotBlank)?.let(::add)
        if (resolvedType == "user") {
            raw.id?.takeIf(String::isNotBlank)?.let(::add)
        }
    }.distinct()

    private fun normalizeIdentity(
        raw: HomeFeedResponse.Data,
        resolvedType: String,
    ): HomeFeedResponse.Data {
        val resolvedUid = raw.uid?.takeIf(String::isNotBlank)
            ?: raw.userInfo?.uid?.takeIf(String::isNotBlank)
            ?: raw.fromuid?.takeIf(String::isNotBlank)
            ?: if (resolvedType == "user") raw.id?.takeIf(String::isNotBlank) else null
        val resolvedUsername = raw.username?.takeIf(String::isNotBlank)
            ?: raw.userInfo?.username?.takeIf(String::isNotBlank)
        return raw.copy(
            entityType = resolvedType,
            uid = resolvedUid ?: raw.uid,
            username = resolvedUsername ?: raw.username,
        )
    }

    private suspend fun isTopicVisible(
        topic: HomeFeedResponse.Data,
        queryTag: String?,
        filterEngine: ContentFilterEngine,
    ): Boolean {
        val candidateTopics = listOfNotNull(
            topic.title?.takeIf(String::isNotBlank),
            queryTag?.takeIf(String::isNotBlank),
        ).distinct()
        for (candidate in candidateTopics) {
            if (blackListRepo.checkTopic(candidate)) return false
        }
        if (filterEngine.isEnabled) {
            val input = FilterInput(
                scope = FilterScope.FEED,
                key = topic.id?.takeIf(String::isNotBlank)?.let { "TOPIC:$it" },
                author = null,
                text = listOfNotNull(topic.title, topic.description, topic.intro, topic.message).joinToString("\n"),
                topics = candidateTopics,
                topicIds = listOfNotNull(topic.id?.takeIf(String::isNotBlank)),
            )
            if (filterEngine.match(input) != null) return false
        }
        return true
    }

    private suspend fun sanitizeIfVisible(
        item: HomeFeedResponse.Data,
        authorUids: List<String>,
        queryTag: String?,
        filterEngine: ContentFilterEngine,
    ): HomeFeedResponse.Data? {
        if (item.entityType == "topic") {
            return if (isTopicVisible(item, queryTag, filterEngine)) item else null
        }

        if (filterEngine.match(item) != null) return null
        if (filterEngine.isEnabled) {
            for (uid in authorUids) {
                if (uid != item.uid && filterEngine.match(item.copy(uid = uid)) != null) {
                    return null
                }
            }
        }

        for (uid in authorUids) {
            if (blackListRepo.checkUid(uid)) return null
        }

        if (item.entityType == "feed") {
            val relatedTopics = buildList {
                item.ttitle?.takeIf(String::isNotBlank)?.let(::add)
                item.tags.orEmpty()
                    .split(',', '#')
                    .map(String::trim)
                    .filter(String::isNotEmpty)
                    .forEach(::add)
                item.relationRows.orEmpty()
                    .mapNotNull { it.title?.takeIf(String::isNotBlank) }
                    .forEach(::add)
            }.distinct()
            for (topic in relatedTopics) {
                if (blackListRepo.checkTopic(topic)) return null
            }
        }

        val forward = item.forwardSourceFeed ?: return item
        val forwardHidden = filterEngine.match(forward.filterInput()) != null ||
            (forward.uid?.takeIf(String::isNotBlank)?.let { blackListRepo.checkUid(it) } == true)
        return if (forwardHidden) item.copy(forwardSourceFeed = null) else item
    }

    private fun parseArticleList(raw: String?): List<FeedArticleContentBean>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            gson.fromJson<List<FeedArticleContentBean>>(raw, articleListType)
                ?.filter { it.type in ARTICLE_BLOCK_TYPES }
        }.getOrNull()
    }

    companion object {
        private const val MAX_OUTPUT_ROWS = 20
        private const val MAX_PLAIN_CODE_POINTS = 800
        private const val MAX_OUTPUT_CODE_POINTS = 40_000
        private const val ACCOUNT_SWITCHED_MESSAGE = "账号已切换，请重新查询"
        private const val EMPTY_CONTENT_MESSAGE = "没有可显示的内容"
        private const val DEFAULT_ERROR_MESSAGE = "读取失败，请稍后重试"
        private const val TRUNCATED_SUFFIX = "\n（内容已截断）"
        private val TRUNCATED_SUFFIX_CODE_POINTS = TRUNCATED_SUFFIX.codePointCount(0, TRUNCATED_SUFFIX.length)

        private val ALLOWED_ENTITY_TYPES = setOf("user", "feed", "topic", "feed_reply")
        private val ARTICLE_BLOCK_TYPES = setOf("text", "image", "shareUrl")
        private val ALLOWED_TOPIC_PATHS = setOf("/topic/tagFeedList", "/v6/topic/tagFeedList")
        private val CONTROL_OR_SPACE_REGEX = Regex("[\\u0000-\\u0020\\u007F]")

        // 解包已知 /page?url=... 容器并校验最终相对路径，兼容 # 前缀与 URL 编码地址。
        internal fun normalizeTopicDiscussionUrl(rawUrl: String): String? {
            if (rawUrl.isEmpty() || CONTROL_OR_SPACE_REGEX.containsMatchIn(rawUrl)) return null
            val candidate = rawUrl.removePrefix("#")
            val candidatePath = candidate.substringBefore('?')
            if (candidate.isEmpty() || candidate.startsWith("//") || "://" in candidatePath) return null
            val unwrapped = if (candidate.startsWith("/page?url=")) {
                val rawInner = candidate.removePrefix("/page?url=")
                if (rawInner.startsWith("%2f", ignoreCase = true)) {
                    runCatching { URLDecoder.decode(rawInner.substringBefore('&'), "UTF-8") }.getOrNull()
                        ?: return null
                } else {
                    rawInner
                }
            } else {
                candidate
            }
            if (CONTROL_OR_SPACE_REGEX.containsMatchIn(unwrapped) || '?' !in unwrapped) return null
            val path = unwrapped.substringBefore('?')
            if (path !in ALLOWED_TOPIC_PATHS) return null
            return candidate
        }

        internal fun finalizeResult(
            text: String,
            isError: Boolean,
            initialRevision: Long? = null,
        ): McpToolResult {
            if (isError) {
                val sanitized = plainText(text).ifEmpty { DEFAULT_ERROR_MESSAGE }
                return McpToolResult(sanitized, isError = true)
            }
            val finalText = if (text.codePointCount(0, text.length) > MAX_OUTPUT_CODE_POINTS) {
                val budget = (MAX_OUTPUT_CODE_POINTS - TRUNCATED_SUFFIX_CODE_POINTS).coerceAtLeast(0)
                "${truncateCodePoints(text, budget)}$TRUNCATED_SUFFIX"
            } else {
                text
            }
            return McpToolResult(
                text = finalText,
                isError = false,
                isValidBeforeWrite = initialRevision?.let { rev ->
                    { CookieUtil.accountSession.revision == rev }
                },
                invalidatedText = if (initialRevision != null) ACCOUNT_SWITCHED_MESSAGE else null,
            )
        }

        internal fun plainText(source: String?): String {
            if (source.isNullOrBlank()) return ""
            val document = Jsoup.parseBodyFragment(source.replace("<!--break-->", ""))
            document.select("script,style,template,noscript,[hidden],[aria-hidden=true]").remove()
            document.select("br,p,div,li,blockquote,h1,h2,h3").forEach { it.appendText("\n") }
            val text = document.body().wholeText()
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .lines()
                .joinToString("\n") { it.trim() }
                .replace(Regex("\n{3,}"), "\n\n")
                .trim()
            return truncateCodePoints(text, MAX_PLAIN_CODE_POINTS)
        }

        internal fun truncateCodePoints(value: String, maxCodePoints: Int): String {
            if (maxCodePoints <= 0 || value.isEmpty()) return ""
            if (value.codePointCount(0, value.length) <= maxCodePoints) return value
            val endIndex = value.offsetByCodePoints(0, maxCodePoints)
            return value.substring(0, endIndex)
        }
    }
}
