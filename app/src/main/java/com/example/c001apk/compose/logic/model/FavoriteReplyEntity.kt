package com.example.c001apk.compose.logic.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.jsoup.Jsoup

private val INLINE_REPLY_PIC_ANCHOR_REGEX =
    Regex("""\s*<a class="feed-forward-pic"[^>]*>.*?</a>""")

@Entity
data class FavoriteReplyEntity(
    @PrimaryKey(autoGenerate = false)
    val id: String,
    val feedId: String,
    val parentReplyId: String = "",
    val uid: String = "",
    val username: String = "",
    val userAvatar: String = "",
    val message: String = "",
    val pic: String = "",
    val replyToUid: String = "",
    val replyToUsername: String = "",
    val feedAuthor: String = "",
    val feedPreview: String = "",
    val dateline: Long = 0L,
    val savedTime: Long = System.currentTimeMillis(),
) {
    val pictures: List<String>
        get() = pic.split('\n').map(String::trim).filter(String::isNotEmpty)
}

internal fun sanitizeSavedReplyUsername(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    val withoutHtml = if (raw.startsWith("<a ", ignoreCase = true)) {
        val firstAnchorEnd = raw.indexOf("</a>", ignoreCase = true)
        val firstAnchor = if (firstAnchorEnd > 0) raw.substring(0, firstAnchorEnd + 4) else raw
        Jsoup.parseBodyFragment(firstAnchor).text()
    } else {
        raw
    }
    return withoutHtml
        .trim()
        .removeSuffix("[置顶]")
        .trim()
        .removeSuffix("[楼主]")
        .trim()
        .removeSuffix("[层主]")
        .trim()
}

internal fun sanitizeSavedReplyMessage(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    var cleaned = raw
    if (cleaned.startsWith("<a class=\"feed-link-uname\"")) {
        val colonIndex = cleaned.indexOf("</a>:")
        if (colonIndex >= 0) {
            cleaned = cleaned.substring(colonIndex + 5).trimStart()
        }
    }
    // 移除内联子回复拼接的查看图片占位链接，收藏卡片改由缩略图展示。
    return INLINE_REPLY_PIC_ANCHOR_REGEX.replace(cleaned, "").trim()
}

internal fun HomeFeedResponse.Data.toFavoriteReplyEntity(
    fallbackFeedId: String,
    feed: HomeFeedResponse.Data?,
    savedTime: Long = System.currentTimeMillis(),
): FavoriteReplyEntity? {
    val replyId = id?.takeIf { it.isNotBlank() && it != "0" } ?: return null
    val resolvedFeedId = fid?.takeIf { it.isNotBlank() && it != "0" }
        ?: feed?.id?.takeIf { it.isNotBlank() && it != "0" }
        ?: fallbackFeedId.takeIf { it.isNotBlank() && it != "0" }
        ?: return null
    val resolvedAuthor = userInfo?.username?.takeIf(String::isNotBlank)
        ?: sanitizeSavedReplyUsername(username)
    val resolvedAvatar = userInfo?.userAvatar?.takeIf(String::isNotBlank)
        ?: userAvatar.orEmpty()
    val resolvedPictures = picArr.orEmpty()
        .filter(String::isNotBlank)
        .ifEmpty { listOfNotNull(pic?.takeIf(String::isNotBlank)) }
    val previewSource = feed?.messageTitle?.takeIf(String::isNotBlank)
        ?: feed?.title?.takeIf(String::isNotBlank)
        ?: feed?.message
    val previewText = Jsoup.parseBodyFragment(previewSource.orEmpty()).text().trim().take(200)
    val resolvedFeedAuthor = feed?.userInfo?.username?.takeIf(String::isNotBlank)
        ?: feed?.username?.takeIf(String::isNotBlank)
        ?: ""
    return FavoriteReplyEntity(
        id = replyId,
        feedId = resolvedFeedId,
        parentReplyId = rid?.takeIf { it > 0L && it.toString() != replyId }?.toString().orEmpty(),
        uid = uid?.takeIf { it.isNotBlank() && it != "0" }
            ?: userInfo?.uid?.takeIf { it.isNotBlank() && it != "0" }
            ?: "",
        username = resolvedAuthor,
        userAvatar = resolvedAvatar,
        message = sanitizeSavedReplyMessage(message),
        pic = resolvedPictures.joinToString("\n"),
        replyToUid = ruid?.takeIf { it.isNotBlank() && it != "0" }.orEmpty(),
        replyToUsername = rusername?.takeIf(String::isNotBlank).orEmpty(),
        feedAuthor = resolvedFeedAuthor,
        feedPreview = previewText,
        dateline = dateline ?: 0L,
        savedTime = savedTime,
    )
}
