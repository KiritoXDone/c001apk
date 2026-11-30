package com.example.c001apk.compose.logic.repository

import com.example.c001apk.compose.logic.follow.LocalFollowTarget
import com.example.c001apk.compose.logic.follow.LocalFollowTargetType
import java.net.URLEncoder

internal suspend fun NetworkRepo.getLocalFollowTargetFeed(
    target: LocalFollowTarget,
    page: Int,
    lastItem: String?,
) = getDataList(
    url = "/page?url=" + encodeParameter(
        when (target.type) {
            LocalFollowTargetType.TOPIC ->
                "/topic/tagFeedList?type=feed&id=${encodeParameter(target.id)}" +
                    "&title=${encodeParameter(target.title)}&sortField=dateline_desc"
            LocalFollowTargetType.PRODUCT ->
                "/product/feedList?type=feed&id=${encodeParameter(target.id)}&listType=dateline_desc"
        },
    ),
    title = target.title,
    subTitle = null,
    lastItem = lastItem,
    page = page,
)

private fun encodeParameter(value: String) = URLEncoder.encode(value, "UTF-8")
