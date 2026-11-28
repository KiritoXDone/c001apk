package com.example.c001apk.compose.logic.model

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class FeedAiHistoryResponse(
    val status: Int? = null,
    val error: Int? = null,
    val message: String? = null,
    val messageStatus: String? = null,
    val data: List<FeedAiHistoryItem>? = null,
)

data class FeedAiHistoryItem(
    val entityType: String? = null,
    @SerializedName("entityId")
    val entityId: JsonElement? = null,
    val content: String? = null,
) {
    fun normalizedEntityId(): String? =
        entityId
            ?.takeUnless { it.isJsonNull || !it.isJsonPrimitive }
            ?.asString
            ?.trim()
            ?.takeIf(String::isNotEmpty)
}

enum class FeedAiSummaryMode {
    OfficialConcise,
    Coolapk1s,
}

data class FeedAiSummaryPlan(
    val mode: FeedAiSummaryMode,
    val defaultModelLabel: String?,
)

sealed interface FeedAiSummaryUpdate {
    data class PreparingContext(val modelName: String?) : FeedAiSummaryUpdate

    data class Generating(val modelName: String?) : FeedAiSummaryUpdate

    data class Streaming(val text: String, val modelName: String?) : FeedAiSummaryUpdate

    data class Completed(val text: String, val modelName: String?) : FeedAiSummaryUpdate

    data object Unavailable : FeedAiSummaryUpdate
}

sealed interface FeedAiSummaryState {
    data object Hidden : FeedAiSummaryState

    data class Loading(
        val text: String = "",
        val modelName: String? = null,
        val isPreparingContext: Boolean = false,
    ) : FeedAiSummaryState

    data class Success(
        val text: String,
        val modelName: String? = null,
    ) : FeedAiSummaryState
}
