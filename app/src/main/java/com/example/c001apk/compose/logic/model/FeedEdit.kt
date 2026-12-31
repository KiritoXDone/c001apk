package com.example.c001apk.compose.logic.model

import android.os.Parcelable
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.parcelize.Parcelize

internal const val EDIT_FEED_TYPE = "editFeed"

private val EDITABLE_PLAIN_FEED_TYPES = setOf("", "feed", "picture", "comment", "voteComment", "answer")

internal fun isEditableFeedType(feedType: String?, htmlArticleType: Int?): Boolean {
    val normalized = feedType?.trim().orEmpty()
    return when {
        normalized == "feedArticle" -> true
        normalized == "answer" -> htmlArticleType != 1
        normalized in EDITABLE_PLAIN_FEED_TYPES -> true
        else -> false
    }
}

@Parcelize
data class FeedEditDetail(
    val id: String,
    val feedType: String,
    val isHtmlArticle: Int,
    val title: String,
    val message: String,
    val messageCover: String,
    val publishStatus: Int,
    val pics: List<String>,
    val preservedFields: Map<String, String>,
    val hasUnsupportedArticleBlocks: Boolean = false,
) : Parcelable {
    val isArticle: Boolean
        get() = feedType == "feedArticle" || isHtmlArticle == 1

    val supportsPrivateToggle: Boolean
        get() = feedType in setOf("", "feed", "feedArticle", "picture")

    val supportsImageEditing: Boolean
        get() = !isArticle

    val isEditableType: Boolean
        get() = isEditableFeedType(feedType, isHtmlArticle)
}

internal sealed interface FeedEditSubmission {
    data class Success(val feed: HomeFeedResponse.Data) : FeedEditSubmission
    data class CaptchaRequired(val message: String?) : FeedEditSubmission
    data class Failure(val message: String?) : FeedEditSubmission
}

private val PRESERVED_FIELD_SPECS: List<Triple<String, List<String>, String>> = listOf(
    Triple("status", listOf("status"), "1"),
    Triple("location", listOf("location"), ""),
    Triple("long_location", listOf("long_location"), ""),
    Triple("latitude", listOf("latitude"), "0.0"),
    Triple("longitude", listOf("longitude"), "0.0"),
    Triple("media_url", listOf("media_url"), ""),
    Triple("media_type", listOf("media_type"), "0"),
    Triple("media_pic", listOf("media_pic"), ""),
    Triple("media_info", listOf("media_info"), ""),
    Triple("message_brief", listOf("message_brief"), ""),
    Triple("extra_title", listOf("extra_title"), ""),
    Triple("extra_url", listOf("extra_url"), ""),
    Triple("extra_key", listOf("extra_key"), ""),
    Triple("extra_pic", listOf("extra_pic"), ""),
    Triple("extra_info", listOf("extra_info"), ""),
    Triple("original_type", listOf("original_type"), "0"),
    Triple("is_editInDyh", listOf("is_editInDyh"), "0"),
    Triple("forwardid", listOf("forwardid"), ""),
    Triple("fid", listOf("fid"), "0"),
    Triple("dyhId", listOf("dyhId", "dyh_id"), "0"),
    Triple("targetType", listOf("targetType"), ""),
    Triple("targetId", listOf("targetId"), ""),
    Triple("productId", listOf("productId"), ""),
    Triple("province", listOf("province"), ""),
    Triple("city_code", listOf("city_code"), ""),
    Triple("location_city", listOf("location_city"), ""),
    Triple("location_country", listOf("location_country"), ""),
    Triple("disallow_reply", listOf("disallow_reply"), "0"),
    Triple("vote_score", listOf("vote_score"), "0"),
    Triple("replyWithForward", listOf("replyWithForward"), "0"),
    Triple("insert_product_media", listOf("insert_product_media"), "0"),
    Triple("is_ks_doc", listOf("is_ks_doc"), "0"),
    Triple("goods_list_id", listOf("goods_list_id"), ""),
)

