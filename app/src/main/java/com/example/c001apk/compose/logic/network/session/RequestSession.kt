package com.example.c001apk.compose.logic.network.session

import com.example.c001apk.compose.util.CookieUtil
import java.io.IOException
import okhttp3.Interceptor

class ExpectedAccountRevision(val revision: Long)

class RequestSession(val accountRevision: Long, val device: String) {
    fun isCurrent() =
        accountRevision == CookieUtil.accountSession.revision && device == CookieUtil.xAppDevice

    override fun toString() = "RequestSession(identity=redacted)"

    companion object {
        val capture = Interceptor { chain ->
            val request = chain.request()
            val expectedRevision = request.tag(ExpectedAccountRevision::class.java)?.revision
            if (expectedRevision != null && expectedRevision != CookieUtil.accountSession.revision) {
                throw IOException("账号已切换")
            }
            val session = RequestSession(
                expectedRevision ?: CookieUtil.accountSession.revision,
                CookieUtil.xAppDevice,
            )
            val response =
                chain.proceed(
                    request.newBuilder().tag(RequestSession::class.java, session).build(),
                )
            if (!session.isCurrent()) {
                response.close()
                throw IOException("账号或设备已变化，请重新加载")
            }
            response
        }
    }
}

class AcceptedApiSession(val hash: String?)
