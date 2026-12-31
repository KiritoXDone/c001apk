package com.example.c001apk.compose.logic.network

import com.example.c001apk.compose.logic.model.FeedEditDetail
import com.example.c001apk.compose.logic.model.buildChangeFeedForm
import com.example.c001apk.compose.logic.network.session.ExpectedAccountRevision
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class FeedEditRequestTest {
    private val api =
        Retrofit.Builder()
            .baseUrl("https://api.coolapk.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)

    @Test
    fun getFeedEditDetailBuildsExpectedQueryAndAccountRevisionTag() {
        val revision = ExpectedAccountRevision(42L)
        val request = api.getFeedEditDetail(
            id = "7654321",
            expectedAccountRevision = revision,
        ).request()

        assertEquals("GET", request.method)
        assertEquals("/v6/feed/changeDetail", request.url.encodedPath)
        assertEquals("7654321", request.url.queryParameter("id"))
        assertEquals("", request.url.queryParameter("rid"))
        assertEquals("", request.url.queryParameter("noticeId"))
        assertEquals("", request.url.queryParameter("fromApi"))
        assertEquals(setOf("id", "rid", "noticeId", "fromApi"), request.url.queryParameterNames)
        assertEquals(revision, request.tag(ExpectedAccountRevision::class.java))
    }

    @Test
    fun postChangeFeedBuildsFormUrlEncodedPayloadAndAccountRevisionTag() {
        val revision = ExpectedAccountRevision(42L)
        val detail = FeedEditDetail(
            id = "7654321",
            feedType = "feed",
            isHtmlArticle = 0,
            title = "",
            message = "old",
            messageCover = "",
            publishStatus = 0,
            pics = emptyList(),
            preservedFields = mapOf("fid" to "9", "dyhId" to "0"),
        )
        val form = buildChangeFeedForm(
            detail = detail,
            title = "",
            message = "修改后的正文",
            publishStatus = 1,
            picUrls = listOf("https://image.coolapk.com/p1.jpg"),
        )
        val request = api.postChangeFeed(
            data = form,
            expectedAccountRevision = revision,
        ).request()

        assertEquals("POST", request.method)
        assertEquals("/v6/feed/changeFeed", request.url.encodedPath)
        assertEquals(revision, request.tag(ExpectedAccountRevision::class.java))
        val body = requireNotNull(request.body)
        assertEquals("application/x-www-form-urlencoded", body.contentType().toString())
        val wire = Buffer()
        body.writeTo(wire)
        val parsed = parseFormUrlEncoded(wire.readUtf8())
        assertEquals("7654321", parsed["id"])
        assertEquals("feed", parsed["type"])
        assertEquals("0", parsed["is_html_article"])
        assertEquals("修改后的正文", parsed["message"])
        assertEquals("1", parsed["publish_status"])
        assertEquals("https://image.coolapk.com/p1.jpg", parsed["pic"])
        assertEquals("9", parsed["fid"])
    }

    private fun parseFormUrlEncoded(encoded: String): Map<String, String> =
        encoded.split('&')
            .filter(String::isNotEmpty)
            .associate { pair ->
                val idx = pair.indexOf('=')
                if (idx < 0) {
                    decode(pair) to ""
                } else {
                    decode(pair.substring(0, idx)) to decode(pair.substring(idx + 1))
                }
            }

    private fun decode(value: String): String =
        URLDecoder.decode(value, StandardCharsets.UTF_8.name())
}
