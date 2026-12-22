package com.example.c001apk.compose.logic.repository

import com.example.c001apk.compose.R
import com.example.c001apk.compose.di.Api1Service
import com.example.c001apk.compose.logic.model.FeedRevision
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.network.ApiFailure
import com.example.c001apk.compose.logic.network.ApiFailureKind
import com.example.c001apk.compose.logic.network.ApiService
import javax.inject.Inject

class FeedEditHistoryRepository @Inject constructor(@Api1Service private val api: ApiService) {
    suspend fun revisions(feedId: String, page: Int): List<FeedRevision> {
        val response = api.getFeedEditHistory(feedId, page)
        return response.data?.filter { !it.id.isNullOrBlank() } ?: missingData(response.message)
    }

    suspend fun version(revisionId: String): HomeFeedResponse.Data {
        // 版本详情用历史记录自身的 id，请求原帖 id 会得到不同的内容。
        val response = api.getFeedRevision(revisionId)
        return response.data ?: missingData(response.message)
    }

    private fun missingData(message: String?): Nothing {
        if (!message.isNullOrBlank()) throw ApiFailure(ApiFailureKind.BUSINESS, message)
        throw ApiFailure(
            ApiFailureKind.INVALID_RESPONSE,
            "Missing edit history data",
            userMessageRes = R.string.api_invalid_response,
        )
    }
}
