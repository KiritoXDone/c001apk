package com.example.c001apk.compose.logic.filter

import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.util.EmojiUtils

// 识别仅包含酷币类表情（及空白/空 HTML 标签）且无附图的评论。
internal object CoinReplyFilter {
    private val IMG_TAG_REGEX = Regex("<img\\b", RegexOption.IGNORE_CASE)
    private val HTML_TAG_REGEX = Regex("<[^>]*>")
    private val HTML_ENTITY_REGEX = Regex("&(#[xX][0-9a-fA-F]+|#[0-9]+|[a-zA-Z]+);")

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
        if (IMG_TAG_REGEX.containsMatchIn(message)) return false
        val stripped = decodeHtmlEntities(message.replace(HTML_TAG_REGEX, ""))
        if (!COIN_EMOJI_REGEX.containsMatchIn(stripped)) return false
        val remainder = stripped.replace(COIN_EMOJI_REGEX, "")
        return remainder.all(::isIgnorableSpace)
    }

    fun isCoinOnlyReply(reply: HomeFeedResponse.Data): Boolean =
        reply.pic.isNullOrBlank() &&
            reply.picArr.orEmpty().all(String::isBlank) &&
            isCoinOnlyText(reply.message)

    private fun decodeHtmlEntities(text: String): String =
        HTML_ENTITY_REGEX.replace(text) { match ->
            val token = match.groupValues[1]
            when {
                token.startsWith("#x", ignoreCase = true) ->
                    decodeCodePoint(token.substring(2).toIntOrNull(16)) ?: match.value
                token.startsWith("#") ->
                    decodeCodePoint(token.substring(1).toIntOrNull(10)) ?: match.value
                token.equals("nbsp", ignoreCase = true) -> " "
                token.equals("amp", ignoreCase = true) -> "&"
                token.equals("lt", ignoreCase = true) -> "<"
                token.equals("gt", ignoreCase = true) -> ">"
                token.equals("quot", ignoreCase = true) -> "\""
                token.equals("apos", ignoreCase = true) -> "'"
                else -> match.value
            }
        }

    private fun decodeCodePoint(codePoint: Int?): String? {
        if (codePoint == null || !Character.isValidCodePoint(codePoint)) return null
        if (codePoint in 0xD800..0xDFFF) return null
        return String(Character.toChars(codePoint))
    }

    private fun isIgnorableSpace(ch: Char): Boolean =
        ch.isWhitespace() ||
            ch == '\u00A0' ||
            ch in '\u200B'..'\u200D' ||
            ch == '\u2060' ||
            ch == '\uFEFF'
}
