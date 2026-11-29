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
}
