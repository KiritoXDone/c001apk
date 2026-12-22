package com.example.c001apk.compose.logic.network

import com.example.c001apk.compose.logic.model.ProductLayout
import com.example.c001apk.compose.logic.model.ProductRatingResponse
import com.google.gson.JsonObject
import retrofit2.http.GET
import retrofit2.http.Query

internal interface ProductRatingService {
    @GET("/v6/product/detail")
    suspend fun product(@Query("id") id: String): ProductRatingResponse<ProductLayout>

    @GET("/v6/product/ratingChart")
    suspend fun trends(@Query("id") id: String): ProductRatingResponse<JsonObject>

    @GET("/v6/page/dataList?url=%2Ffeed%2FnodeRatingList&targetType=7")
    suspend fun records(
        @Query("targetId") id: String,
        @Query("isOwner") owner: Int?,
        @Query("star") star: Int?,
        @Query("v4RatingItem") detailed: Int?,
        @Query("ratingType") comment: Int?,
        @Query("page") page: Int,
        @Query("firstItem") firstItem: String?,
        @Query("lastItem") lastItem: String?,
    ): ProductRatingResponse<List<JsonObject>>
}
