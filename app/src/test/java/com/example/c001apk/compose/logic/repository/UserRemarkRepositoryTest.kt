package com.example.c001apk.compose.logic.repository

import com.example.c001apk.compose.logic.datastore.UserPreferencesCompat
import com.example.c001apk.compose.logic.network.ApiFailure
import com.example.c001apk.compose.logic.network.ApiFailureKind
import com.example.c001apk.compose.logic.network.ApiService
import com.example.c001apk.compose.logic.network.SkipCaptcha
import com.example.c001apk.compose.logic.network.session.ExpectedAccountRevision
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.util.CookieUtil
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class UserRemarkRepositoryTest {
    private val revision = CookieUtil.accountSession.revision
    private val requests = CopyOnWriteArrayList<Request>()
    private var list = """{"data":[{"uid":11,"remark_uid":22,"remark_name":"旧备注"}]}"""
    private var saved = """{"status":1}"""
    private val api = Retrofit.Builder()
        .baseUrl("https://api.coolapk.com/")
        .client(OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            requests.add(request)
            val result = when (request.url.encodedPath) {
                "/v6/user/remarkList" -> list
                "/v6/user/updateRemark" -> saved
                else -> error("Unexpected endpoint")
            }
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body(result.toResponseBody("application/json".toMediaType()))
                .build()
        }.build())
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ApiService::class.java)
    private val network = NetworkRepo(api, api, api, api) { id, _ -> "message:$id" }
    private val repository = UserRemarkRepository(network)

    @Test
    fun screensOnlySeeRemarksFromTheCurrentSignedInSession() {
        val preferences = UserPreferencesCompat.default().copy(isLogin = true, uid = "11", accountRevision = 8)
        val names = mapOf("22" to "同学")
        val remarks = UserRemarks(8, "11", LoadingState.Success(names))
        assertEquals(names, remarks.forAccount(preferences)?.names)
        assertNull(remarks.forAccount(preferences.copy(uid = "33")))
        assertNull(remarks.forAccount(preferences.copy(accountRevision = 9)))
        assertNull(remarks.forAccount(preferences.copy(isLogin = false)))
    }

    @Test
    fun readsTheOwnersListAndIndexesOnlyNamedTargetsForThatAccount() = runBlocking {
        list = """{"data":[
            {"uid":"11","remark_uid":"22","remark_name":"旧备注"},
            {"uid":11,"remarkUid":33,"remarkName":" 新备注 "},
            {"uid":"44","remark_uid":55,"remark_name":"其他账号"},
            {"uid":"11","remark_uid":66,"remark_name":" "},
            {"uid":"11","remark_name":"未知用户"}
        ]}"""
        repository.switchAccount("11", revision)
        val request = requests.single()
        assertEquals("GET", request.method)
        assertEquals("11", request.url.queryParameter("uid"))
        assertNotNull(request.tag(SkipCaptcha::class.java))
        assertEquals(revision, request.tag(ExpectedAccountRevision::class.java)?.revision)
        assertEquals(mapOf("22" to "旧备注", "33" to "新备注"), repository.remarks.value?.names)
    }

    @Test
    fun updateAndClearPostTheTargetAndReadBackFromTheOwner() = runBlocking {
        repository.switchAccount("11", revision)
        for (name in listOf("阿猫 + & 月", "")) {
            list = if (name.isEmpty()) """{"data":[]}"""
            else """{"data":[{"uid":11,"remark_uid":22,"remark_name":"$name"}]}"""
            repository.save(revision, "22", name)
            val write = requests[requests.lastIndex - 1]
            assertEquals("POST", write.method)
            assertEquals("/v6/user/updateRemark", write.url.encodedPath)
            assertNull(write.url.query)
            val body = write.body as FormBody
            assertEquals(mapOf("uid" to "22", "name" to name), (0 until body.size).associate { body.name(it) to body.value(it) })
            assertEquals(revision, write.tag(ExpectedAccountRevision::class.java)?.revision)
            assertEquals("11", requests.last().url.queryParameter("uid"))
            assertNull(requests.last().tag(SkipCaptcha::class.java))
            assertEquals(name.takeIf(String::isNotEmpty), repository.remarks.value?.names?.get("22"))
        }
    }

    @Test
    fun rejectedAndUnconfirmedWritesKeepTheOldName() {
        runBlocking { repository.switchAccount("11", revision) }
        saved = """{"status":-1,"message":"备注名重复"}"""
        val failure = assertThrows(ApiFailure::class.java) {
            runBlocking { repository.save(revision, "22", "新备注") }
        }
        assertEquals(ApiFailureKind.BUSINESS, failure.kind)
        assertEquals(2, requests.size)
        saved = """{"status":1}"""
        assertThrows(ApiFailure::class.java) {
            runBlocking { repository.save(revision, "22", "新备注") }
        }
        assertEquals("旧备注", repository.remarks.value?.names?.get("22"))
    }

    @Test
    fun failedLoadIsRetryableAndNeverTreatedAsAnEmptyList() = runBlocking {
        list = """{"status":-1,"message":"无法读取"}"""
        repository.switchAccount("11", revision)
        assertEquals(LoadingState.Error("无法读取"), repository.remarks.value?.state)
        list = """{"data":[]}"""
        repository.load(revision)
        assertTrue(repository.remarks.value?.state is LoadingState.Success)
        assertNull(requests.last().tag(SkipCaptcha::class.java))
    }

    @Test
    fun signedOutOrStaleEditorCannotChangeAnotherAccountsRemarks() {
        runBlocking {
            repository.switchAccount("11", revision)
            repository.switchAccount(null, revision + 1)
        }
        assertNull(repository.remarks.value)
        assertThrows(CancellationException::class.java) {
            runBlocking { repository.save(revision, "22", "迟到") }
        }
        assertThrows(CancellationException::class.java) {
            runBlocking { network.getUserRemarks("11", revision + 1, interactive = true) }
        }
        assertEquals(1, requests.size)
    }
}
