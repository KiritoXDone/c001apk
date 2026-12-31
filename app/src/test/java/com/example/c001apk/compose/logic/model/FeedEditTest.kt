package com.example.c001apk.compose.logic.model

import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedEditTest {
    private val gson = Gson()

    @Test
    fun ownEditableFeedChecksOwnershipModifyFlagAndType() {
        val editableNormal = feedJson(
            id = "1001",
            uid = "88",
            enableModify = 1,
            feedType = "feed",
        )
        assertTrue(editableNormal.isOwnEditableFeed(isLogin = true, currentUid = "88"))
        assertFalse(editableNormal.isOwnEditableFeed(isLogin = false, currentUid = "88"))
        assertFalse(editableNormal.isOwnEditableFeed(isLogin = true, currentUid = ""))
        assertFalse(editableNormal.isOwnEditableFeed(isLogin = true, currentUid = "99"))

        val authorFlagOnly = feedJson(
            id = "1002",
            uid = "0",
            isFeedAuthor = 1,
            enableModify = 1,
            feedType = "picture",
        )
        assertTrue(authorFlagOnly.isOwnEditableFeed(isLogin = true, currentUid = "88"))

        val largeImageFeed = feedJson(
            id = "1003",
            uid = "88",
            enableModify = 1,
            feedType = "feed",
            isHtmlArticle = 2,
        )
        assertTrue(largeImageFeed.isOwnEditableFeed(isLogin = true, currentUid = "88"))

        val article = feedJson(
            id = "1004",
            uid = "88",
            enableModify = 1,
            feedType = "feedArticle",
            isHtmlArticle = 1,
        )
        assertTrue(article.isOwnEditableFeed(isLogin = true, currentUid = "88"))

        val plainAnswer = feedJson(
            id = "1005",
            uid = "88",
            enableModify = 1,
            feedType = "answer",
            isHtmlArticle = 0,
        )
        assertTrue(plainAnswer.isOwnEditableFeed(isLogin = true, currentUid = "88"))

        val richAnswer = feedJson(
            id = "1006",
            uid = "88",
            enableModify = 1,
            feedType = "answer",
            isHtmlArticle = 1,
        )
        assertFalse(richAnswer.isOwnEditableFeed(isLogin = true, currentUid = "88"))

        val disabledModify = feedJson(
            id = "1007",
            uid = "88",
            enableModify = 0,
            feedType = "feed",
        )
        assertFalse(disabledModify.isOwnEditableFeed(isLogin = true, currentUid = "88"))

        for (blockedType in listOf("vote", "ershou", "trade", "feedVideo", "question", "rating")) {
            val blocked = feedJson(
                id = "1008",
                uid = "88",
                enableModify = 1,
                feedType = blockedType,
            )
            assertFalse(
                "Expected $blockedType not to be editable",
                blocked.isOwnEditableFeed(isLogin = true, currentUid = "88"),
            )
        }
    }

    @Test
    fun parseFeedEditDetailPreservesMetadataAndPics() {
        val root = JsonParser.parseString(
            """
            {
              "data": {
                "id": "556677",
                "feedType": "feed",
                "is_html_article": 2,
                "status": 1,
                "publish_status": 1,
                "message": "原始正文 #话题# [酷]",
                "message_title": "",
                "message_cover": "https://image.coolapk.com/cover.jpg",
                "pic": "https://image.coolapk.com/a.jpg,https://image.coolapk.com/b.jpg",
                "picArr": ["https://image.coolapk.com/a.jpg", "https://image.coolapk.com/b.jpg"],
                "dyh_id": 42,
                "fid": 12,
                "forwardid": "999",
                "extra_url": "https://example.com",
                "disallow_reply": 1,
                "targetType": "apk",
                "targetId": "1234",
                "location": "Shenzhen"
              }
            }
            """.trimIndent(),
        ).asJsonObject

        val detail = requireNotNull(parseFeedEditDetail(root))
        assertEquals("556677", detail.id)
        assertEquals("feed", detail.feedType)
        assertEquals(2, detail.isHtmlArticle)
        assertFalse(detail.isArticle)
        assertTrue(detail.supportsPrivateToggle)
        assertTrue(detail.supportsImageEditing)
        assertEquals(1, detail.publishStatus)
        assertEquals("原始正文 #话题# [酷]", detail.message)
        assertEquals(
            listOf("https://image.coolapk.com/a.jpg", "https://image.coolapk.com/b.jpg"),
            detail.pics,
        )
        assertEquals("42", detail.preservedFields["dyhId"])
        assertEquals("12", detail.preservedFields["fid"])
        assertEquals("999", detail.preservedFields["forwardid"])
        assertEquals("https://example.com", detail.preservedFields["extra_url"])
        assertEquals("1", detail.preservedFields["disallow_reply"])
        assertEquals("apk", detail.preservedFields["targetType"])
        assertEquals("1234", detail.preservedFields["targetId"])
        assertEquals("Shenzhen", detail.preservedFields["location"])
    }

    @Test
    fun parseFeedEditDetailFallsBackToCommaSeparatedPicAndRejectsMissingId() {
        val fallbackRoot = JsonParser.parseString(
            """
            {
              "data": {
                "id": "556678",
                "feedType": "feed",
                "message": "hello",
                "pic": " https://image.coolapk.com/1.jpg , https://image.coolapk.com/2.jpg "
              }
            }
            """.trimIndent(),
        ).asJsonObject

        val detail = requireNotNull(parseFeedEditDetail(fallbackRoot))
        assertEquals(
            listOf("https://image.coolapk.com/1.jpg", "https://image.coolapk.com/2.jpg"),
            detail.pics,
        )

        val missingData = JsonParser.parseString("""{"status":-96,"message":"动态不属于你，无法编辑"}""").asJsonObject
        assertNull(parseFeedEditDetail(missingData))
    }

    @Test
    fun parseFeedEditDetailDetectsUnsupportedArticleBlocksAndPlainTextFallback() {
        val richArticleRoot = JsonParser.parseString(
            """
            {
              "data": {
                "id": "7001",
                "feedType": "feedArticle",
                "is_html_article": 1,
                "message_title": "图文标题",
                "message": "第一段",
                "message_raw_output": "[{\"type\":\"text\",\"message\":\"第一段\"},{\"type\":\"image\",\"url\":\"https://image.coolapk.com/x.jpg\"}]"
              }
            }
            """.trimIndent(),
        ).asJsonObject
        val richDetail = requireNotNull(parseFeedEditDetail(richArticleRoot))
        assertTrue(richDetail.isArticle)
        assertFalse(richDetail.supportsImageEditing)
        assertTrue(richDetail.hasUnsupportedArticleBlocks)

        val plainArticleRoot = JsonParser.parseString(
            """
            {
              "data": {
                "id": "7002",
                "feedType": "feedArticle",
                "is_html_article": 1,
                "message_title": "纯文字图文",
                "message": "",
                "message_raw_output": "[{\"type\":\"text\",\"message\":\"第一段\"},{\"type\":\"text\",\"message\":\"第二段\"}]"
              }
            }
            """.trimIndent(),
        ).asJsonObject
        val plainDetail = requireNotNull(parseFeedEditDetail(plainArticleRoot))
        assertTrue(plainDetail.isArticle)
        assertFalse(plainDetail.hasUnsupportedArticleBlocks)
        assertEquals("第一段\n第二段", plainDetail.message)
    }

    @Test
    fun buildChangeFeedFormEncodesNormalFeedAndArticlePayloads() {
        val normalDetail = FeedEditDetail(
            id = "8001",
            feedType = "feed",
            isHtmlArticle = 2,
            title = "",
            message = "旧文本",
            messageCover = "",
            publishStatus = 0,
            pics = listOf("https://image.coolapk.com/old.jpg"),
            preservedFields = mapOf("fid" to "7", "disallow_reply" to "1"),
        )
        val normalForm = buildChangeFeedForm(
            detail = normalDetail,
            title = "",
            message = "新文本",
            publishStatus = 1,
            picUrls = emptyList(),
        )
        assertEquals("8001", normalForm["id"])
        assertEquals("feed", normalForm["type"])
        assertEquals("2", normalForm["is_html_article"])
        assertEquals("新文本", normalForm["message"])
        assertEquals("1", normalForm["publish_status"])
        assertEquals("", normalForm["pic"])
        assertEquals("7", normalForm["fid"])
        assertEquals("1", normalForm["disallow_reply"])
        assertEquals("1", normalForm["status"])

        val articleDetail = FeedEditDetail(
            id = "8002",
            feedType = "feedArticle",
            isHtmlArticle = 1,
            title = "旧标题",
            message = "旧正文",
            messageCover = "https://image.coolapk.com/cover.jpg",
            publishStatus = 0,
            pics = listOf("https://image.coolapk.com/cover.jpg"),
            preservedFields = mapOf("dyhId" to "5"),
        )
        val articleForm = buildChangeFeedForm(
            detail = articleDetail,
            title = "新标题",
            message = "第一行 \"引号\"\n第二行",
            publishStatus = 0,
            picUrls = articleDetail.pics,
        )
        assertEquals("8002", articleForm["id"])
        assertEquals("feedArticle", articleForm["type"])
        assertEquals("1", articleForm["is_html_article"])
        assertEquals("新标题", articleForm["message_title"])
        assertEquals("https://image.coolapk.com/cover.jpg", articleForm["message_cover"])
        assertEquals("https://image.coolapk.com/cover.jpg", articleForm["pic"])
        assertEquals("5", articleForm["dyhId"])

        val encodedBlocks = JsonParser.parseString(requireNotNull(articleForm["message"])).asJsonArray
        assertEquals(1, encodedBlocks.size())
        assertEquals("text", encodedBlocks[0].asJsonObject.get("type").asString)
        assertEquals("第一行 \"引号\"\n第二行", encodedBlocks[0].asJsonObject.get("message").asString)
    }

    @Test
    fun parseChangeFeedResponseHandlesSuccessCaptchaAndFailure() {
        val okJson = JsonParser.parseString(
            """{"data":{"id":"9001","message":"更新后的内容","change_count":2,"isModified":1}}""",
        ).asJsonObject
        val okResult = parseChangeFeedResponse(okJson, gson)
        assertTrue(okResult is FeedEditSubmission.Success)
        val updated = (okResult as FeedEditSubmission.Success).feed
        assertEquals("9001", updated.id)
        assertEquals("更新后的内容", updated.message)
        assertEquals(2, updated.changeCount)
        assertEquals(1, updated.isModified)

        val captchaJson = JsonParser.parseString(
            """{"status":-1,"messageStatus":"err_request_captcha","message":"请输入图形验证码"}""",
        ).asJsonObject
        val captchaResult = parseChangeFeedResponse(captchaJson, gson)
        assertEquals(FeedEditSubmission.CaptchaRequired("请输入图形验证码"), captchaResult)

        val failJson = JsonParser.parseString(
            """{"status":-96,"error":-96,"message":"动态不属于你，无法编辑"}""",
        ).asJsonObject
        val failResult = parseChangeFeedResponse(failJson, gson)
        assertEquals(FeedEditSubmission.Failure("动态不属于你，无法编辑"), failResult)
    }

    @Test
    fun mergeEditedAttachmentUrlsPreservesSlotOrder() {
        val slots = listOf(
            "https://image.coolapk.com/existing1.jpg",
            null,
            "https://image.coolapk.com/existing2.jpg",
            null,
        )
        val uploaded = listOf(
            "https://image.coolapk.com/new1.jpg",
            "https://image.coolapk.com/new2.jpg",
        )
        assertEquals(
            listOf(
                "https://image.coolapk.com/existing1.jpg",
                "https://image.coolapk.com/new1.jpg",
                "https://image.coolapk.com/existing2.jpg",
                "https://image.coolapk.com/new2.jpg",
            ),
            mergeEditedAttachmentUrls(slots, uploaded),
        )
    }

    @Test
    fun mergeEditedFeedUpdatesContentAndKeepsListOnlyFields() {
        val original = gson.fromJson(
            """
            {
              "id": "9100",
              "entityId": "entity-9100",
              "isStickTop": 1,
              "message": "旧内容",
              "pic": "https://image.coolapk.com/old.jpg",
              "picArr": ["https://image.coolapk.com/old.jpg"],
              "publish_status": 0,
              "change_count": 0,
              "isModified": 0,
              "enableModify": 1,
              "userAction": {"like": 1}
            }
            """.trimIndent(),
            HomeFeedResponse.Data::class.java,
        )
        val serverUpdated = gson.fromJson(
            """
            {
              "id": "9100",
              "message": "新内容",
              "pic": "",
              "picArr": [],
              "publish_status": 1,
              "change_count": 1,
              "isModified": 1
            }
            """.trimIndent(),
            HomeFeedResponse.Data::class.java,
        )

        val merged = original.mergeEditedFeed(serverUpdated)
        assertEquals("9100", merged.id)
        assertEquals("entity-9100", merged.entityId)
        assertEquals(1, merged.isStickTop)
        assertNotNull(merged.userAction)
        assertEquals(1, merged.userAction?.like)
        assertEquals("新内容", merged.message)
        assertEquals("", merged.pic)
        assertEquals(emptyList<String>(), merged.picArr)
        assertEquals(1, merged.publishStatus)
        assertEquals(1, merged.changeCount)
        assertEquals(1, merged.isModified)
        assertEquals(1, merged.enableModify)
    }

    private fun feedJson(
        id: String,
        uid: String,
        enableModify: Int,
        feedType: String,
        isFeedAuthor: Int = 0,
        isHtmlArticle: Int = 0,
    ): HomeFeedResponse.Data =
        gson.fromJson(
            """
            {
              "id": "$id",
              "uid": "$uid",
              "isFeedAuthor": $isFeedAuthor,
              "enableModify": $enableModify,
              "feedType": "$feedType",
              "is_html_article": $isHtmlArticle
            }
            """.trimIndent(),
            HomeFeedResponse.Data::class.java,
        )
}
