package com.example.c001apk.compose.util

import org.junit.Assert.*
import org.junit.Test

class CoolapkLinkTest {
    @Test
    fun queryDecodingKeepsLiteralPercentAndPlusForTypedRoutes() {
        val link = CoolapkLink.parse("coolmarket://search?searchValue=user_tag%3A%25s%25d%20C%2B%2B%20%2520")!!
        assertEquals("user_tag:%s%d C++ %20", link.query["searchValue"])
        val carousel = CoolapkLink.parse("/page?url=%2Ffeed%3Fq%3Da%2526b%252Bc")!!
        assertEquals("/feed?q=a%26b%2Bc", carousel.query["url"])
    }

    @Test
    fun acceptsBothCoolapkAndCoolapk1s() {
        for (host in CoolapkLink.hosts) for (scheme in listOf("http", "https")) {
            val link = CoolapkLink.parse("$scheme://$host/feed/123?shareUid=999#comments")!!
            assertEquals(listOf("feed", "123"), link.segments)
        }
        assertNotNull(CoolapkLink.parse("https://coolapk1s.com/event/123"))
        assertNotNull(CoolapkLink.parse("https://www.coolapk1s.com/event/123"))
    }

    @Test
    fun handlesOfficialAndRouteAuthoritySchemes() {
        for (url in
            listOf(
                "coolmarket://feed/123",
                "coolmarket://www.coolapk.com/feed/123",
                "coolmarket://com.coolapk.market/feed/123",
            )) assertEquals(listOf("feed", "123"), CoolapkLink.parse(url)!!.segments)
    }

    @Test
    fun preservesEncodedTopicsAndSeparatesSearchQuery() {
        assertEquals(
            listOf("t", "C++"),
            CoolapkLink.parse("https://coolapk.com/t/C%2B%2B?type=8")!!.segments,
        )
        assertEquals(
            "a b",
            CoolapkLink.parse("coolmarket://com.coolapk.market/search?searchValue=a+b")!!
                .query["searchValue"],
        )
    }

    @Test
    fun rejectsHostConfusionCredentialsAndInvalidInput() {
        for (url in
            listOf(
                "https://coolapk.com.example.com/feed/123",
                "https://notcoolapk1s.com/feed/123",
                "https://coolapk.com@evil.example/feed/123",
                "file:///feed/123",
                "/feed/%ZZ",
                "/feed/%2F123",
            )) assertNull(url, CoolapkLink.parse(url))
    }

    @Test
    fun extractsFirstSupportedSharedLink() {
        assertEquals(
            "https://www.coolapk1s.com/feed/123",
            CoolapkLink.fromSharedText(
                "分享内容\nhttps://example.com/no\nhttps://www.coolapk1s.com/feed/123\n分享自c001apk",
            ),
        )
    }

    @Test
    fun shareDefaultsToCoolapk1sAndKeepsCopySingleLink() {
        assertEquals(3, ShareContent.text(ShareType.TOPIC, "C++", "<b>标题</b>").lines().size)
        assertTrue(
            ShareContent.text(ShareType.TOPIC, "C++", "标题")
                .contains("https://www.coolapk1s.com/t/C%2B%2B"),
        )
        assertFalse(ShareContent.text(ShareType.FEED, "123").contains("www.coolapk.com"))
        assertEquals("https://www.coolapk1s.com/feed/123", ShareContent.link(ShareType.FEED, "123"))
    }

    @Test
    fun externalLinksAcceptRealWorldCharactersAndRejectUnsafeSchemes() {
        assertNotNull(CoolapkLink.normalizeExternal("https://raw.githubusercontent.com/u/r/main/书源[452].json"))
        assertNotNull(CoolapkLink.normalizeExternal(" https://pan.quark.cn/s/abc123#/list/share "))
        assertNotNull(CoolapkLink.normalizeExternal("https://my_sub.example.com/a b?k=1|2&p=100%"))
        assertEquals(
            "https://example.com/a",
            CoolapkLink.normalizeExternal("//example.com/a"),
        )
        assertFalse(CoolapkLink.external("https://user@evil.example/a"))
        assertFalse(CoolapkLink.external("file:///etc/hosts"))
        assertFalse(CoolapkLink.external("javascript:alert(1)"))
    }

    @Test
    fun findsPlainUrlsAndAppLinksInCommentText() {
        val text = "老规矩领取 https://pan.quark.cn/s/abc123，导入 legado://import/bookSource?src=https://a.com/s.json。"
        val found = CoolapkLink.findPlainUrls(text).map { it.second }
        assertEquals(
            listOf(
                "https://pan.quark.cn/s/abc123",
                "legado://import/bookSource?src=https://a.com/s.json",
            ),
            found,
        )
        assertTrue(CoolapkLink.isCoolapkImageHost("https://image.coolapk.com/feed/1.jpg"))
        assertFalse(CoolapkLink.isCoolapkImageHost("https://example.com/?ref=image.coolapk.com"))
    }

