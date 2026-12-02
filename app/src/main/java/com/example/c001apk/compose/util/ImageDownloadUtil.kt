package com.example.c001apk.compose.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.os.Build.VERSION.SDK_INT
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.c001apk.compose.R
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** Created by bggRGjQaUbCoE on 2024/6/7 */
object ImageDownloadUtil {

    private val downloadClient =
        OkHttpClient.Builder()
            .addNetworkInterceptor(AddCookiesInterceptor)
            .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .build()

    suspend fun saveMotionPhoto(
        context: Context,
        source: File,
        fileName: String,
    ): Boolean =
        withContext(Dispatchers.IO) {
            if (!source.isFile || !GalleryPermission.granted(context)) return@withContext false
            saveJpeg(context, fileName, isShare = false) { output ->
                source.inputStream().use { it.copyTo(output) }
            }
        }

    suspend fun downloadImage(
        context: Context,
        imageUrl: String,
        fileName: String,
        isEnd: Boolean,
        isShare: Boolean = false,
        userAgent: String?,
    ) {
        if (!isShare && !GalleryPermission.granted(context)) {
            withContext(Dispatchers.Main) { context.makeToast(context.getString(R.string.image_storage_permission)) }
            return
        }
        if (isGifRequest(imageUrl, fileName)) {
            CoroutineScope(Dispatchers.IO).launch {
                val (bytes, mimeType) = downloadBytes(imageUrl, userAgent)
                val result =
                    if (bytes != null) {
                        if (isShare || SDK_INT < 29) {
                            saveLegacyImage(context, fileName, isShare, "image/gif") { it.write(bytes) }
                        } else {
                            saveMediaStoreImage(context, fileName, mimeType ?: "image/gif") { output ->
                                output.write(bytes)
                            }
                        }
                    } else {
                        false
                    }
                reportImageSave(context, fileName, isShare, isEnd, result)
            }
            return
        }

        val imageLoader = context.imageLoader

        val request =
            ImageRequest.Builder(context)
                .setParameter(ORIGINAL_IMAGE_EXPORT, true)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .data(imageUrl)
                .addHeader("User-Agent", userAgent ?: "")
                .target(
                    onSuccess = { drawable ->
                        CoroutineScope(Dispatchers.IO).launch {
                            val result = saveJpeg(context, fileName, isShare) { output ->
                                check(drawable.toBitmap().compress(Bitmap.CompressFormat.JPEG, 100, output))
                            }
                            reportImageSave(context, fileName, isShare, isEnd, result)
                        }
                    },
                    onError = {
                        Toast.makeText(context, R.string.image_save_failed, Toast.LENGTH_SHORT).show()
                    },
                )
                .build()

        imageLoader.enqueue(request)
    }

    private suspend fun reportImageSave(
        context: Context,
        fileName: String,
        isShare: Boolean,
        isEnd: Boolean,
        saved: Boolean,
    ) {
        withContext(Dispatchers.Main) {
            when {
                !saved -> context.makeToast(context.getString(R.string.image_save_failed))
                isShare -> ImageShowUtil.shareImage(context, File(context.externalCacheDir, "imageShare/$fileName"), null)
                isEnd -> context.makeToast(context.getString(R.string.image_saved))
            }
        }
    }

    @RequiresApi(29)
    private fun saveMediaStoreImage(
        context: Context,
        fileName: String,
        mimeType: String,
        write: (OutputStream) -> Unit,
    ): Boolean {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.DESCRIPTION, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                Environment.DIRECTORY_PICTURES + "/${context.getString(R.string.app_name)}/",
            )
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        return try {
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            var published = false
            try {
                checkNotNull(resolver.openOutputStream(uri, "w")).use(write)
                published = resolver.update(
                    uri,
                    ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                    null,
                    null,
                ) == 1
                published
            } finally {
                if (!published) resolver.delete(uri, null, null)
            }
        } catch (error: Exception) {
            error.printStackTrace()
            false
        }
    }

    private fun saveJpeg(
        context: Context,
        fileName: String,
        isShare: Boolean,
        write: (OutputStream) -> Unit,
    ): Boolean =
        if (SDK_INT >= 29 && !isShare) saveMediaStoreImage(context, fileName, "image/jpeg", write)
        else saveLegacyImage(context, fileName, isShare, "image/jpeg", write)

    private fun saveLegacyImage(
        context: Context,
        fileName: String,
        isShare: Boolean,
        mimeType: String,
        write: (OutputStream) -> Unit,
    ): Boolean {
        if (!isShare && !GalleryPermission.granted(context)) return false
        val directory =
            if (isShare) File(context.externalCacheDir, "imageShare")
            else
                File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    context.getString(R.string.app_name),
                )
        return try {
            check(directory.isDirectory || directory.mkdirs())
            val destination = File(directory, File(fileName).name)
            FileOutputStream(destination).use(write)
            if (!isShare)
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(destination.absolutePath),
                    arrayOf(mimeType),
                    null,
                )
            true
        } catch (error: Exception) {
            error.printStackTrace()
            false
        }
    }

    private fun isGifRequest(imageUrl: String, fileName: String): Boolean {
        val cleanUrl = imageUrl.substringBefore('?').substringBefore('#')
        val cleanName = fileName.substringBefore('?').substringBefore('#')
        return cleanUrl.endsWith(".gif", ignoreCase = true) ||
            cleanName.endsWith(".gif", ignoreCase = true)
    }

    private suspend fun downloadBytes(
        imageUrl: String,
        userAgent: String?,
    ): Pair<ByteArray?, String?> {
        return withContext(Dispatchers.IO) {
            try {
                val client = downloadClient
                val request =
                    Request.Builder().url(imageUrl).header("User-Agent", userAgent ?: "").build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext null to null
                    }
                    val body = response.body ?: return@withContext null to null
                    require(body.contentLength() <= 64 * 1024 * 1024)
                    val bytes = body.byteStream().readAtMost(64 * 1024 * 1024 + 1)
                    require(bytes.size <= 64 * 1024 * 1024)
                    val contentType = response.header("Content-Type")
                    bytes to contentType
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null to null
            }
        }
    }
}
