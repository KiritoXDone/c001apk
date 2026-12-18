package com.example.c001apk.compose.ui.feed

import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.util.CoolapkLink

internal data class ReplyScrollAnchor(
    val listIndex: Int,
    val threadToExpand: HomeFeedResponse.Data? = null,
)

internal fun feedDetailUrl(feedId: String, targetReplyId: String?): String = buildString {
    append("/v6/feed/detail?id=")
    append(feedId)
    targetReplyId?.trim()?.takeIf { it.matches(Regex("[0-9]+")) && it != "0" }?.let {
        append("&rid=")
        append(it)
    }
}

internal fun resolveNotificationFeedLink(
    noteLinks: List<String>,
    fallbackUrl: String?,
    rid: Long?,
): String {
    val parsedNoteFeed = noteLinks.firstOrNull { isFeedUrl(it) }
    val parsedFallbackFeed = fallbackUrl?.takeIf(::isFeedUrl)
    val chosen = when {
        parsedNoteFeed != null && hasReplyId(parsedNoteFeed) -> parsedNoteFeed
        parsedFallbackFeed != null && hasReplyId(parsedFallbackFeed) -> parsedFallbackFeed
        parsedNoteFeed != null -> parsedNoteFeed
        parsedFallbackFeed != null -> parsedFallbackFeed
        else -> noteLinks.firstOrNull() ?: fallbackUrl.orEmpty()
    }
    return attachReplyIdIfMissing(chosen, rid?.takeIf { it > 0L }?.toString())
}

internal fun resolveReplyCardLink(
    url: String?,
    feedId: String?,
    replyId: String?,
    parentReplyId: Long?,
): String {
    val base = url?.takeIf(String::isNotBlank)
        ?: feedId?.takeIf { it.matches(Regex("[0-9]+")) }?.let { "/feed/$it" }
        ?: return ""
    val targetRid = replyId?.trim()?.takeIf { it.matches(Regex("[0-9]+")) && it != "0" }
        ?: parentReplyId?.takeIf { it > 0L }?.toString()
    return attachReplyIdIfMissing(base, targetRid)
}

internal fun resolveReplyScrollAnchor(
    itemSize: Int,
    isViewReply: Boolean,
    targetReplyId: String?,
    listType: String,
    topReply: HomeFeedResponse.Data?,
    replyMe: HomeFeedResponse.Data?,
    replies: List<HomeFeedResponse.Data>,
    leadingHeaderCount: Int = 0,
    replyMeMatchesTop: Boolean = false,
): ReplyScrollAnchor? {
    val normalizedTarget = targetReplyId?.trim()?.takeIf { it.isNotEmpty() && it != "0" }
    val showPinnedRows = listType == "lastupdate_desc"
    val hasTopReply = showPinnedRows && topReply != null
    val hasReplyMe = showPinnedRows && replyMe != null
    val topReplyIndex = if (hasTopReply) itemSize + 1 else null
    val replyMeIndex = if (hasReplyMe) itemSize + 1 + if (hasTopReply) 1 else 0 else null
    val commentsStartIndex =
        itemSize + 1 + (if (hasTopReply) 1 else 0) + (if (hasReplyMe) 1 else 0) + leadingHeaderCount

    if (normalizedTarget == null) {
        return if (isViewReply) ReplyScrollAnchor(itemSize) else null
    }

    if (hasReplyMe) {
        return ReplyScrollAnchor(
            listIndex = replyMeIndex!!,
            threadToExpand = threadToExpandFor(replyMe, normalizedTarget),
        )
    }

    if (hasTopReply && (replyMeMatchesTop || replyContainsTarget(topReply, normalizedTarget))) {
        return ReplyScrollAnchor(
            listIndex = topReplyIndex!!,
            threadToExpand = threadToExpandFor(
                rootReply = topReply,
                targetReplyId = normalizedTarget,
                forceExpandWhenMissing = replyMeMatchesTop,
            ),
        )
    }

    val matchedIndex = replies.indexOfFirst { replyContainsTarget(it, normalizedTarget) }
    if (matchedIndex >= 0) {
        val matched = replies[matchedIndex]
        return ReplyScrollAnchor(
            listIndex = commentsStartIndex + matchedIndex,
            threadToExpand = threadToExpandFor(matched, normalizedTarget),
        )
    }

    return null
}

internal fun replyContainsTarget(reply: HomeFeedResponse.Data, targetReplyId: String): Boolean =
    reply.id == targetReplyId || reply.replyRows.orEmpty().any { it.id == targetReplyId }

internal fun HomeFeedResponse.Data.isTopLevelReply(): Boolean =
    rid == null || rid <= 0L || rid.toString() == id

private fun threadToExpandFor(
    rootReply: HomeFeedResponse.Data,
    targetReplyId: String,
    forceExpandWhenMissing: Boolean = false,
): HomeFeedResponse.Data? {
    if (rootReply.id.isNullOrBlank() || rootReply.id == targetReplyId) return null
    val visibleInPreview = rootReply.replyRows.orEmpty().any { it.id == targetReplyId }
    if (visibleInPreview) return null
    val hasRepliesToLoad = forceExpandWhenMissing ||
        (rootReply.replyRowsMore ?: 0) > 0 ||
        (rootReply.replynum?.toIntOrNull() ?: 0) > rootReply.replyRows.orEmpty().size
    return if (hasRepliesToLoad) rootReply else null
}

private fun isFeedUrl(url: String): Boolean {
    val segments = CoolapkLink.parse(url)?.segments.orEmpty()
    return segments.size == 2 &&
        segments[0] in setOf("feed", "picture", "question", "answer") &&
        segments[1].matches(Regex("[0-9]+"))
}

private fun hasReplyId(url: String): Boolean {
    val query = CoolapkLink.parse(url)?.query.orEmpty()
    val rid = query["rid"] ?: query["rrid"]
    return !rid.isNullOrBlank() && rid != "0"
}

private fun attachReplyIdIfMissing(url: String, rid: String?): String {
    if (rid.isNullOrBlank() || rid == "0" || !isFeedUrl(url) || hasReplyId(url)) return url
    val separator = if ('?' in url) '&' else '?'
    return "$url${separator}rid=$rid"
}
