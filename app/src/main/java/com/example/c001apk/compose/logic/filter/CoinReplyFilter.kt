package com.example.c001apk.compose.logic.filter

import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.util.EmojiUtils

// 识别仅包含酷币类表情（及空白/空 HTML 标签）且无附图的评论。
internal object CoinReplyFilter {
    private val HTML_TAG_REGEX = Regex("<[^>]*>")
    private val NBSP_ENTITY_REGEX = Regex("&(nbsp|#160|#xa0);", RegexOption.IGNORE_CASE)

    // 直接复用表情面板「酷币」分类条目，避免与表情表漂移。
    private val COIN_EMOJI_REGEX: Regex by lazy {
        val pattern = EmojiUtils.coolBList
            .flatten()
            .map { it.first }
            .sortedByDescending(String::length)
            .joinToString("|") { Regex.escape(it) }
        Regex(pattern)
    }

    fun isCoinOnlyText(message: String?): Boolean {
        if (message.isNullOrBlank()) return false
        val stripped = message
            .replace(HTML_TAG_REGEX, "")
            .replace(NBSP_ENTITY_REGEX, " ")
        if (!COIN_EMOJI_REGEX.containsMatchIn(stripped)) return false
        return stripped.replace(COIN_EMOJI_REGEX, "").trim().isEmpty()
    }

    fun isCoinOnlyReply(reply: HomeFeedResponse.Data): Boolean =
        reply.pic.isNullOrBlank() &&
            reply.picArr.orEmpty().all(String::isBlank) &&
            isCoinOnlyText(reply.message)
}
