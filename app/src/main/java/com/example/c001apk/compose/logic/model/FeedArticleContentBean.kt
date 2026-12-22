package com.example.c001apk.compose.logic.model

import com.google.gson.Gson
import com.google.gson.JsonParseException
import java.util.UUID

data class FeedArticleContentBean(
    @Transient val key: String = UUID.randomUUID().toString(),
    val type: String? = null,
    val message: String? = null,
    val url: String? = null,
    val description: String? = null,
    val title: String? = null,
    val subTitle: String? = null,
    val logo: String? = null,
)

private val articleGson = Gson()
private val articleBlockTypes = setOf("text", "image", "shareUrl")

internal fun parseArticleList(raw: String?): List<FeedArticleContentBean>? {
    if (raw.isNullOrBlank() || !raw.trimStart().startsWith('[')) return null
    return try {
        articleGson.fromJson(raw, Array<FeedArticleContentBean?>::class.java)
            ?.filterNotNull()?.filter { it.type in articleBlockTypes }
    } catch (_: JsonParseException) {
        // 非结构化的旧图文仍可显示 message 中的正文。
        null
    }
}