internal fun parseFeedEditDetail(root: JsonObject): FeedEditDetail? {
    val data = root.get("data")?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
    val id = data.scalar("id")?.takeIf(String::isNotBlank) ?: return null
    val feedType = data.scalar("feedType").orEmpty()
    val isHtmlArticle = data.scalar("is_html_article")?.toIntOrNull() ?: if (feedType == "feedArticle") 1 else 0
    val isArticle = feedType == "feedArticle" || isHtmlArticle == 1
    val rawOutput = data.scalar("message_raw_output")
    val hasUnsupportedBlocks = isArticle && hasNonTextArticleBlocks(rawOutput)
    val rawMessage = data.scalar("message").orEmpty()
    val message = if (isArticle && !hasUnsupportedBlocks) {
        when {
            rawMessage.isBlank() -> extractArticlePlainText(rawOutput).orEmpty()
            rawMessage.trimStart().startsWith('[') -> extractArticlePlainText(rawMessage) ?: rawMessage
            else -> rawMessage
        }
    } else {
        rawMessage
    }
    val pics = parseFeedPics(data)
    val preserved = LinkedHashMap<String, String>(PRESERVED_FIELD_SPECS.size)
    for ((formKey, sourceKeys, defaultValue) in PRESERVED_FIELD_SPECS) {
        val value = sourceKeys.firstNotNullOfOrNull { data.scalar(it) }
        preserved[formKey] = value ?: defaultValue
    }
    return FeedEditDetail(
        id = id,
        feedType = feedType,
        isHtmlArticle = isHtmlArticle,
        title = data.scalar("message_title").orEmpty(),
        message = message,
        messageCover = data.scalar("message_cover").orEmpty(),
        publishStatus = data.scalar("publish_status")?.toIntOrNull() ?: 0,
        pics = pics,
        preservedFields = preserved,
        hasUnsupportedArticleBlocks = hasUnsupportedBlocks,
    )
}

internal fun buildChangeFeedForm(
    detail: FeedEditDetail,
    title: String,
    message: String,
    publishStatus: Int,
    picUrls: List<String>,
): HashMap<String, String> {
    val form = HashMap<String, String>(PRESERVED_FIELD_SPECS.size + 8)
    for ((formKey, _, defaultValue) in PRESERVED_FIELD_SPECS) {
        form[formKey] = detail.preservedFields[formKey] ?: defaultValue
    }
    form["id"] = detail.id
    form["status"] = form["status"].orEmpty().ifBlank { "1" }
    form["publish_status"] = publishStatus.toString()
    form["pic"] = picUrls.map(String::trim).filter(String::isNotEmpty).joinToString(",")
    form["message_cover"] = detail.messageCover
    if (detail.isArticle) {
        form["type"] = "feedArticle"
        form["is_html_article"] = "1"
        form["message_title"] = title
        form["message"] = encodeArticleTextBody(message)
    } else {
        form["type"] = detail.feedType.ifBlank { "feed" }
        form["is_html_article"] = detail.isHtmlArticle.toString()
        form["message_title"] = detail.title
        form["message"] = message
    }
    return form
}

internal fun encodeArticleTextBody(message: String): String =
    JsonArray().apply {
        add(
            JsonObject().apply {
                addProperty("type", "text")
                addProperty("message", message)
            },
        )
    }.toString()

internal fun parseChangeFeedResponse(
    root: JsonObject,
    gson: Gson = Gson(),
): FeedEditSubmission {
    val messageStatus = root.scalar("messageStatus")
    val message = root.scalar("message")?.takeIf(String::isNotBlank)
    if (messageStatus == "err_request_captcha") {
        return FeedEditSubmission.CaptchaRequired(message)
    }
    val error = root.scalar("error")?.toIntOrNull()
    val status = root.scalar("status")?.toIntOrNull()
    val dataObj = root.get("data")?.takeIf { it.isJsonObject }?.asJsonObject
    if (dataObj != null && (error == null || error == 0) && (status == null || status in 0..1)) {
        val feed = runCatching { gson.fromJson(dataObj, HomeFeedResponse.Data::class.java) }.getOrNull()
        if (feed != null) return FeedEditSubmission.Success(feed)
    }
    return FeedEditSubmission.Failure(message)
}

