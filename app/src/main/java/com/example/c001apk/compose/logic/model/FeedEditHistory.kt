package com.example.c001apk.compose.logic.model

import com.google.gson.annotations.SerializedName

data class FeedEditHistory(
    val data: List<FeedRevision>?,
    val message: String?,
)

data class FeedRevision(
    val id: String?,
    val title: String?,
    @SerializedName("message_title") val messageTitle: String?,
    val message: String?,
    val dateline: Long?,
    @SerializedName("publish_status") val publishStatus: Int?,
    @SerializedName("isHistory") val history: Int?,
) {
    val isCurrent: Boolean get() = history != 1
}
