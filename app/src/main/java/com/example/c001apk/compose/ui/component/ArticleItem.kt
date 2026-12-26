package com.example.c001apk.compose.ui.component

import android.widget.ImageView
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.c001apk.compose.logic.model.FeedArticleContentBean
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.ui.component.cards.FeedArticleCard
import com.example.c001apk.compose.ui.component.cards.FeedBottomInfo
import com.example.c001apk.compose.ui.component.cards.FeedRows
import com.example.c001apk.compose.ui.feed.FeedDetailAuthor
import com.example.c001apk.compose.ui.feed.ReadingSurface
import top.yukonga.miuix.kmp.basic.Text

fun LazyListScope.ArticleItem(
    response: HomeFeedResponse.Data,
    articleList: List<FeedArticleContentBean>,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
    onLike: () -> Unit,
    onViewUser: (String) -> Unit,
    onViewEditHistory: () -> Unit,
    onComments: () -> Unit,
    afterTitle: (@Composable () -> Unit)? = null,
    afterMessage: (@Composable () -> Unit)? = null,
    galleryThumbnailAt: ((Int) -> ImageView?)? = null,
    onGalleryThumbnailChange: ((Int, ImageView, Boolean) -> Unit)? = null,
) {
    val hasCover = !response.messageCover.isNullOrEmpty()
    val hasTitle = !response.title.isNullOrEmpty()
    val hasRows = response.targetRow != null || !response.relationRows.isNullOrEmpty()
    val gallery = buildArticleImageGallery(response.messageCover, articleList)
    val sharedGalleryUrls = gallery.urls.takeIf { it.size > 1 }
    item(key = "header") {
        FeedDetailAuthor(
            data = response,
            onViewEditHistory = onViewEditHistory,
            onViewUser = onViewUser,
            footer =
                if (!hasTitle && afterTitle != null) {
                    {
                        Column(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 8.dp),
                        ) {
                            afterTitle()
                        }
                    }
                } else null,
        )
    }
    if (hasCover)
        item(key = "cover") {
            val coverIndex = gallery.coverIndex
            val onCoverThumbnailChange = remember(coverIndex, onGalleryThumbnailChange) {
                if (coverIndex != null && onGalleryThumbnailChange != null) {
                    { view: ImageView, bound: Boolean ->
                        onGalleryThumbnailChange(coverIndex, view, bound)
                    }
                } else null
            }
            ReadingSurface {
                NineImageView(
                    modifier =
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 12.dp),
                    pic = null,
                    picArr = listOf(response.messageCover.orEmpty()),
                    feedType = null,
                    isSingle = true,
                    galleryUrls = sharedGalleryUrls,
                    galleryStartIndex = coverIndex ?: 0,
                    galleryThumbnailAt = galleryThumbnailAt,
                    onSingleThumbnailChange = onCoverThumbnailChange,
                )
            }
        }
    if (hasTitle)
        item(key = "title") {
            ReadingSurface {
                Text(
                    response.title.orEmpty(),
                    modifier =
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                )
                if (afterTitle != null) {
                    Column(
                        Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 12.dp),
                    ) {
                        afterTitle()
                    }
                }
            }
        }
    itemsIndexed(
        articleList,
        key = { index, _ -> "article:$index" },
        contentType = { _, item -> item.type },
    ) { index, item ->
        val itemGalleryIndex = gallery.itemIndices[index]
        val onItemThumbnailChange = remember(itemGalleryIndex, onGalleryThumbnailChange) {
            if (itemGalleryIndex != null && onGalleryThumbnailChange != null) {
                { view: ImageView, bound: Boolean ->
                    onGalleryThumbnailChange(itemGalleryIndex, view, bound)
                }
            } else null
        }
        ReadingSurface {
            FeedArticleCard(
                item = item,
                onOpenLink = onOpenLink,
                onCopyText = onCopyText,
                galleryUrls = if (itemGalleryIndex != null) sharedGalleryUrls else null,
                galleryIndex = itemGalleryIndex ?: 0,
                galleryThumbnailAt = galleryThumbnailAt,
                onThumbnailChange = onItemThumbnailChange,
            )
        }
    }
    item(key = "bottom") {
        ReadingSurface(last = !hasRows) {
            if (afterMessage != null) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { afterMessage() }
            }
            FeedBottomInfo(
                modifier =
                    Modifier.padding(horizontal = 16.dp)
                        .padding(top = 12.dp, bottom = if (hasRows) 4.dp else 12.dp),
                isFeedContent = true,
                ip = response.ipLocation.orEmpty(),
                dateline = response.dateline ?: 0,
                replyNum = response.discussionCount,
                isQuestion = response.isQuestionFeed,
                likeNum = response.likenum.orEmpty(),
                onViewFeed = onComments,
                onLike = onLike,
                like = response.userAction?.like,
            )
        }
    }
    if (hasRows)
        item(key = "rows") {
            ReadingSurface(last = true) {
                FeedRows(
                    isFeedContent = true,
                    relationRows = response.relationRows,
                    targetRow = response.targetRow,
                    onOpenLink = onOpenLink,
                )
            }
        }
}
