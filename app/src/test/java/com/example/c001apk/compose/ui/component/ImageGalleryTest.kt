package com.example.c001apk.compose.ui.component

import com.example.c001apk.compose.logic.model.FeedArticleContentBean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImageGalleryTest {

    @Test
    fun buildArticleImageGalleryOrdersCoverAndImageBlocks() {
        val gallery = buildArticleImageGallery(
            cover = "https://image.coolapk.com/feed/cover.jpg",
            articleList = listOf(
                FeedArticleContentBean(type = "text", message = "intro"),
                FeedArticleContentBean(type = "image", url = "https://image.coolapk.com/feed/1.jpg"),
                FeedArticleContentBean(type = "shareUrl", url = "https://example.com/post"),
                FeedArticleContentBean(type = "image", url = "   "),
                FeedArticleContentBean(type = "image", url = "https://image.coolapk.com/feed/2.jpg"),
            ),
        )

        assertEquals(
            listOf(
                "https://image.coolapk.com/feed/cover.jpg",
                "https://image.coolapk.com/feed/1.jpg",
                "https://image.coolapk.com/feed/2.jpg",
            ),
            gallery.urls,
        )
        assertEquals(0, gallery.coverIndex)
        assertEquals(mapOf(1 to 1, 4 to 2), gallery.itemIndices)
    }

    @Test
    fun buildArticleImageGalleryDeduplicatesSchemeAndThumbnailSuffix() {
        val gallery = buildArticleImageGallery(
            cover = "http://image.coolapk.com/feed/a.jpg.s.jpg",
            articleList = listOf(
                FeedArticleContentBean(type = "image", url = "https://image.coolapk.com/feed/a.jpg"),
                FeedArticleContentBean(type = "image", url = "https://image.coolapk.com/feed/b.jpg"),
                FeedArticleContentBean(type = "image", url = "http://image.coolapk.com/feed/b.jpg.s.jpg"),
            ),
        )

        assertEquals(
            listOf(
                "http://image.coolapk.com/feed/a.jpg.s.jpg",
                "https://image.coolapk.com/feed/b.jpg",
            ),
            gallery.urls,
        )
        assertEquals(0, gallery.coverIndex)
        assertEquals(mapOf(0 to 0, 1 to 1, 2 to 1), gallery.itemIndices)
    }

    @Test
    fun buildArticleImageGalleryHandlesMissingCover() {
        val gallery = buildArticleImageGallery(
            cover = "  ",
            articleList = listOf(
                FeedArticleContentBean(type = "text", message = "paragraph"),
                FeedArticleContentBean(type = "image", url = "https://image.coolapk.com/feed/1.jpg"),
                FeedArticleContentBean(type = "image", url = "https://image.coolapk.com/feed/2.jpg"),
            ),
        )

        assertNull(gallery.coverIndex)
        assertEquals(
            listOf(
                "https://image.coolapk.com/feed/1.jpg",
                "https://image.coolapk.com/feed/2.jpg",
            ),
            gallery.urls,
        )
        assertEquals(mapOf(1 to 0, 2 to 1), gallery.itemIndices)
    }

    @Test
    fun buildCoverGalleryUrlsPlacesCoverFirstWithoutDuplicates() {
        val urls = buildCoverGalleryUrls(
            cover = "https://image.coolapk.com/feed/cover.jpg",
            photos = listOf(
                "http://image.coolapk.com/feed/cover.jpg.s.jpg",
                "",
                "https://image.coolapk.com/feed/1.jpg",
                "https://image.coolapk.com/feed/2.jpg",
                "http://image.coolapk.com/feed/1.jpg",
            ),
        )

        assertEquals(
            listOf(
                "https://image.coolapk.com/feed/cover.jpg",
                "https://image.coolapk.com/feed/1.jpg",
                "https://image.coolapk.com/feed/2.jpg",
            ),
            urls,
        )
    }

    @Test
    fun markdownImageGalleryFindsClickedIndexAndFallsBackWhenAbsent() {
        val (urls, index) = markdownImageGallery(
            imageUrls = listOf(
                "https://image.coolapk.com/feed/1.jpg",
                "http://image.coolapk.com/feed/1.jpg.s.jpg",
                "https://image.coolapk.com/feed/2.jpg",
                "https://image.coolapk.com/feed/3.jpg",
            ),
            clickedUrl = "http://image.coolapk.com/feed/2.jpg.s.jpg",
        )
        assertEquals(
            listOf(
                "https://image.coolapk.com/feed/1.jpg",
                "https://image.coolapk.com/feed/2.jpg",
                "https://image.coolapk.com/feed/3.jpg",
            ),
            urls,
        )
        assertEquals(1, index)

        assertEquals(
            listOf("https://image.coolapk.com/feed/other.jpg") to 0,
            markdownImageGallery(urls, "https://image.coolapk.com/feed/other.jpg"),
        )
        assertEquals(
            listOf("https://image.coolapk.com/feed/only.jpg") to 0,
            markdownImageGallery(emptyList(), "https://image.coolapk.com/feed/only.jpg"),
        )
    }
}