    @Test
    fun resolvesCoolapkArticlesAndDetailVariantsToNativeFeed() {
        val directFeeds =
            listOf(
                "/feed/12345",
                "feed/12345",
                "www.coolapk.com/feed/12345",
                "//www.coolapk.com/feed/12345",
                "https://www.coolapk.com/feed/12345.html",
                "https://www.coolapk.com/feed/12345/detail",
                "https://www.coolapk.com/feed/detail?id=12345",
                "/v6/feed/detail?id=12345",
                "coolmarket://feed?id=12345",
                "coolmarket://www.coolapk.com/feed/detail?id=12345",
                "coolapk://feed/12345",
                "/article/12345",
                "https://www.coolapk.com/article/12345",
                "coolmarket://article/12345",
                "/feedArticle/12345",
                "/dyhArticle/12345",
                "/dyh/99/article/12345",
                "/vote/12345",
                "/video/12345",
                "/trade/12345",
                "/ershou/12345",
                "https://www.coolapk.com/#/feed/12345",
                "#/article/12345",
                "https://www.coolapk.com/feed/12345?shareKey=abc&shareTitle=测试[1]|50%",
            )
        for (url in directFeeds) {
            assertEquals(url, CoolapkLinkTarget.Feed("12345", false, null), CoolapkLink.resolve(url))
        }
        assertEquals(
            CoolapkLinkTarget.Feed("12345", true, "888"),
            CoolapkLink.resolve("https://www.coolapk.com/feed/detail?id=12345&rid=888"),
        )
    }

    @Test
    fun resolvesRedirectsPagesOtherEntitiesAndWebFallbacks() {
        assertEquals(
            CoolapkLinkTarget.Feed("12345", false, null),
            CoolapkLink.resolve("https://www.coolapk.com/link?url=https%3A%2F%2Fwww.coolapk.com%2Farticle%2F12345"),
        )
        assertEquals(
            CoolapkLinkTarget.Feed("12345", false, null),
            CoolapkLink.resolve("/link?url=https%253A%252F%252Fwww.coolapk.com%252Ffeed%252F12345"),
        )
        assertEquals(
            CoolapkLinkTarget.Carousel("/feed/multiTagFeedList?tag=数码", "话题"),
            CoolapkLink.resolve("/page?title=话题&url=%2Ffeed%2FmultiTagFeedList%3Ftag%3D%E6%95%B0%E7%A0%81", "话题"),
        )
        assertEquals(
            CoolapkLinkTarget.Carousel("/feed/multiTagFeedList?tag=数码", ""),
            CoolapkLink.resolve("#/feed/multiTagFeedList?tag=数码"),
        )
        assertEquals(CoolapkLinkTarget.User("1001"), CoolapkLink.resolve("/user/space?uid=1001"))
        assertEquals(CoolapkLinkTarget.User("1001"), CoolapkLink.resolve("/user/1001"))
        assertEquals(CoolapkLinkTarget.UserFollowList, CoolapkLink.resolve("/user/myFollowList"))
        assertEquals(
            CoolapkLinkTarget.Topic(tag = "数码", id = null),
            CoolapkLink.resolve("/topic/newTagDetail?tag=数码"),
        )
        assertEquals(
            CoolapkLinkTarget.Topic(tag = null, id = "2001"),
            CoolapkLink.resolve("/product/detail?id=2001"),
        )
        assertEquals(CoolapkLinkTarget.Dyh("3001", "专栏"), CoolapkLink.resolve("/dyh/detail?id=3001", "专栏"))
        assertEquals(CoolapkLinkTarget.Collection("4001"), CoolapkLink.resolve("/collection/detail?id=4001"))
        assertEquals(CoolapkLinkTarget.Event("5001"), CoolapkLink.resolve("/event/detail?id=5001"))
        assertEquals(
            CoolapkLinkTarget.App("com.example.demo"),
            CoolapkLink.resolve("/apk/detail?packageName=com.example.demo"),
        )
        assertEquals(
            CoolapkLinkTarget.ExternalWeb("https://www.coolapk.com/file/12345"),
            CoolapkLink.resolve("/file/12345"),
        )
        assertEquals(
            CoolapkLinkTarget.ExternalWeb("https://www.coolapk.com/s/abc"),
            CoolapkLink.resolve("https://www.coolapk.com/s/abc"),
        )
        assertEquals(CoolapkLinkTarget.Unsupported, CoolapkLink.resolve("javascript:alert(1)"))
        assertEquals(CoolapkLinkTarget.Unsupported, CoolapkLink.resolve("file:///etc/hosts"))
        assertEquals(CoolapkLinkTarget.Unsupported, CoolapkLink.resolve("https://user@evil.example/a"))
    }