internal fun mergeEditedAttachmentUrls(
    orderedSlots: List<String?>,
    uploadedLocalUrls: List<String>,
): List<String> {
    var uploadedIndex = 0
    return buildList(orderedSlots.size) {
        for (remoteUrl in orderedSlots) {
            if (remoteUrl != null) {
                if (remoteUrl.isNotBlank()) add(remoteUrl)
            } else if (uploadedIndex < uploadedLocalUrls.size) {
                val uploaded = uploadedLocalUrls[uploadedIndex++]
                if (uploaded.isNotBlank()) add(uploaded)
            }
        }
    }
}

internal fun HomeFeedResponse.Data.mergeEditedFeed(
    updated: HomeFeedResponse.Data,
): HomeFeedResponse.Data =
    copy(
        title = updated.title ?: title,
        messageTitle = updated.messageTitle,
        message = updated.message ?: message,
        messageRawOutput = updated.messageRawOutput ?: messageRawOutput,
        messageCover = updated.messageCover ?: messageCover,
        pic = updated.pic,
        picArr = updated.picArr,
        publishStatus = updated.publishStatus ?: publishStatus,
        changeCount = updated.changeCount ?: ((changeCount ?: 0) + 1),
        isModified = updated.isModified ?: 1,
        enableModify = updated.enableModify ?: enableModify,
        htmlArticleType = updated.htmlArticleType ?: htmlArticleType,
        tags = updated.tags ?: tags,
        relationRows = updated.relationRows ?: relationRows,
        targetRow = updated.targetRow ?: targetRow,
    )

private fun parseFeedPics(data: JsonObject): List<String> {
    val fromArray = data.get("picArr")
        ?.takeIf { it.isJsonArray }
        ?.asJsonArray
        ?.mapNotNull { it.scalarValue()?.takeIf(String::isNotBlank) }
        .orEmpty()
    if (fromArray.isNotEmpty()) return fromArray
    return data.scalar("pic")
        .orEmpty()
        .split(',')
        .map(String::trim)
        .filter(String::isNotEmpty)
}

private fun hasNonTextArticleBlocks(rawOutput: String?): Boolean {
    val trimmed = rawOutput?.trim().orEmpty()
    if (trimmed.isEmpty() || !trimmed.startsWith('[')) return false
    val array = runCatching { JsonParser.parseString(trimmed) }
        .getOrNull()
        ?.takeIf { it.isJsonArray }
        ?.asJsonArray
        ?: return false
    return array.any { element ->
        element.isJsonObject && element.asJsonObject.scalar("type") != "text"
    }
}

private fun extractArticlePlainText(rawOutput: String?): String? {
    val trimmed = rawOutput?.trim().orEmpty()
    if (trimmed.isEmpty() || !trimmed.startsWith('[')) return null
    val array = runCatching { JsonParser.parseString(trimmed) }
        .getOrNull()
        ?.takeIf { it.isJsonArray }
        ?.asJsonArray
        ?: return null
    val parts = array.mapNotNull { element ->
        element.takeIf { it.isJsonObject }
            ?.asJsonObject
            ?.takeIf { it.scalar("type") == "text" }
            ?.scalar("message")
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString("\n")
}

private fun JsonObject.scalar(key: String): String? = get(key)?.scalarValue()

private fun JsonElement.scalarValue(): String? =
    if (!isJsonNull && isJsonPrimitive) asJsonPrimitive.asString else null
