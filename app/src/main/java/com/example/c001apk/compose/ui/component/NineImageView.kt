package com.example.c001apk.compose.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.example.c001apk.compose.constant.Constants.SUFFIX_THUMBNAIL
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.util.imageDimensionsOrNull
import com.example.c001apk.compose.util.isGifUrl
import com.example.c001apk.compose.util.uncroppedPreviewUrl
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
) {
    val prefs = LocalUserPreferences.current

    val primaryContainer = MiuixTheme.colorScheme.primaryContainer.toArgb()
    val onPrimaryContainer = MiuixTheme.colorScheme.onPrimaryContainer.toArgb()

    AndroidView(
        modifier = modifier,
        factory = { NineGridImageView(it) },
        update = { imageView ->
            imageView.isSingle = isSingle
            imageView.userAgent = prefs.userAgent
            imageView.colorPrimaryContainer = primaryContainer
            imageView.colorOnPrimaryContainer = onPrimaryContainer
            val photos = picArr.orEmpty()
            val cover = if (photos.isNotEmpty() && (feedType == "feedArticle" || feedType == "trade")) {
                pic?.takeIf { it.isNotEmpty() } ?: photos.first()
            } else null
            val coverSize = cover?.let { imageDimensionsOrNull(it.removeSuffix(SUFFIX_THUMBNAIL)) }
            val urls = if (cover != null && coverSize != null && coverSize.first > coverSize.second) {
                listOf(cover)
            } else photos
            val previews = urls.map { url ->
                val originalUrl = url.removeSuffix(SUFFIX_THUMBNAIL)
                val dimensions = if (url == cover) coverSize else imageDimensionsOrNull(originalUrl)
                uncroppedPreviewUrl(originalUrl, url.toPreviewUrl(), dimensions) to dimensions
            }
            imageView.setUrlList(previews.map { it.first }, previews.singleOrNull()?.second)
        },
    )
}

private fun String.toPreviewUrl(): String =
    if (isGifUrl || contains(SUFFIX_THUMBNAIL)) this else "$this$SUFFIX_THUMBNAIL"