    @Test
    fun relaxesCoolapkSubdomainsPortsAndExternalAppSchemesSafely() {
        assertEquals(
            CoolapkLinkTarget.Feed("75502724", false, null),
            CoolapkLink.resolve("https://dyh.coolapk.com/article/75502724"),
        )
        assertEquals(
            CoolapkLinkTarget.Feed("75502724", false, null),
            CoolapkLink.resolve("https://www.coolapk.com:8443/feed/detail/75502724"),
        )
        assertEquals(
            CoolapkLinkTarget.Feed("75502724", false, null),
            CoolapkLink.resolve("https://c.coolapk.com/feed/share/75502724?shareKey=abc~123"),
        )
        assertEquals(
            CoolapkLinkTarget.ExternalWeb("https://www.coolapk.com/album/12345"),
            CoolapkLink.resolve("/album/12345"),
        )
        assertEquals(
            CoolapkLinkTarget.ExternalApp("bilibili://video/BV1xx411c7mD"),
            CoolapkLink.resolve("bilibili://video/BV1xx411c7mD"),
        )
        assertEquals(
            CoolapkLinkTarget.ExternalApp("mailto:test@example.com"),
            CoolapkLink.resolve("mailto:test@example.com"),
        )
        assertEquals(
            CoolapkLinkTarget.ExternalWeb("https://my_host.local/path?q=a|b"),
            CoolapkLink.resolve("https://my_host.local/path?q=a|b"),
        )
        assertEquals(
            CoolapkLinkTarget.ExternalWeb("https://invalid_host..example/path?a=1"),
            CoolapkLink.resolve("https://invalid_host..example/path?a=1"),
        )
        assertEquals(CoolapkLinkTarget.Unsupported, CoolapkLink.resolve("content://com.example/a"))
        assertEquals(CoolapkLinkTarget.Unsupported, CoolapkLink.resolve("intent://scan/#Intent;end"))
    }

    @Test
    fun resolvesFeedWriterAndAuxiliaryFeedRoutesWithoutWeb404Fallback() {
        val ratingUrls =
            listOf(
                "/feed/writer?type=rating&targetType=product&targetId=258415",
                "https://www.coolapk.com/feed/writer?type=rating&targetType=product&targetId=258415",
                "coolmarket://feed/writer?type=rating&targetType=product&targetId=258415",
                "#/feed/writer?type=rating&targetType=product&targetId=258415",
                "/v6/feed/writer?type=rating&targetId=258415",
                "/feed/writer?type=rating&targetType=product&id=258415&title=点击点评",
            )
        for (url in ratingUrls) {
            assertEquals(
                url,
                CoolapkLinkTarget.FeedWriter(
                    targetType = "product_phone",
                    targetId = "258415",
                    tag = null,
                    message = null,
                ),
                CoolapkLink.resolve(url),
            )
        }

        assertEquals(
            CoolapkLinkTarget.FeedWriter(
                targetType = "tag",
                targetId = null,
                tag = "Redmi K70",
                message = "晒亮屏时长",
            ),
            CoolapkLink.resolve("/feed/writer?type=topic&tag=%23Redmi+K70%23&message=晒亮屏时长"),
        )
        assertEquals(
            CoolapkLinkTarget.FeedWriter(
                targetType = "apk",
                targetId = "1000004599",
                tag = null,
                message = null,
            ),
            CoolapkLink.resolve("/feed/writer?type=feed&targetType=apk&targetId=4599"),
        )
        assertEquals(
            CoolapkLinkTarget.App("com.coolapk.market"),
            CoolapkLink.resolve("/feed/writer?type=feed&targetType=apk&targetId=com.coolapk.market"),
        )
        assertEquals(
            CoolapkLinkTarget.FeedWriter(targetType = null, targetId = null, tag = null, message = null),
            CoolapkLink.resolve("/feed/writer"),
        )
        assertEquals(
            CoolapkLinkTarget.Topic(tag = null, id = "258415"),
            CoolapkLink.resolve("/feed/writer?type=question&targetType=product&targetId=258415"),
        )
        assertEquals(
            CoolapkLinkTarget.Topic(tag = "数码", id = null),
            CoolapkLink.resolve("/feed/writer?type=goods&tag=数码"),
        )
        assertEquals(
            CoolapkLinkTarget.Unsupported,
            CoolapkLink.resolve("/feed/writer?type=qrcode"),
        )
        assertEquals(
            CoolapkLinkTarget.Carousel("/feed/multiTagFeedList?tag=数码&title=数码", "数码"),
            CoolapkLink.resolve("/feed/multiTagFeedList?tag=数码&title=数码"),
        )
        assertEquals(
            CoolapkLinkTarget.User("1001"),
            CoolapkLink.resolve("/feed/nodeRatingList?uid=1001"),
        )
    }
}
