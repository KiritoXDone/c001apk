package com.example.c001apk.compose.ui.component

import android.widget.ImageView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.example.c001apk.compose.constant.Constants.SUFFIX_THUMBNAIL
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.util.imageDimensionsOrNull
import com.example.c001apk.compose.util.isGifUrl
import com.example.c001apk.compose.view.NineGridImageView
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Created by bggRGjQaUbCoE on 2024/6/5 */
@Composable
fun NineImageView(
    modifier: Modifier = Modifier,
    pic: String?,
    picArr: List<String>?,
    feedType: String?,
    isSingle: Boolean = false,
    galleryUrls: List<String>? = null,
    galleryStartIndex: Int = 0,
    galleryThumbnailAt: ((Int) -> ImageView?)? = null,
    onSingleThumbnailChange: ((ImageView, Boolean) -> Unit)? = null,
) {
    val prefs = LocalUserPreferences.current

    val primaryContainer = MiuixTheme.colorScheme.primaryContainer.toArgb()
    val onPrimaryContainer = MiuixTheme.colorScheme.onPrimaryContainer.toArgb()

    val (previewUrls, singleImageSize, resolvedGalleryUrls) =
        remember(pic, picArr, feedType, galleryUrls) {
            val photos = picArr.orEmpty()
            val cover =
                if (photos.isNotEmpty() && (feedType == "feedArticle" || feedType == "trade")) {
                    pic?.takeIf { it.isNotEmpty() } ?: photos.first()
                } else null
            val coverSize = cover?.let { imageDimensionsOrNull(it.removeSuffix(SUFFIX_THUMBNAIL)) }
            val urls =
                if (cover != null && coverSize != null && coverSize.first > coverSize.second) {
                    listOf(cover)
                } else photos
            val resolvedSingleSize =
                urls.singleOrNull()?.let { url ->
                    if (url == cover) coverSize
                    else imageDimensionsOrNull(url.removeSuffix(SUFFIX_THUMBNAIL))
                }
            val viewerGallery = when {
                !galleryUrls.isNullOrEmpty() -> galleryUrls.map { it.toPreviewUrl() }
                urls.size == 1 && cover != null ->
                    buildCoverGalleryUrls(cover, photos)
                        .takeIf { it.size > 1 }
                        ?.map { it.toPreviewUrl() }
                else -> null
            }
            Triple(urls.map { it.toPreviewUrl() }, resolvedSingleSize, viewerGallery)
        }

    val hasGif = remember(previewUrls) {
        previewUrls.any { it.replace(SUFFIX_THUMBNAIL, "").isGifUrl }
    }
    val playback = if (hasGif) rememberInlineGifPlayback() else null
    val playbackModifier = when {
        playback == null -> Modifier
        previewUrls.size > 1 -> playback.gridModifier
        else -> playback.modifier
    }
    AndroidView(
        modifier = modifier.then(playbackModifier),
        factory = { NineGridImageView(it) },
        onReset = { it.resetForReuse() },
        onRelease = { it.resetForReuse() },
        update = { imageView ->
            imageView.isSingle = isSingle
            imageView.userAgent = prefs.userAgent
            imageView.colorPrimaryContainer = primaryContainer
            imageView.colorOnPrimaryContainer = onPrimaryContainer
            imageView.viewerUrls = resolvedGalleryUrls
            imageView.viewerStartIndex = galleryStartIndex
            imageView.viewerThumbnailAt = galleryThumbnailAt
            imageView.setSingleImageListener(onSingleThumbnailChange)
            imageView.setUrlList(previewUrls, singleImageSize)
            if (playback != null) {
                playback.onPlaybackChange = { visible ->
                    val bounds = if (previewUrls.size > 1) playback.visibleBounds ?: Rect.Zero else null
                    imageView.updateGifPlayback(visible, bounds)
                }
            }
        },
    )
}

private fun String.toPreviewUrl(): String =
    if (isGifUrl || contains(SUFFIX_THUMBNAIL)) this else "$this$SUFFIX_THUMBNAIL"
