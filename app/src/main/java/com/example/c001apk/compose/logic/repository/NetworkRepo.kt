package com.example.c001apk.compose.logic.repository

import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.settings.AppLanguage
import com.example.c001apk.compose.constant.Constants.LOADING_FAILED
import com.example.c001apk.compose.di.AccountService
import com.example.c001apk.compose.di.Api1Service
import com.example.c001apk.compose.di.Api1ServiceNoRedirect
import com.example.c001apk.compose.di.Api2Service
import com.example.c001apk.compose.logic.model.AccountCollection
import com.example.c001apk.compose.logic.model.FeedContentResponse
import com.example.c001apk.compose.logic.model.FeedEditDetail
import com.example.c001apk.compose.logic.model.FeedEditSubmission
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.model.ProductConfigData
import com.example.c001apk.compose.logic.model.ANSWER_TYPE
import com.example.c001apk.compose.logic.model.AnswerSort
import com.example.c001apk.compose.logic.model.VOTE_COMMENT_TYPE
import com.example.c001apk.compose.logic.model.configSections
import com.example.c001apk.compose.logic.model.parseChangeFeedResponse
import com.example.c001apk.compose.logic.model.parseFeedEditDetail
import com.example.c001apk.compose.logic.network.ApiFailure
import com.example.c001apk.compose.logic.network.ApiFailureKind
import com.example.c001apk.compose.logic.network.ApiFailures
import com.example.c001apk.compose.logic.network.ApiService
import com.example.c001apk.compose.logic.network.SkipCaptcha
import com.example.c001apk.compose.logic.network.feedSearchScope
import com.example.c001apk.compose.logic.network.session.ExpectedAccountRevision
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.util.CookieUtil
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.reflect.TypeToken
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

