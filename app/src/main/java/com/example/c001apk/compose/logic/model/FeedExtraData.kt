package com.example.c001apk.compose.logic.model

import android.os.Parcelable
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonSerializationContext
import com.google.gson.JsonSerializer
import com.google.gson.annotations.JsonAdapter
import java.lang.reflect.Type
import kotlinx.parcelize.Parcelize

// extraData 同时承载数码购买价和回答关联的问题，两者按各自字段解析。
@JsonAdapter(FeedExtraData.Adapter::class)
sealed interface FeedExtraData : Parcelable {
    class Adapter : JsonDeserializer<FeedExtraData>, JsonSerializer<FeedExtraData> {
        override fun serialize(
            value: FeedExtraData,
            type: Type,
            context: JsonSerializationContext,
        ): JsonElement = context.serialize(value, value.javaClass)

        override fun deserialize(
            json: JsonElement,
            type: Type,
            context: JsonDeserializationContext,
        ): FeedExtraData? {
            val fields = json.asJsonObject
            return when {
                fields.has("final_price") -> context.deserialize<PurchasePriceInfo>(json, PurchasePriceInfo::class.java)
                fields.has("questionUrl") || fields.has("questionTitle") || fields.has("questionAnswerNum") ->
                    context.deserialize<QuestionReference>(json, QuestionReference::class.java)
                else -> null
            }
        }
    }
}

@Parcelize
data class QuestionReference(
    val questionUrl: String?,
    val questionTitle: String?,
    val questionAnswerNum: Int?,
) : FeedExtraData

internal const val ANSWER_TYPE = "answer"

internal enum class AnswerSort(val wireValue: String) {
    HOT("reply"),
    LIKES("like"),
    LATEST("dateline"),
}
