package com.example.c001apk.compose.util

import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Request

/** The same boundary is checked on every redirect hop, before bytes leave the client. */
object CoolapkRequestPolicy {
    // Public media needs a non-empty UA. Never reuse the API UA containing device information.
    const val PUBLIC_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    private val API_HOSTS = setOf("api.coolapk.com", "api2.coolapk.com")
    private val PUBLIC_FEED_PATH_REGEX = Regex("^/feed/[0-9]+$")

    fun publicRequest(request: Request): Request =
        withoutPrivateHeaders(request).header("User-Agent", PUBLIC_USER_AGENT).build()

    fun isApi(url: HttpUrl) =
        url.isHttps && url.port == 443 && url.host in API_HOSTS

    fun isAccount(url: HttpUrl) =
        url.isHttps && url.port == 443 && url.host == "account.coolapk.com"

    fun isPublicFeed(request: Request) =
        request.method == "GET" &&
            request.url.isHttps &&
            request.url.port == 443 &&
            request.url.host == "www.coolapk.com" &&
            PUBLIC_FEED_PATH_REGEX.matches(request.url.encodedPath)

    fun withoutPrivateHeaders(request: Request): Request.Builder {
        val builder = request.newBuilder()
        val headers = request.headers
        for (i in 0 until headers.size) {
            val original = headers.name(i)
            val name = original.lowercase()
            if (
                name == "cookie" ||
                    name == "authorization" ||
                    name == "user-agent" ||
                    name == "x-requested-with" ||
                    name.startsWith("x-app-") ||
                    name.startsWith("x-sdk-") ||
                    name == "x-api-version" ||
                    name == "x-dark-mode"
            ) {
                builder.removeHeader(original)
            }
        }
        return builder
    }

    val accountBoundary = Interceptor { chain ->
        val request = chain.request()
        chain.proceed(
            if (isAccount(request.url)) request else publicRequest(request),
        )
    }
}