/** Created by bggRGjQaUbCoE on 2024/6/3 */
@Singleton
class NetworkRepo internal constructor(
    private val apiService: ApiService,
    private val apiServiceNoRedirect: ApiService,
    private val api2Service: ApiService,
    private val accountService: ApiService,
    private val resolveString: (Int, List<Any>) -> String,
) {
    @Inject
    constructor(
        @Api1Service apiService: ApiService,
        @Api1ServiceNoRedirect apiServiceNoRedirect: ApiService,
        @Api2Service api2Service: ApiService,
        @AccountService accountService: ApiService,
    ) : this(
        apiService,
        apiServiceNoRedirect,
        api2Service,
        accountService,
        { resId, formatArgs -> AppLanguage.getString(resId, *formatArgs.toTypedArray()) },
    )

    suspend fun getHomeFeed(
        page: Int,
        firstLaunch: Int,
        installTime: String,
        firstItem: String?,
        lastItem: String?,
    ) = flowList {
        api2Service.getHomeFeed(page, firstLaunch, installTime, firstItem, lastItem).await()
    }

    suspend fun getFeedContent(
        url: String,
        verifyCaptcha: Boolean = false,
        expectedAccountRevision: Long? = null,
    ) = flowData {
        val id = ("https://api.coolapk.com" + url).toHttpUrl().queryParameter("id")
        val revisionTag = expectedAccountRevision?.let {
            com.example.c001apk.compose.logic.network.session.ExpectedAccountRevision(it)
        }
        try {
            apiService
                .getFeedContent(
                    url,
                    if (verifyCaptcha) null
                    else com.example.c001apk.compose.logic.network.SkipCaptcha(),
                    revisionTag,
                )
                .await(expectedAccountRevision)
        } catch (failure: com.example.c001apk.compose.logic.network.ApiFailure) {
            if (
                verifyCaptcha ||
                    id?.matches(Regex("^[0-9]+$")) != true ||
                    failure.kind !in
                        listOf(
                            com.example.c001apk.compose.logic.network.ApiFailureKind.CAPTCHA,
                            com.example.c001apk.compose.logic.network.ApiFailureKind.AUTHENTICATION,
                        )
            )
                throw failure
            val public =
                try {
                    apiService
                        .getFeedContent(
                            "https://www.coolapk.com/feed/$id",
                            com.example.c001apk.compose.logic.network.SkipCaptcha(),
                            revisionTag,
                        )
                        .await(expectedAccountRevision)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    throw com.example.c001apk.compose.logic.network.ApiFailure(
                        failure.kind,
                        "Public feed body is unavailable",
                        userMessageRes = R.string.public_feed_unavailable,
                    )
                }
            public.copy(data = public.data?.copy(userAction = null), isPublic = true)
        }
    }

    suspend fun getFeedContentReply(
        id: String,
        listType: String,
        page: Int,
        firstItem: String?,
        lastItem: String?,
        discussMode: Int,
        feedType: String,
        blockStatus: Int,
        fromFeedAuthor: Int,
        verifyCaptcha: Boolean = true,
        expectedAccountRevision: Long? = null,
    ) = flowList {
        api2Service
            .getFeedContentReply(
                id,
                listType,
                page,
                firstItem,
                lastItem,
                discussMode,
                feedType,
                blockStatus,
                fromFeedAuthor,
                if (verifyCaptcha) null
                else com.example.c001apk.compose.logic.network.SkipCaptcha(),
                expectedAccountRevision?.let {
                    com.example.c001apk.compose.logic.network.session.ExpectedAccountRevision(it)
                },
            )
            .await(expectedAccountRevision)
    }

    suspend fun getSearch(
        type: String,
        feedType: String,
        sort: String,
        keyWord: String,
        pageType: String?,
        pageParam: String?,
        page: Int,
        lastItem: String?,
        verifyCaptcha: Boolean = true,
        expectedAccountRevision: Long? = null,
    ) = flowList {
        apiService
            .getSearch(
                type,
                feedType,
                sort,
                keyWord,
                pageType,
                pageParam,
                page,
                lastItem,
                skipCaptcha = if (verifyCaptcha) null else com.example.c001apk.compose.logic.network.SkipCaptcha(),
                expectedAccountRevision = expectedAccountRevision?.let {
                    com.example.c001apk.compose.logic.network.session.ExpectedAccountRevision(it)
                },
            )
            .await(expectedAccountRevision)
    }

    suspend fun getFeedSearch(
        keyword: String,
        feedType: String,
        sort: String,
        isStrict: Boolean,
        pageType: String?,
        pageParam: String?,
        page: Int,
        lastItem: String?,
    ) = flowList {
        val scope = feedSearchScope(pageType, pageParam)
        apiService.getSearch(
            "feed", feedType, sort, keyword, scope?.type, scope?.parameter, page, lastItem,
            isStrict = if (isStrict) 1 else 0,
        ).await()
    }

    suspend fun getReply2Reply(id: String, page: Int, lastItem: String?) = flowList {
        apiService.getReply2Reply(id, page, lastItem).await()
    }

    suspend fun getTopicLayout(
        url: String,
        tag: String?,
        id: String?,
        verifyCaptcha: Boolean = true,
        expectedAccountRevision: Long? = null,
    ) = flowData {
        api2Service.getTopicLayout(
            url,
            tag,
            id,
            skipCaptcha = if (verifyCaptcha) null else com.example.c001apk.compose.logic.network.SkipCaptcha(),
            expectedAccountRevision = expectedAccountRevision?.let {
                com.example.c001apk.compose.logic.network.session.ExpectedAccountRevision(it)
            },
        ).await(expectedAccountRevision)
    }

    suspend fun getProductConfig(id: String) = fire {
        val response = apiService.getProductConfig(id).await()
        val sections = response.configSections()
        when {
            sections.isNotEmpty() ->
                Result.success(
                    ProductConfigData(
                        title = response.data?.title.orEmpty(),
                        sections = sections,
                    ),
                )
            !response.message.isNullOrBlank() ->
                Result.failure(
                    IllegalStateException(mapServerMessage(response.message)),
                )
            else -> Result.failure(IllegalStateException(LOADING_FAILED))
        }
    }

    suspend fun getUserSpace(
        uid: String,
        verifyCaptcha: Boolean = true,
        expectedAccountRevision: Long? = null,
    ) = flowData {
        apiService.getUserSpace(
            uid,
            skipCaptcha = if (verifyCaptcha) null else com.example.c001apk.compose.logic.network.SkipCaptcha(),
            expectedAccountRevision = expectedAccountRevision?.let {
                com.example.c001apk.compose.logic.network.session.ExpectedAccountRevision(it)
            },
        ).await(expectedAccountRevision)
    }

    suspend fun getUserFeed(uid: String, page: Int, lastItem: String?, includeTop: Boolean = true) =
        flowList {
            apiService.getUserFeed(uid, page, lastItem, if (includeTop) 1 else 0).await()
        }

    suspend fun getAppInfo(id: String) = flowData {
        apiService.getAppInfo(id).await()
    }

    suspend fun getAppDownloadLink(pn: String, aid: String, vc: String) = fire {
        val appResponse = apiServiceNoRedirect.getAppDownloadLink(pn, aid, vc).response()
        Result.success(appResponse.headers()["Location"])
    }

    suspend fun getAppsUpdate(pkgs: String) = flowUpdateList {
        val multipartBody = MultipartBody.Part.createFormData("pkgs", pkgs)
        val responseBody = apiService.getAppsUpdate(multipartBody).await()
        parseAppsUpdate(responseBody.string())
    }

    suspend fun getProfile(uid: String) = fire {
        Result.success(api2Service.getProfile(uid).await())
    }

    internal suspend fun getUserRemarks(
        ownerUid: String,
        accountRevision: Long,
        interactive: Boolean,
    ): Map<String, String> {
        val response = apiService.getUserRemarks(
            ownerUid,
            ExpectedAccountRevision(accountRevision),
            if (interactive) null else SkipCaptcha(),
        ).await(accountRevision)
        if (response.data == null || response.error?.let { it != 0 } == true ||
            response.status?.let { it !in 0..1 } == true
        ) {
            throw ApiFailure(
                ApiFailureKind.BUSINESS,
                response.message.orEmpty(),
                userMessageRes = R.string.user_remark_load_failed.takeIf { response.message.isNullOrBlank() },
            )
        }
        return buildMap {
            for (remark in response.data) {
                if (remark.uid != null && remark.uid != ownerUid) continue
                val target = remark.targetUid?.takeIf(String::isNotBlank) ?: continue
                val name = remark.name?.trim()?.takeIf(String::isNotEmpty) ?: continue
                put(target, name)
            }
        }
    }

    internal suspend fun updateUserRemark(
        ownerUid: String,
        targetUid: String,
        name: String,
        accountRevision: Long,
    ): Map<String, String> {
        val result = apiService.updateUserRemark(targetUid, name, ExpectedAccountRevision(accountRevision))
            .await(accountRevision)
        ApiFailures.fromBody(result)?.let { throw it }
        // 写接口的返回值随版本变化，以当前账号读回的名单确认修改和清除。
        val remarks = getUserRemarks(ownerUid, accountRevision, interactive = true)
        if (remarks[targetUid].orEmpty() != name) {
            throw ApiFailure(
                ApiFailureKind.BUSINESS,
                "Unconfirmed user remark",
                userMessageRes = R.string.user_remark_unconfirmed,
            )
        }
        return remarks
    }

    suspend fun getFollowList(
        url: String,
        uid: String?,
        id: String?,
        showDefault: Int?,
        page: Int,
        lastItem: String?,
    ) = flowList {
        apiService.getFollowList(url, uid, id, showDefault, page, lastItem).await()
    }

    suspend fun postLike(url: String, id: String) = fire {
        Result.success(apiService.postLike(url, id).await())
    }

    suspend fun checkLoginInfo() = fire {
        Result.success(apiService.checkLoginInfo().response())
    }

    suspend fun getLoginParam(url: String) = fire {
        Result.success(accountService.getLoginParam(url).response())
    }

    suspend fun tryLogin(data: HashMap<String, String?>) = fire {
        Result.success(accountService.tryLogin(data).response())
    }

    suspend fun getCaptcha(url: String) = fire {
        Result.success(accountService.getCaptcha(url).response())
    }

    suspend fun getValidateCaptcha(url: String) = fire {
        Result.success(apiService.getValidateCaptcha(url).response())
    }

    suspend fun postReply(data: HashMap<String, String>, id: String, type: String) = fire {
        Result.success(apiService.postReply(data, id, type).await())
    }

    suspend fun getDataList(
        url: String,
        title: String,
        subTitle: String?,
        lastItem: String?,
        page: Int,
        verifyCaptcha: Boolean = true,
        expectedAccountRevision: Long? = null,
    ) = flowList {
        api2Service.getDataList(
            url,
            title,
            subTitle,
            lastItem,
            page,
            skipCaptcha = if (verifyCaptcha) null else com.example.c001apk.compose.logic.network.SkipCaptcha(),
            expectedAccountRevision = expectedAccountRevision?.let {
                com.example.c001apk.compose.logic.network.session.ExpectedAccountRevision(it)
            },
        ).await(expectedAccountRevision)
    }

    suspend fun getEventDetail(id: String) = flow {
        val state =
            try {
                val response = api2Service.getEventDetail(id).await()
                when {
                    !response.message.isNullOrEmpty() ->
                        LoadingState.Error(mapServerMessage(response.message))

                    response.data != null -> LoadingState.Success(response.data)
                    else -> LoadingState.Error(resolveString(R.string.error_load, emptyList()))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LoadingState.Error(mapErrorMessage(e))
            }
        emit(state)
    }
        .flowOn(Dispatchers.IO)

    suspend fun getDyhDetail(dyhId: String, type: String, page: Int, lastItem: String?) = flowList {
        apiService.getDyhDetail(dyhId, type, page, lastItem).await()
    }

    suspend fun getCoolPic(tag: String, type: String, page: Int, lastItem: String?) = flowList {
        apiService.getCoolPic(tag, type, page, lastItem).await()
    }

    suspend fun getMessage(url: String, page: Int, lastItem: String?) = flowList {
        apiService.getMessage(url, page, lastItem).await()
    }

    suspend fun postFollowUnFollow(url: String, uid: String) = fire {
        Result.success(apiService.postFollowUnFollow(url, uid).await())
    }

    suspend fun postCreateFeed(data: HashMap<String, String>) = fire {
        Result.success(apiService.postCreateFeed(data).await())
    }

    internal suspend fun getFeedEditDetail(
        feedId: String,
        accountRevision: Long,
    ) = fire {
        val account = CookieUtil.accountSession
        if (!account.isLogin || account.revision != accountRevision) {
            throw ApiFailure(
                ApiFailureKind.AUTHENTICATION,
                "Account changed",
                userMessageRes = R.string.editor_account_changed_edit,
            )
        }
        val body = apiService
            .getFeedEditDetail(
                id = feedId,
                expectedAccountRevision = ExpectedAccountRevision(accountRevision),
            )
            .await(accountRevision)
        ApiFailures.fromBody(body)?.let { throw it }
        val detail = parseFeedEditDetail(body)
            ?: throw ApiFailure(
                ApiFailureKind.INVALID_RESPONSE,
                "Missing edit detail data",
                userMessageRes = R.string.feed_edit_load_failed,
            )
        Result.success(detail)
    }

    internal suspend fun postChangeFeed(
        data: Map<String, String>,
        accountRevision: Long,
    ) = fire {
        val account = CookieUtil.accountSession
        if (!account.isLogin || account.revision != accountRevision) {
            throw ApiFailure(
                ApiFailureKind.AUTHENTICATION,
                "Account changed",
                userMessageRes = R.string.editor_account_changed_edit,
            )
        }
        val body = apiService
            .postChangeFeed(
                data = data,
                expectedAccountRevision = ExpectedAccountRevision(accountRevision),
            )
            .await(accountRevision)
        val submission = parseChangeFeedResponse(body)
        if (submission is FeedEditSubmission.Failure) {
            ApiFailures.fromBody(body)?.let { throw it }
        }
        Result.success(submission)
    }

    suspend fun postVoteComment(
        voteId: String,
        message: String,
        pictureUrls: String,
        anonymous: Boolean,
        accountRevision: Long,
    ) = fire {
        val account = CookieUtil.accountSession
        if (!account.isLogin || account.revision != accountRevision) {
            throw ApiFailure(ApiFailureKind.AUTHENTICATION, "Account changed", userMessageRes = R.string.vote_account_changed)
        }
        val fields = hashMapOf(
            "id" to "",
            "type" to VOTE_COMMENT_TYPE,
            "fid" to voteId,
            "message" to message,
            "pic" to pictureUrls,
            "status" to "1",
            "is_anonymous" to if (anonymous) "1" else "0",
        )
        Result.success(apiService.postCreateFeed(fields).await())
    }

    suspend fun postRequestValidate(data: HashMap<String, String?>) = fire {
        Result.success(apiService.postRequestValidate(data).await())
    }

    suspend fun postVote(voteId: String, optionIds: List<String>, anonymous: Boolean) = fire {
        val options = optionIds.withIndex().associate { (index, id) -> "select_option[$index]" to id }
        Result.success(apiService.postVote(voteId, options, if (anonymous) 1 else 0).await())
    }

    suspend fun getVoteComments(
        fid: String,
        page: Int,
        firstItem: String?,
        lastItem: String?,
    ) = flowList {
        apiService.getVoteComment(fid, page, firstItem, lastItem).await()
    }

    internal suspend fun getAnswerList(
        id: String,
        sort: AnswerSort,
        page: Int,
        firstItem: String?,
        lastItem: String?,
    ) = flowList {
        apiService.getAnswerList(id, sort.wireValue, page, firstItem, lastItem).await()
    }

    suspend fun setQuestionFollow(
        questionId: String,
        follow: Boolean,
        accountRevision: Long,
    ) = fire {
        val url = if (follow) "/v6/question/follow" else "/v6/question/unFollow"
        val body = apiService.setQuestionFollow(url, questionId, ExpectedAccountRevision(accountRevision))
            .await(accountRevision)
        ApiFailures.fromBody(body)?.let { throw it }
        fun JsonElement?.value(): String? = this?.takeIf { it.isJsonPrimitive }?.asString
        val data = body.get("data")
        val confirmed = data?.takeIf { it.isJsonObject }?.asJsonObject?.get("follow").value()
        val success = when {
            confirmed == "1" || confirmed == "true" -> follow
            confirmed == "0" || confirmed == "false" -> !follow
            data?.isJsonPrimitive == true && data.asJsonPrimitive.isBoolean -> data.asBoolean
            else -> body.get("status").value() == "1" || body.get("code").value() == "200" ||
                body.get("message").value() == (if (follow) "关注成功" else "取消关注成功") ||
                data.value() == "1"
        }
        if (!success) throw ApiFailure(
            ApiFailureKind.INVALID_RESPONSE,
            "Unconfirmed question follow state",
            userMessageRes = R.string.error_follow,
        )
        Result.success(Unit)
    }

    suspend fun postAnswer(
        questionId: String,
        message: String,
        pictureUrls: String,
        accountRevision: Long,
    ) = fire {
        val account = CookieUtil.accountSession
        if (!account.isLogin || account.revision != accountRevision) {
            throw ApiFailure(ApiFailureKind.AUTHENTICATION, "Account changed", userMessageRes = R.string.editor_reopen_question)
        }
        val fields = hashMapOf(
            "id" to "",
            "type" to ANSWER_TYPE,
            "fid" to questionId,
            "message" to message,
            "pic" to pictureUrls,
            "status" to "1",
            "publish_status" to "0",
        )
        Result.success(apiService.postCreateFeed(fields, ExpectedAccountRevision(accountRevision)).await(accountRevision))
    }

    suspend fun getProductList(url: String) = flowList {
        apiService.getProductList(url).await()
    }

    suspend fun getCollectionList(
        url: String,
        uid: String?,
        id: String?,
        showDefault: Int,
        page: Int,
        lastItem: String?,
    ) = fire {
        Result.success(
            apiService.getCollectionList(url, uid, id, showDefault, page, lastItem).await(),
        )
    }

    suspend fun getFeedCollections(feedId: String, page: Int, lastItem: String?) =
        apiService
            .getFeedCollections(feedId = feedId, page = page, lastItem = lastItem)
            .await()
            .requireData()

    suspend fun saveFeedCollections(feedId: String, ids: Set<String>, cancelIds: Set<String>) =
        apiService
            .saveFeedCollections(ids.joinToString(","), cancelIds.joinToString(","), feedId)
            .await()
            .requireData()

    suspend fun createCollection(
        title: String,
        isOpen: Boolean,
    ): AccountCollection {
        val text = "text/plain; charset=utf-8".toMediaType()
        return apiService
            .createCollection(
                title.toRequestBody(text),
                (if (isOpen) "1" else "0").toRequestBody(text),
                "".toRequestBody(text),
                "".toRequestBody(text),
                "".toRequestBody(text),
            )
            .await()
            .requireData()
    }

    suspend fun postDelete(url: String, id: String) = fire {
        Result.success(apiService.postDelete(url, id).await())
    }

    suspend fun postFollow(data: HashMap<String, String>) = fire {
        Result.success(apiService.postFollow(data).await())
    }

    suspend fun getFollow(url: String, tag: String?, id: String?) = fire {
        Result.success(apiService.getFollow(url, tag, id).await())
    }

    suspend fun postOSSUploadPrepare(data: HashMap<String, String>) = fire {
        Result.success(apiService.postOSSUploadPrepare(data).await())
    }

    suspend fun getSearchTag(
        query: String,
        page: Int,
        recentIds: String?,
        firstItem: String?,
        lastItem: String?,
    ) = fire {
        Result.success(apiService.getSearchTag(query, page, recentIds, firstItem, lastItem).await())
    }

    suspend fun loadShareUrl(url: String) = fire {
        Result.success(apiService.loadShareUrl(url).await())
    }

    suspend fun messageOperation(
        url: String,
        ukey: String?,
        uid: String?,
        page: Int?,
        firstItem: String?,
        lastItem: String?,
    ) = flowList {
        apiService.messageOperation(url, ukey, uid, page, firstItem, lastItem).await()
    }

    suspend fun sendMessage(uid: String, message: MultipartBody.Part, pic: MultipartBody.Part) =
        fire {
            val body = apiService.sendMessage(uid, message, pic).await().use { it.string() }
            val root = com.google.gson.JsonParser.parseString(body).asJsonObject
            if (root.get("data")?.isJsonObject == true)
                root.add("data", com.google.gson.JsonArray().apply { add(root.get("data")) })
            Result.success(Gson().fromJson(root, HomeFeedResponse::class.java))
        }

    suspend fun deleteMessage(url: String, ukey: String, id: String?) = fire {
        Result.success(apiService.deleteMessage(url, ukey, id).await())
    }

    suspend fun getImageUrl(id: String) = fire {
        val response = apiServiceNoRedirect.getImageUrl(id).response()
        val location = response.headers()["Location"]
        Result.success(
            location?.takeIf {
                runCatching { it.toHttpUrl().scheme in listOf("http", "https") }.getOrDefault(false)
            },
        )
    }

    suspend fun checkCount() = fire {
        Result.success(apiService.checkCount().await())
    }

    suspend fun postDelete(url: String, data: Map<String, String>?) = fire {
        Result.success(apiService.postDelete(url, data).await())
    }

    suspend fun postReplyTop(feedId: String, replyId: String?) = fire {
        val normalizedReplyId = replyId?.takeIf(String::isNotBlank)
        val url = if (normalizedReplyId != null) "/v6/feed/addReplyTopToFeed" else "/v6/feed/cancelReplyTopFromFeed"
        val fields = buildMap {
            if (normalizedReplyId != null) put("replyId", normalizedReplyId)
            put("feedId", feedId)
        }
        val raw = apiService.postReplyTop(url, fields).await().use { it.string() }
        val element = runCatching { com.google.gson.JsonParser.parseString(raw) }.getOrNull()
        val root = element?.takeIf { it.isJsonObject }?.asJsonObject
            ?: throw ApiFailure(
                ApiFailureKind.INVALID_RESPONSE,
                "Invalid reply top response",
                userMessageRes = R.string.api_invalid_response,
            )
        ApiFailures.fromBody(root)?.let { throw it }
        val dataNode = root.get("data")?.takeUnless { it.isJsonNull }
        val dataBoolean = dataNode?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean
        if (dataBoolean == false) {
            throw ApiFailure(
                ApiFailureKind.INVALID_RESPONSE,
                "Rejected reply top response",
                userMessageRes = R.string.api_invalid_response,
            )
        }
        val statusCode = root.get("status")?.takeIf { it.isJsonPrimitive }?.asString?.toIntOrNull()
        val responseCode = root.get("code")?.takeIf { it.isJsonPrimitive }?.asString?.toIntOrNull()
        val dataText = dataNode
            ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
            ?.asString
            ?.trim()
            ?.takeIf(String::isNotEmpty)
        if (dataText != null && REPLY_TOP_FAILURE_REGEX.containsMatchIn(dataText)) {
            throw ApiFailure(
                ApiFailureKind.BUSINESS,
                mapServerMessage(dataText),
            )
        }
        val hasSuccessData = dataBoolean == true || (
            dataText != null &&
                !dataText.equals("false", ignoreCase = true) &&
                dataText != "0"
            )
        val hasSuccessStatus = statusCode == 1 || responseCode == 200 ||
            ((statusCode == 0 || responseCode == 0) && hasSuccessData)
        if (!hasSuccessData && !hasSuccessStatus) {
            throw ApiFailure(
                ApiFailureKind.INVALID_RESPONSE,
                "Missing reply top success indicator",
                userMessageRes = R.string.api_invalid_response,
            )
        }
        Result.success(Unit)
    }

    private suspend fun <T> Call<T>.await(expectedAccountRevision: Long? = null): T {
        val revision = expectedAccountRevision ?: CookieUtil.accountSession.revision
        if (revision != CookieUtil.accountSession.revision) {
            throw CancellationException("账号已切换")
        }
        return suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { cancel() }
            if (revision != CookieUtil.accountSession.revision) {
                continuation.cancel(CancellationException("账号已切换"))
                return@suspendCancellableCoroutine
            }
            enqueue(
                object : Callback<T> {
                    override fun onResponse(call: Call<T>, response: Response<T>) {
                        if (!continuation.isActive) {
                            (response.body() as? okhttp3.ResponseBody)?.close()
                            return
                        }
                        if (revision != CookieUtil.accountSession.revision) {
                            (response.body() as? okhttp3.ResponseBody)?.close()
                            continuation.cancel(CancellationException("账号已切换"))
                            return
                        }
                        val body = response.body()
                        if (body != null) continuation.resume(body)
                        else
                            continuation.resumeWithException(
                                RuntimeException("response body is null"),
                            )
                    }

                    override fun onFailure(call: Call<T>, t: Throwable) {
                        if (continuation.isActive) continuation.resumeWithException(t)
                    }
                },
            )
        }
    }

    private suspend fun <T> Call<T>.response(): Response<T> {
        val revision = CookieUtil.accountSession.revision
        return suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { cancel() }
            enqueue(
                object : Callback<T> {
                    override fun onResponse(call: Call<T>, response: Response<T>) {
                        if (!continuation.isActive) {
                            (response.body() as? okhttp3.ResponseBody)?.close()
                            return
                        }
                        if (revision != CookieUtil.accountSession.revision) {
                            (response.body() as? okhttp3.ResponseBody)?.close()
                            continuation.cancel(CancellationException("账号已切换"))
                            return
                        }
                        continuation.resume(response)
                    }

                    override fun onFailure(call: Call<T>, t: Throwable) {
                        if (continuation.isActive) continuation.resumeWithException(t)
                    }
                },
            )
        }
    }

    private fun <T> fire(block: suspend () -> Result<T>) = flow {
        val result =
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        emit(result)
    }
        .flowOn(Dispatchers.IO)

    private fun flowList(block: suspend () -> HomeFeedResponse) = flow {
        val result =
            try {
                val response = block()
                if (!response.message.isNullOrEmpty()) {
                    LoadingState.Error(mapServerMessage(response.message))
                } else if (!response.data.isNullOrEmpty()) {
                    LoadingState.Success(response.data)
                } else if (response.data?.isEmpty() == true) {
                    LoadingState.Empty
                } else {
                    LoadingState.Error(resolveString(R.string.error_load, emptyList()))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LoadingState.Error(mapErrorMessage(e))
            }
        emit(result)
    }
        .flowOn(Dispatchers.IO)

    private fun flowUpdateList(block: suspend () -> List<HomeFeedResponse.Data>) = flow {
        val result =
            try {
                val response = block()
                if (response.isNotEmpty()) {
                    LoadingState.Success(response)
                } else {
                    LoadingState.Empty
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LoadingState.Error(mapErrorMessage(e))
            }
        emit(result)
    }
        .flowOn(Dispatchers.IO)

    private fun parseAppsUpdate(raw: String): List<HomeFeedResponse.Data> {
        val payload = raw.trim()
        if (payload.isEmpty()) return emptyList()
        val gson = Gson()
        val listType = object : TypeToken<List<HomeFeedResponse.Data>>() {}.type
        return if (payload.startsWith("[")) {
            gson.fromJson(payload, listType) ?: emptyList()
        } else {
            val rootType = object : TypeToken<HomeFeedResponse>() {}.type
            val response: HomeFeedResponse? = gson.fromJson(payload, rootType)
            response?.data ?: emptyList()
        }
    }

    private fun flowData(block: suspend () -> FeedContentResponse) = flow {
        val result =
            try {
                val response = block()
                if (!response.message.isNullOrEmpty()) {
                    LoadingState.Error(mapServerMessage(response.message))
                } else if (response.data != null) {
                    LoadingState.Success(response.data, isPublic = response.isPublic)
                } else {
                    LoadingState.Error(resolveString(R.string.error_load, emptyList()))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LoadingState.Error(mapErrorMessage(e))
            }
        emit(result)
    }
        .flowOn(Dispatchers.IO)

    private fun mapServerMessage(message: String?): String {
        val normalized = message?.trim().orEmpty()
        if (normalized.equals("timeout", ignoreCase = true)) {
            return resolveString(R.string.api_timeout, emptyList())
        }
        return normalized.ifEmpty { resolveString(R.string.error_load, emptyList()) }
    }

    private fun mapErrorMessage(e: Exception): String =
        com.example.c001apk.compose.logic.network.ApiFailures.safeMessage(e, resolveString)

    private companion object {
        val REPLY_TOP_FAILURE_REGEX =
            Regex("失败|无权|错误|异常|禁止|error|fail|denied|invalid", RegexOption.IGNORE_CASE)
    }
}
