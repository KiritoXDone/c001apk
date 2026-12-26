package com.example.c001apk.compose.ui.feed

import android.widget.ImageView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.FeedRevision
import com.example.c001apk.compose.logic.state.FooterState
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.GalleryThumbnailRegistry
import com.example.c001apk.compose.ui.component.MiuixHeader
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.MiuixScaffold
import com.example.c001apk.compose.ui.component.NineImageView
import com.example.c001apk.compose.ui.component.RichPostText
import com.example.c001apk.compose.ui.component.buildArticleImageGallery
import com.example.c001apk.compose.ui.component.cards.FeedArticleCard
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import com.example.c001apk.compose.ui.component.cards.PostLinkCard
import com.example.c001apk.compose.ui.main.AppDestination
import com.example.c001apk.compose.util.DateUtils.timeStamp2Date
import com.example.c001apk.compose.util.Utils.richToString
import com.example.c001apk.compose.util.longClick
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun FeedHistoryScreen(
    route: AppDestination.FeedHistory,
    onBackClick: () -> Unit,
    onViewVersion: (String) -> Unit,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
) {
    val model = hiltViewModel<FeedHistoryViewModel, FeedHistoryViewModel.Factory> { it.create(route) }
    val revisionThumbnails = remember(route.feedId, route.revisionId) { GalleryThumbnailRegistry() }
    MiuixScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixHeader(
                windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Start + WindowInsetsSides.Top),
                navigationIcon = { BackButton(onBackClick) },
                title = {
                    Text(stringResource(if (route.revisionId == null) R.string.feed_edit_history else R.string.feed_version))
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            when (val state = model.state) {
                is LoadingState.Success -> LazyColumn(
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxSize().testTag("feed_edit_history"),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = padding.calculateTopPadding() + 8.dp,
                        bottom = padding.calculateBottomPadding() + 12.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (val content = state.response) {
                        is FeedHistoryContent.Revisions -> {
                            items(content.items, key = { "${it.isCurrent}-${it.id}" }) { entry ->
                                RevisionCard(entry) {
                                    if (entry.isCurrent) onBackClick() else entry.id?.let(onViewVersion)
                                }
                            }
                            item(key = "footer") {
                                if (model.footer == FooterState.Success) {
                                    LaunchedEffect(content.items.size) { model.load() }
                                }
                                LoadingCard(state = model.footer, onClick = if (model.footer is FooterState.Error) model::load else null)
                            }
                        }
                        is FeedHistoryContent.Version ->
                            revisionBody(content, revisionThumbnails, onOpenLink, onCopyText)
                    }
                }
                else -> LoadingCard(
                    state = state,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 16.dp),
                    onClick = if (state == LoadingState.Loading) null else model::load,
                )
            }
        }
    }
}

@Composable
private fun RevisionCard(entry: FeedRevision, onClick: () -> Unit) {
    val preview = remember(entry) {
        listOf(entry.title, entry.messageTitle, entry.message)
            .firstOrNull { !it.isNullOrBlank() }?.richToString()?.trim()
    }
    val time = entry.dateline?.takeIf { it > 0 }?.let(::timeStamp2Date)
    val description = listOfNotNull(
        if (entry.isCurrent) stringResource(R.string.feed_current_version) else null,
        time,
        if (entry.publishStatus == 1) stringResource(R.string.label_private) else null,
    ).joinToString(" · ")
    Card(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = preview?.takeIf(String::isNotBlank) ?: stringResource(R.string.feed_version),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    style = MiuixTheme.textStyles.body1,
                )
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
            Icon(
                imageVector = MiuixIconVectors.chevronForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
            )
        }
    }
}

private fun LazyListScope.revisionBody(
    version: FeedHistoryContent.Version,
    thumbnails: GalleryThumbnailRegistry,
    onOpenLink: (String, String?) -> Unit,
    onCopyText: (String?) -> Unit,
) {
    val post = version.post
    val article = version.article
    val title = post.messageTitle?.takeIf(String::isNotBlank) ?: post.title
    if (!title.isNullOrBlank()) {
        item {
            Text(
                title.richToString(),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                style = MiuixTheme.textStyles.title2,
            )
        }
    }
    if (!article.isNullOrEmpty()) {
        val gallery = buildArticleImageGallery(post.messageCover, article)
        val sharedGalleryUrls = gallery.urls.takeIf { it.size > 1 }
        post.messageCover?.takeIf(String::isNotBlank)?.let { cover ->
            item(key = "cover") {
                val coverIndex = gallery.coverIndex
                val onCoverThumbnailChange = remember(coverIndex, thumbnails) {
                    if (coverIndex != null) {
                        { view: ImageView, bound: Boolean ->
                            thumbnails.listener(coverIndex, view, bound)
                        }
                    } else null
                }
                NineImageView(
                    pic = null,
                    picArr = listOf(cover),
                    feedType = null,
                    isSingle = true,
                    galleryUrls = sharedGalleryUrls,
                    galleryStartIndex = coverIndex ?: 0,
                    galleryThumbnailAt = thumbnails.lookup,
                    onSingleThumbnailChange = onCoverThumbnailChange,
                )
            }
        }
        itemsIndexed(
            article,
            key = { index, _ -> "revision:$index" },
            contentType = { _, it -> it.type },
        ) { index, block ->
            val itemGalleryIndex = gallery.itemIndices[index]
            val onItemThumbnailChange = remember(itemGalleryIndex, thumbnails) {
                if (itemGalleryIndex != null) {
                    { view: ImageView, bound: Boolean ->
                        thumbnails.listener(itemGalleryIndex, view, bound)
                    }
                } else null
            }
            FeedArticleCard(
                item = block,
                onOpenLink = onOpenLink,
                onCopyText = onCopyText,
                galleryUrls = if (itemGalleryIndex != null) sharedGalleryUrls else null,
                galleryIndex = itemGalleryIndex ?: 0,
                galleryThumbnailAt = thumbnails.lookup,
                onThumbnailChange = onItemThumbnailChange,
            )
        }
    } else {
        if (!post.message.isNullOrBlank()) {
            item {
                RichPostText(
                    text = post.message,
                    modifier = Modifier.fillMaxWidth().longClick { onCopyText(post.message) }.padding(4.dp),
                    lineSpacingMultiplier = 1.45f,
                    onOpenLink = onOpenLink,
                )
            }
        }
        val photos = post.picArr.orEmpty().ifEmpty { listOfNotNull(post.pic?.takeIf(String::isNotBlank)) }
        if (photos.isNotEmpty()) {
            item { NineImageView(pic = post.pic, picArr = photos, feedType = post.feedType) }
        }
    }
    if (!post.extraUrl.isNullOrBlank()) {
        item {
            PostLinkCard(
                url = post.extraUrl,
                title = post.extraTitle,
                iconUrl = post.extraPic,
                onLongClick = { onCopyText(post.extraUrl) },
                onOpenLink = onOpenLink,
            )
        }
    }
}
