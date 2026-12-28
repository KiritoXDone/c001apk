package com.example.c001apk.compose.logic.follow

import com.example.c001apk.compose.logic.filter.FilterInput
import com.example.c001apk.compose.logic.filter.FilterScope
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.state.LoadingState
import kotlinx.serialization.Serializable

@Serializable
enum class RelationshipList(val path: String?) {
    FOLLOWING("/v6/user/followList"),
    FOLLOWERS("/v6/user/fansList"),
    LOCAL(null);

    fun canEditRemarks(ownerUid: String?, signedInUid: String?): Boolean =
        this == FOLLOWING && !signedInUid.isNullOrBlank() && ownerUid == signedInUid
}

internal fun String.relationshipQuery() = trim().removePrefix("@").trimStart()

internal data class RelationshipUser(
    val uid: String,
    val name: String,
    val avatar: String = "",
    val displayName: String = "",
    val bio: String = "",
) {
    fun matches(query: String, remarks: Map<String, String>): Boolean =
        name.contains(query, ignoreCase = true) ||
            displayName.contains(query, ignoreCase = true) ||
            uid.contains(query) ||
            remarks[uid]?.contains(query, ignoreCase = true) == true

    fun filterInput() = FilterInput(FilterScope.USER, "USER:$uid", uid, "$name\n$bio")
}

// 一条关注关系可同时包含双方资料。名单、搜索和提及必须指向同一位用户。
private fun HomeFeedResponse.Data.relationshipContact(
    list: RelationshipList,
    ownerUid: String?,
): HomeFeedResponse.UserInfo? {
    val following = list == RelationshipList.FOLLOWING
    val primary = if (following) fUserInfo else userInfo
    val fallback = if (following) userInfo else fUserInfo
    val target = (if (following) fuid else uid)?.takeUnless { it.isBlank() || it == ownerUid }
    return listOfNotNull(primary, fallback).firstOrNull {
        !it.uid.isNullOrBlank() && it.uid != ownerUid && (target == null || it.uid == target)
    } ?: primary?.takeIf { it.uid.isNullOrBlank() && target != null }?.copy(uid = target)
}

internal fun HomeFeedResponse.Data.forRelationshipList(
    list: RelationshipList,
    ownerUid: String?,
): HomeFeedResponse.Data {
    if (entityType != "contacts") return this
    val contact = relationshipContact(list, ownerUid) ?: return this
    return copy(uid = contact.uid, userInfo = contact, fUserInfo = null)
}

internal fun HomeFeedResponse.Data.relationshipUser(
    list: RelationshipList,
    ownerUid: String?,
): RelationshipUser? {
    if (entityType == "user") {
        val target = uid?.takeIf(String::isNotBlank) ?: userInfo?.uid?.takeIf(String::isNotBlank)
            ?: id?.takeIf(String::isNotBlank) ?: return null
        if (target == ownerUid) return null
        return RelationshipUser(
            uid = target,
            name = username ?: userInfo?.username.orEmpty(),
            avatar = userAvatar ?: userInfo?.userAvatar.orEmpty(),
            displayName = displayUsername ?: userInfo?.displayUsername.orEmpty(),
            bio = bio ?: userInfo?.bio.orEmpty(),
        )
    }
    if (entityType != "contacts") return null
    val user = relationshipContact(list, ownerUid) ?: return null
    return RelationshipUser(
        user.uid ?: return null, user.username.orEmpty(), user.userAvatar.orEmpty(),
        user.displayUsername.orEmpty(), user.bio.orEmpty(),
    )
}

internal data class RelationshipResults(
    val users: List<RelationshipUser> = emptyList(),
    val complete: Boolean = false,
    val error: String? = null,
)

internal class RelationshipPager(
    private val list: RelationshipList,
    private val ownerUid: String?,
    private val fetch: suspend (page: Int, lastId: String?) -> LoadingState<List<HomeFeedResponse.Data>>,
) {
    private val users = linkedMapOf<String, RelationshipUser>()
    private var page = 1
    private var lastId: String? = null
    private var complete = false

    suspend fun next(): RelationshipResults {
        if (complete) return RelationshipResults(users.values.toList(), complete = true)
        when (val result = fetch(page, lastId)) {
            is LoadingState.Error -> return RelationshipResults(users.values.toList(), error = result.errMsg)
            LoadingState.Empty -> complete = true
            LoadingState.Loading -> error("Expected a completed page")
            is LoadingState.Success -> {
                val rows = result.response
                val count = users.size
                for (row in rows) {
                    val user = row.relationshipUser(list, ownerUid) ?: continue
                    users.putIfAbsent(user.uid, user)
                }
                // 游标取自原始关系记录。重复的尾页不能让搜索陷入循环。
                val cursor = rows.lastOrNull { !it.id.isNullOrBlank() }?.id
                complete = rows.isEmpty() || rows.any { it.entityTemplate == "noMoreDataCard" } ||
                    (page > 1 && cursor == lastId && count == users.size)
                lastId = cursor ?: lastId
                page++
            }
        }
        return RelationshipResults(users.values.toList(), complete)
    }
}
