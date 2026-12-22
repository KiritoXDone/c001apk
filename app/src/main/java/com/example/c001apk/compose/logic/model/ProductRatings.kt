package com.example.c001apk.compose.logic.model

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.annotations.JsonAdapter
import java.lang.reflect.Type

internal data class ProductRatingResponse<T>(val data: T?, val message: String?)

@JsonAdapter(ProductLayoutAdapter::class)
internal data class ProductLayout(
    val product: HomeFeedResponse.Data,
    val ratings: List<ProductRating>,
)

internal enum class RatingAudience { OWNERS, EVERYONE }
internal enum class RatingPeriod(val field: String) { DAY("day"), WEEK("week"), MONTH("month") }
internal typealias RatingTrends = Map<RatingPeriod, List<RatingPoint>>

internal enum class RatingCommentFilter(val value: Int) { ALL(-1), WITH_COMMENT(1), WITHOUT_COMMENT(0) }

// 首次请求省略可选筛选项，取消筛选时则显式告诉服务端恢复全部记录。
internal data class RatingFilter(
    val star: Int? = null,
    val detailedOnly: Boolean? = null,
    val comment: RatingCommentFilter? = null,
)

internal data class ProductRating(
    val audience: RatingAudience,
    val score: Float,
    val count: Int?,
    val stars: List<Int>?,
    val recentScore: Float?,
    val recentCount: Int?,
    val positivePercent: Float?,
    val aspects: List<RatingAspect>,
    val weekly: List<RatingPoint>,
)

internal data class RatingAspect(val name: String, val score: Float)
internal data class RatingPoint(val date: String, val score: Float?, val count: Int?)

internal data class RatingRecord(
    val id: String,
    val stars: Int,
    val isOwner: Boolean,
    val hasDetails: Boolean,
    val feedId: String?,
    val uid: String?,
    val username: String?,
    val avatar: String?,
)

internal class ProductLayoutAdapter : JsonDeserializer<ProductLayout> {
    override fun deserialize(json: JsonElement, type: Type, context: JsonDeserializationContext): ProductLayout {
        // 评分与机型资料在同一层，只在产品详情中解析这些字段。
        val product = context.deserialize<HomeFeedResponse.Data>(json, HomeFeedResponse.Data::class.java)
        val ratings = RatingAudience.entries.mapNotNull { json.asJsonObject.rating(it) }
        return ProductLayout(product, ratings)
    }
}

private fun JsonObject.rating(audience: RatingAudience): ProductRating? {
    val owners = audience == RatingAudience.OWNERS
    val star = if (owners) "owner_star_" else "star_"
    val recent = if (owners) "recent_30_days_owner_" else "recent_30_days_"
    val average = score("${star}average_score") ?: if (owners) null else score("rating_average_score")
    if (average == null) return null
    val counts = (1..5).mapNotNull { count("$star${it}_count") }
    val aspects = objects("rating_item_info").mapNotNull { item ->
        val name = item.text("name") ?: return@mapNotNull null
        val score = item.score(if (owners) "owner_average_score" else "average_score")
            ?: return@mapNotNull null
        RatingAspect(name, score)
    }
    return ProductRating(
        audience = audience,
        score = average,
        count = count("${star}total_count"),
        stars = counts.takeIf { it.size == 5 && it.any { count -> count > 0 } },
        recentScore = score("${recent}star_average_score"),
        recentCount = count("${recent}star_total_count"),
        positivePercent = text("${recent}goods_percent")?.removeSuffix("%")?.toFloatOrNull()
            ?.takeIf { it in 0f..100f },
        aspects = aspects,
        weekly = chart(audience),
    )
}

internal fun JsonObject.ratingTrends(audience: RatingAudience): RatingTrends =
    RatingPeriod.entries.associateWith { period ->
        obj(period.field)?.chart(audience).orEmpty()
    }

private fun JsonObject.chart(audience: RatingAudience): List<RatingPoint> {
    val chart = obj(if (audience == RatingAudience.OWNERS) "ownerRatingChart" else "ratingChart")
    return chart?.objects("x").orEmpty().mapNotNull { point ->
        val date = point.text("datelineStr") ?: return@mapNotNull null
        val score = point.score("score")
        val count = point.count("count")
        if (score == null && count == null) return@mapNotNull null
        RatingPoint(date, score, count)
    }
}

internal fun JsonObject.ratingRecord(): RatingRecord? {
    if (text("entityType") != "nodeRating") return null
    val user = obj("userInfo") ?: this
    return RatingRecord(
        id = text("entityId") ?: return null,
        stars = count("star")?.takeIf { it in 1..5 } ?: return null,
        isOwner = text("is_owner") == "1",
        hasDetails = text("v4_has_rating_score") == "1",
        feedId = positiveId("feed_id"),
        uid = user.positiveId("uid") ?: user.positiveId("entityId"),
        username = user.text("displayUsername") ?: user.text("username"),
        avatar = user.text("userAvatar") ?: user.text("userSmallAvatar"),
    )
}

private fun JsonObject.text(key: String) =
    get(key)?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.takeIf(String::isNotEmpty)

private fun JsonObject.positiveId(key: String) = text(key)?.takeIf { (it.toLongOrNull() ?: 0) > 0 }
private fun JsonObject.count(key: String) = text(key)?.toIntOrNull()?.takeIf { it >= 0 }
private fun JsonObject.score(key: String) = text(key)?.toFloatOrNull()?.takeIf { it > 0f && it <= 10f }
private fun JsonObject.obj(key: String) = get(key)?.takeIf { it.isJsonObject }?.asJsonObject
private fun JsonObject.objects(key: String): List<JsonObject> =
    get(key)?.takeIf { it.isJsonArray }?.asJsonArray?.mapNotNull {
        it.takeIf { value -> value.isJsonObject }?.asJsonObject
    }.orEmpty()
