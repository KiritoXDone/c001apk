package com.example.c001apk.compose.logic.repository

import com.example.c001apk.compose.R
import com.example.c001apk.compose.di.Api2Service
import com.example.c001apk.compose.logic.model.ProductRatingResponse
import com.example.c001apk.compose.logic.model.RatingAudience
import com.example.c001apk.compose.logic.model.RatingFilter
import com.example.c001apk.compose.logic.model.RatingRecord
import com.example.c001apk.compose.logic.model.ratingRecord
import com.example.c001apk.compose.logic.model.ratingTrends
import com.example.c001apk.compose.logic.network.ApiFailure
import com.example.c001apk.compose.logic.network.ApiFailureKind
import com.example.c001apk.compose.logic.network.ProductRatingService
import javax.inject.Inject
import javax.inject.Singleton
import retrofit2.Retrofit

@Singleton
class ProductRatingRepository @Inject constructor(@Api2Service retrofit: Retrofit) {
    private val service = retrofit.create(ProductRatingService::class.java)

    internal suspend fun product(id: String) = service.product(id).requireData()

    internal suspend fun trends(id: String) = service.trends(id).requireData().let { data ->
        RatingAudience.entries.associateWith { data.ratingTrends(it) }
    }

    internal suspend fun records(
        productId: String,
        audience: RatingAudience,
        filter: RatingFilter,
        page: Int,
        firstItem: String?,
        lastItem: String?,
    ): List<RatingRecord> =
        service.records(
            id = productId,
            owner = if (audience == RatingAudience.OWNERS) 1 else null,
            star = filter.star,
            detailed = filter.detailedOnly?.let { if (it) 1 else 0 },
            comment = filter.comment?.value,
            page = page,
            firstItem = firstItem,
            lastItem = lastItem,
        ).requireData().mapNotNull { it.ratingRecord() }

    private fun <T> ProductRatingResponse<T>.requireData(): T {
        if (!message.isNullOrBlank()) throw ApiFailure(ApiFailureKind.BUSINESS, message)
        return data ?: throw ApiFailure(
            ApiFailureKind.INVALID_RESPONSE,
            "Missing product data",
            userMessageRes = R.string.api_invalid_response,
        )
    }
}
