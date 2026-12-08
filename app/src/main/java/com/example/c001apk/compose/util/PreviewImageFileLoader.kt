package com.example.c001apk.compose.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import com.example.c001apk.imageviewer.ImageFileLoader
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

class PreviewImageFileLoader(context: Context) : ImageFileLoader {

    private val appContext = context.applicationContext
    private val client by lazy {
        OkHttpClient.Builder().addNetworkInterceptor(AddCookiesInterceptor).build()
    }

    private val callMap = ConcurrentHashMap<Int, MutableSet<Call>>()
    private val cacheDir by lazy { File(appContext.cacheDir, "mojito") }

    override fun loadImage(
        requestId: Int,
        uri: Uri,
        onlyRetrieveFromCache: Boolean,
        callback: ImageFileLoader.Callback,
    ) {
        val scheme = uri.scheme?.lowercase()
        val isNetwork = scheme == "http" || scheme == "https"
        val cacheFile = resolveCacheFile(uri)
        callback.onStart()

        if (!isNetwork) {
            val localFile = if (scheme == "file") File(uri.path ?: "") else cacheFile
            if (localFile.exists()) {
                callback.onSuccess(localFile)
            } else {
                callback.onFail(IOException("file not found"))
            }
            return
        }

        if (onlyRetrieveFromCache) {
            if (cacheFile.isFile && cacheFile.length() > 0) {
                callback.onSuccess(cacheFile)
            } else {
                callback.onFail(IOException("cache miss"))
            }
            return
        }

        if (cacheFile.exists()) {
            if (cacheFile.length() > 0) {
                callback.onSuccess(cacheFile)
                return
            } else {
                cacheFile.delete()
            }
        }

        val url = uri.toString().toHttpUrlOrNull()
        if (url == null) {
            callback.onFail(IOException("invalid image URL"))
            return
        }
        val request = Request.Builder().url(url).build()
        val call = client.newCall(request)
        callMap.compute(requestId) { _, calls ->
            (calls ?: mutableSetOf()).apply { add(call) }
        }
        // 使用 OkHttp 调度线程池执行异步下载，避免快速滑动图集时反复创建原生线程。
        call.enqueue(
            object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    removeCall(requestId, call)
                    callback.onFail(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    try {
                        response.use { res ->
                            if (!res.isSuccessful) {
                                throw IOException("http ${res.code}")
                            }
                            val body = res.body ?: throw IOException("empty body")
                            body.byteStream().use { input ->
                                writeImageCache(
                                    cacheFile,
                                    input,
                                    body.contentLength(),
                                    call::isCanceled,
                                    callback::onProgress,
                                )
                            }
                            callback.onSuccess(cacheFile)
                        }
                    } catch (e: Exception) {
                        if (e !is IOException && e.cause is IOException) {
                            callback.onFail(e.cause as IOException)
                        } else {
                            callback.onFail(e)
                        }
                    } finally {
                        removeCall(requestId, call)
                    }
                }
            },
        )
    }

    private fun removeCall(requestId: Int, call: Call) {
        callMap.computeIfPresent(requestId) { _, calls ->
            calls.remove(call)
            calls.takeIf { it.isNotEmpty() }
        }
    }

    override fun cancel(requestId: Int) {
        callMap.remove(requestId)?.forEach { it.cancel() }
    }

    private fun resolveCacheFile(uri: Uri): File {
        val url = uri.toString()
        val extension =
            uri.lastPathSegment
                ?.substringBefore('?')
                ?.substringBefore('#')
                ?.substringAfterLast('.', "")
                ?.ifBlank { "img" } ?: "img"
        val name = md5(url)
        return File(cacheDir, "$name.$extension")
    }

    private fun md5(value: String): String {
        val bytes = MessageDigest.getInstance("MD5").digest(value.toByteArray())
        val chars = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val b = bytes[i].toInt() and 0xFF
            chars[i * 2] = HEX_CHARS[b ushr 4]
            chars[i * 2 + 1] = HEX_CHARS[b and 0x0F]
        }
        return String(chars)
    }

    private companion object {
        val HEX_CHARS = "0123456789abcdef".toCharArray()
    }
}
