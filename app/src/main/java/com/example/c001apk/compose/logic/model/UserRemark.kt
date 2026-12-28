package com.example.c001apk.compose.logic.model

import com.google.gson.annotations.SerializedName

data class UserRemark(
    val uid: String?,
    @SerializedName(value = "remark_uid", alternate = ["remarkUid"]) val targetUid: String?,
    @SerializedName(value = "remark_name", alternate = ["remarkName"]) val name: String?,
)

data class UserRemarkResponse(
    val data: List<UserRemark>?,
    val message: String?,
    val status: Int?,
    val error: Int?,
)
