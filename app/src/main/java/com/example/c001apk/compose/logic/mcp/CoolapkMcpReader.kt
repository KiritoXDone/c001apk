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
            val primaryState = fetchPrimary(name, args, page)
            if (CookieUtil.accountSession.revision != initialRevision) {
                return McpToolResult(ACCOUNT_SWITCHED_MESSAGE, isError = true)
            }

            when (primaryState) {
                is LoadingState.Error -> McpToolResult(primaryState.errMsg, isError = true)
                is LoadingState.Empty -> McpToolResult(EMPTY_CONTENT_MESSAGE, isError = false)
                is LoadingState.Loading -> McpToolResult(EMPTY_CONTENT_MESSAGE, isError = false)
                is LoadingState.Success -> {
                    val items = mutableListOf<HomeFeedResponse.Data>()
                    when (val response = primaryState.response) {
                        is List<*> -> response.filterIsInstanceTo(items)
                        is HomeFeedResponse.Data -> items.add(response)
                    }

                    if (name == "get_topic") {
                        val topic = items.firstOrNull()
                            ?: return McpToolResult(EMPTY_CONTENT_MESSAGE, isError = false)
                        val normalizedTopic = topic.copy(entityType = "topic")
                        if (!isTopicVisible(normalizedTopic, queryTag, filterEngine)) {
                            return McpToolResult(EMPTY_CONTENT_MESSAGE, isError = false)
                        }
                        items[0] = normalizedTopic

                        val discussionError = appendTopicDiscussion(
                            topic = normalizedTopic,
                            fallbackTag = queryTag.orEmpty(),
                            page = page,
                            initialRevision = initialRevision,
                            target = items,
                        )
                        if (discussionError != null) return discussionError
                    }

                    formatItems(name, items, queryTag, filterEngine)
                }
            }
        } catch (e: CancellationException) {
            if (currentCoroutineContext().isActive && CookieUtil.accountSession.revision != initialRevision) {
                McpToolResult(ACCOUNT_SWITCHED_MESSAGE, isError = true)
            } else {
                throw e
            }
        }
    }

    private suspend fun fetchPrimary(
        name: String,
        args: JsonObject,
        page: Int,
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
            ).first()
        }

        "get_feed" -> {
            val id = args["id"]?.jsonPrimitive?.content.orEmpty()
            networkRepo.getFeedContent(
                url = "/v6/feed/detail?id=$id",
                verifyCaptcha = false,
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
            ).first()
        }

        "get_user" -> {
            val uid = args["uid"]?.jsonPrimitive?.content.orEmpty()
            networkRepo.getUserSpace(uid = uid, verifyCaptcha = false).first()
        }

        "get_topic" -> {
            val tag = args["tag"]?.jsonPrimitive?.content?.trim().orEmpty()
            networkRepo.getTopicLayout(
                url = "/v6/topic/newTagDetail",
                tag = tag,
                id = null,
                verifyCaptcha = false,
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
        // 仅允许已知的相对话题讨论端点，拒绝非预期主机或协议路径。
        val discussionTab = tabs.firstOrNull { tab ->
            val url = tab.url.orEmpty()
            TOPIC_FEED_TAB_REGEX.containsMatchIn(url) && !CONTROL_OR_SPACE_REGEX.containsMatchIn(url)
        }
        if (discussionTab == null && tabs.isEmpty()) return null

        val discussionState = if (discussionTab != null) {
            networkRepo.getDataList(
                url = discussionTab.url.orEmpty(),
                title = discussionTab.title?.takeIf(String::isNotBlank) ?: "讨论",
                subTitle = "",
                lastItem = null,
                page = page,
                verifyCaptcha = false,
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
            ).first()
        }

        if (CookieUtil.accountSession.revision != initialRevision) {
            return McpToolResult(ACCOUNT_SWITCHED_MESSAGE, isError = true)
        }

        return when (discussionState) {
            is LoadingState.Error -> McpToolResult(discussionState.errMsg, isError = true)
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
        filterEngine: ContentFilterEngine,
    ): McpToolResult {
        val rows = mutableListOf<String>()
        for (raw in items) {
            val resolvedType = when (toolName) {
                "get_feed" -> "feed"
                "get_user" -> "user"
                else -> raw.entityType
            }
            if (resolvedType !in ALLOWED_ENTITY_TYPES) continue

            val sanitized = sanitizeIfVisible(
                item = raw.copy(entityType = resolvedType),
                queryTag = if (resolvedType == "topic") queryTag else null,
                filterEngine = filterEngine,
            ) ?: continue

            val uid = sanitized.uid?.takeIf(String::isNotBlank)
                ?: sanitized.userInfo?.uid?.takeIf(String::isNotBlank)
                ?: if (resolvedType == "user") sanitized.id?.takeIf(String::isNotBlank) else null
            val username = sanitized.username?.takeIf(String::isNotBlank)
                ?: sanitized.userInfo?.username?.takeIf(String::isNotBlank)
                ?: "匿名用户"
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

        val output = rows.joinToString("\n\n")
        if (output.isEmpty()) {
            return McpToolResult(EMPTY_CONTENT_MESSAGE, isError = false)
        }
        val finalText = if (output.codePointCount(0, output.length) > MAX_OUTPUT_CODE_POINTS) {
            "${truncateCodePoints(output, MAX_OUTPUT_CODE_POINTS)}\n（内容已截断）"
        } else {
            output
        }
        return McpToolResult(finalText, isError = false)
    }

    private suspend fun isTopicVisible(
        topic: HomeFeedResponse.Data,
        queryTag: String?,
        filterEngine: ContentFilterEngine,
    ): Boolean {
        val title = topic.title.orEmpty()
        if (title.isNotBlank() && blackListRepo.checkTopic(title)) return false
        if (!queryTag.isNullOrBlank() && blackListRepo.checkTopic(queryTag)) return false
        if (filterEngine.isEnabled) {
            val input = FilterInput(
                scope = FilterScope.FEED,
                key = topic.id?.takeIf(String::isNotBlank)?.let { "TOPIC:$it" },
                author = null,
                text = listOfNotNull(topic.title, topic.description, topic.intro, topic.message).joinToString("\n"),
                topics = listOfNotNull(
                    topic.title?.takeIf(String::isNotBlank),
                    queryTag?.takeIf(String::isNotBlank),
                ).distinct(),
                topicIds = listOfNotNull(topic.id?.takeIf(String::isNotBlank)),
            )
            if (filterEngine.match(input) != null) return false
        }
        return true
    }

    private suspend fun sanitizeIfVisible(
        item: HomeFeedResponse.Data,
        queryTag: String?,
        filterEngine: ContentFilterEngine,
    ): HomeFeedResponse.Data? {
        if (item.entityType == "topic") {
            return if (isTopicVisible(item, queryTag, filterEngine)) item else null
        }

        if (filterEngine.match(item) != null) return null

        val authorUids = buildList {
            item.uid?.takeIf(String::isNotBlank)?.let(::add)
            item.userInfo?.uid?.takeIf(String::isNotBlank)?.let(::add)
            if (item.entityType == "user") {
                item.id?.takeIf(String::isNotBlank)?.let(::add)
            }
        }.distinct()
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

        private val ALLOWED_ENTITY_TYPES = setOf("user", "feed", "topic", "feed_reply")
        private val ARTICLE_BLOCK_TYPES = setOf("text", "image", "shareUrl")
        private val TOPIC_FEED_TAB_REGEX = Regex("^/(?:page\\?url=/)?(?:v6/)?topic/tagFeedList\\?")
        private val CONTROL_OR_SPACE_REGEX = Regex("[\\u0000-\\u0020\\u007F]")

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
