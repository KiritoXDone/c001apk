package com.example.c001apk.compose.ui.component

import android.widget.ImageView
import com.example.c001apk.compose.constant.Constants.SUFFIX_THUMBNAIL
import com.example.c001apk.compose.logic.model.FeedArticleContentBean
import com.example.c001apk.compose.util.http2https
import java.lang.ref.WeakReference

internal data class ArticleImageGallery(
    val urls: List<String>,
    val coverIndex: Int?,
    val itemIndices: Map<Int, Int>,
)

internal class GalleryThumbnailRegistry {
    private val thumbnails = mutableMapOf<Int, MutableList<WeakReference<ImageView>>>()

    val lookup: (Int) -> ImageView? = ::thumbnailAt
    val listener: (Int, ImageView, Boolean) -> Unit = { index, view, bound ->
        if (bound) bind(index, view) else unbind(index, view)
    }

    fun bind(index: Int, view: ImageView) {
        val entries = thumbnails.getOrPut(index) { mutableListOf() }
        entries.removeAll { it.get() == null || it.get() === view }
        entries.add(WeakReference(view))
    }

    fun unbind(index: Int, view: ImageView) {
        val entries = thumbnails[index] ?: return
        entries.removeAll { it.get() == null || it.get() === view }
        if (entries.isEmpty()) thumbnails.remove(index)
    }

    fun thumbnailAt(index: Int): ImageView? {
        val entries = thumbnails[index] ?: return null
        entries.removeAll { it.get() == null }
        if (entries.isEmpty()) {
            thumbnails.remove(index)
            return null
        }
        return entries.asReversed()
            .mapNotNull(WeakReference<ImageView>::get)
            .firstOrNull { it.isAttachedToWindow && it.isShown && it.width > 0 && it.height > 0 }
            ?: entries.lastOrNull()?.get()
    }
}

internal fun canonicalImageKey(url: String): String =
    url.trim().http2https.removeSuffix(SUFFIX_THUMBNAIL)

internal fun buildArticleImageGallery(
    cover: String?,
    articleList: List<FeedArticleContentBean>,
): ArticleImageGallery {
    val urls = mutableListOf<String>()
    val indexByKey = mutableMapOf<String, Int>()
    val itemIndices = mutableMapOf<Int, Int>()

    fun addUrl(raw: String?): Int? {
        val trimmed = raw?.trim()?.takeIf(String::isNotEmpty) ?: return null
        val key = canonicalImageKey(trimmed)
        return indexByKey.getOrPut(key) {
            urls.add(trimmed)
            urls.lastIndex
        }
    }

    val coverIndex = addUrl(cover)
    articleList.forEachIndexed { index, item ->
        if (item.type == "image") {
            addUrl(item.url)?.let { galleryIndex ->
                itemIndices[index] = galleryIndex
            }
        }
    }
    return ArticleImageGallery(urls = urls, coverIndex = coverIndex, itemIndices = itemIndices)
}

internal fun buildCoverGalleryUrls(
    cover: String,
    photos: List<String>,
): List<String> {
    val urls = mutableListOf<String>()
    val seen = mutableSetOf<String>()

    fun addUrl(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        if (seen.add(canonicalImageKey(trimmed))) {
            urls.add(trimmed)
        }
    }

    addUrl(cover)
    photos.forEach(::addUrl)
    return urls
}

internal fun markdownImageGallery(
    imageUrls: List<String>,
    clickedUrl: String,
): Pair<List<String>, Int> {
    val urls = mutableListOf<String>()
    val indexByKey = mutableMapOf<String, Int>()
    imageUrls.forEach { raw ->
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return@forEach
        val key = canonicalImageKey(trimmed)
        if (key !in indexByKey) {
            indexByKey[key] = urls.size
            urls.add(trimmed)
        }
    }
    val clickedTrimmed = clickedUrl.trim()
    val fallback = clickedTrimmed.ifEmpty { clickedUrl }
    if (urls.isEmpty()) return listOf(fallback) to 0
    val matched = indexByKey[canonicalImageKey(clickedTrimmed)]
    return if (matched != null) urls to matched else listOf(fallback) to 0
}
