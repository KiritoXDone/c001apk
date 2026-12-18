package com.example.c001apk.compose.ui.chat

import android.content.Context
import android.net.Uri
import com.alibaba.sdk.android.oss.*
import com.alibaba.sdk.android.oss.callback.OSSCompletedCallback
import com.alibaba.sdk.android.oss.common.auth.OSSStsTokenCredentialProvider
import com.alibaba.sdk.android.oss.model.*
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.OSSUploadPrepareModel
import com.example.c001apk.compose.logic.network.ApiFailure
import com.example.c001apk.compose.logic.network.ApiFailureKind
import com.example.c001apk.compose.logic.repository.NetworkRepo
import com.example.c001apk.compose.util.OSSUtil
import com.example.c001apk.compose.util.OSSUtil.toHex
import com.example.c001apk.compose.util.UploadImageConverter
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class ChatImageUploader
@Inject
constructor(@ApplicationContext private val context: Context, private val network: NetworkRepo) {
    suspend fun upload(uri: Uri, uid: String, active: () -> Boolean): String =
        withContext(Dispatchers.IO) {
            val tempFiles = mutableListOf<File>()
            try {
                // 单次受限快照，确保校验、摘要和实际上传始终对应同一份不可变内容。
                val preparedImage = prepareUpload(uri, tempFiles::add)
                require(active()) { "Account changed" }
                val name = "${java.util.UUID.randomUUID()}.${preparedImage.mime.substringAfter('/')}"
                val response =
                    network
                        .postOSSUploadPrepare(
                            hashMapOf(
                                "uploadBucket" to "message",
                                "uploadDir" to "message",
                                "is_anonymous" to "0",
                                "toUid" to uid,
                                "uploadFileList" to
                                    Gson()
                                        .toJson(
                                            listOf(
                                                OSSUploadPrepareModel(
                                                    name,
                                                    "${preparedImage.width}x${preparedImage.height}",
                                                    preparedImage.md5Hex,
                                                ),
                                            ),
                                        ),
                            ),
                        )
                        .first()
                        .getOrThrow()
                val prepared = response.data ?: error("Image upload preparation failed")
                val info = prepared.uploadPrepareInfo
                val path = prepared.fileInfo.firstOrNull()?.uploadFileName ?: error("Upload configuration is incomplete")
                require(path.startsWith("message/") && active()) { "Upload configuration expired" }
                require(
                    listOf(info.accessKeyId, info.accessKeySecret, info.securityToken, info.bucket)
                        .all { it.isNotBlank() },
                )
                val endpoint =
                    "https://" + info.endPoint.removePrefix("https://").removePrefix("http://")
                val client =
                    OSSClient(
                        context,
                        endpoint,
                        OSSStsTokenCredentialProvider(
                            info.accessKeyId,
                            info.accessKeySecret,
                            info.securityToken,
                        ),
                        ClientConfiguration().apply {
                            connectionTimeout = 15000
                            socketTimeout = 60000
                            maxErrorRetry = 0
                        },
                    )
                val request =
                    PutObjectRequest(info.bucket, path, preparedImage.file.absolutePath).apply {
                        metadata = ObjectMetadata().apply { contentType = preparedImage.mime }
                    }
                suspendCancellableCoroutine<Unit> { continuation ->
                    val task =
                        client.asyncPutObject(
                            request,
                            object : OSSCompletedCallback<PutObjectRequest, PutObjectResult> {
                                override fun onSuccess(
                                    request: PutObjectRequest?,
                                    result: PutObjectResult?,
                                ) {
                                    if (continuation.isActive) continuation.resume(Unit)
                                }

                                override fun onFailure(
                                    request: PutObjectRequest?,
                                    clientException: ClientException?,
                                    serviceException: ServiceException?,
                                ) {
                                    if (continuation.isActive)
                                        continuation.resumeWithException(
                                            ApiFailure(
                                                ApiFailureKind.BUSINESS,
                                                "Image upload failed",
                                                userMessageRes = R.string.image_upload_failed,
                                            ),
                                        )
                                }
                            },
                        )
                    continuation.invokeOnCancellation { task.cancel() }
                }
                require(active()) { "Account changed" }
                "/$path"
            } finally {
                tempFiles.forEach(File::delete)
            }
        }

    private data class PreparedChatImage(
        val file: File,
        val width: Int,
        val height: Int,
        val mime: String,
        val md5Hex: String,
    )

    private suspend fun prepareUpload(uri: Uri, trackTempFile: (File) -> Unit): PreparedChatImage {
        val outputAnchor = UploadImageConverter.createTempJpegFile(context)
        val snapshotFile = File(outputAnchor.parentFile, "${outputAnchor.nameWithoutExtension}.src")
        trackTempFile(snapshotFile)
        val withinLimit = try {
            UploadImageConverter.copyUriBounded(
                context.contentResolver,
                uri,
                snapshotFile,
                MAX_UPLOAD_BYTES.toLong(),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            throw ApiFailure(ApiFailureKind.BUSINESS, "Image cannot be read", userMessageRes = R.string.image_unreadable)
        } catch (_: SecurityException) {
            throw ApiFailure(ApiFailureKind.BUSINESS, "Image cannot be read", userMessageRes = R.string.image_unreadable)
        }
        if (!withinLimit) {
            throw ApiFailure(ApiFailureKind.BUSINESS, "Image exceeds 20 MiB", userMessageRes = R.string.image_too_large)
        }
        currentCoroutineContext().ensureActive()

        val isHeifHeader = try {
            UploadImageConverter.isHeifFile(snapshotFile)
        } catch (_: IOException) {
            throw ApiFailure(ApiFailureKind.BUSINESS, "Image cannot be read", userMessageRes = R.string.image_unreadable)
        }
        if (isHeifHeader) {
            return convertSnapshotToJpeg(snapshotFile, outputAnchor, trackTempFile)
        }

        val (dimensions, digest) = try {
            OSSUtil.getImageDimensionsAndMD5(snapshotFile)
        } catch (_: IOException) {
            throw ApiFailure(ApiFailureKind.BUSINESS, "Image cannot be read", userMessageRes = R.string.image_unreadable)
        }
        val (width, height, mime) = dimensions
            ?: throw ApiFailure(ApiFailureKind.BUSINESS, "Image cannot be decoded", userMessageRes = R.string.image_undecodable)
        if (UploadImageConverter.isHeifMime(mime)) {
            return convertSnapshotToJpeg(snapshotFile, outputAnchor, trackTempFile)
        }
        validateDimensions(width, height)
        if (mime !in SUPPORTED_DIRECT_MIMES) {
            throw ApiFailure(ApiFailureKind.BUSINESS, "Unsupported image format", userMessageRes = R.string.image_unsupported_format)
        }
        return PreparedChatImage(
            file = snapshotFile,
            width = width,
            height = height,
            mime = mime,
            md5Hex = digest?.toHex() ?: error("Image checksum is missing"),
        )
    }

    private suspend fun convertSnapshotToJpeg(
        snapshotFile: File,
        outputFile: File,
        trackTempFile: (File) -> Unit,
    ): PreparedChatImage {
        trackTempFile(outputFile)
        val converted = try {
            UploadImageConverter.convertFileToJpeg(snapshotFile, outputFile)
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            throw ApiFailure(ApiFailureKind.BUSINESS, "Image cannot be decoded", userMessageRes = R.string.image_undecodable)
        }
        if (outputFile.length() > MAX_UPLOAD_BYTES) {
            throw ApiFailure(ApiFailureKind.BUSINESS, "Image exceeds 20 MiB", userMessageRes = R.string.image_too_large)
        }
        validateDimensions(converted.width, converted.height)
        return PreparedChatImage(
            file = outputFile,
            width = converted.width,
            height = converted.height,
            mime = "image/jpeg",
            md5Hex = converted.md5.toHex(),
        )
    }

    private fun validateDimensions(width: Int, height: Int) {
        if (width <= 0 || height <= 0 || width.toLong() * height > MAX_IMAGE_PIXELS) {
            throw ApiFailure(ApiFailureKind.BUSINESS, "Invalid image dimensions", userMessageRes = R.string.image_invalid_dimensions)
        }
    }

    private companion object {
        const val MAX_UPLOAD_BYTES = 20 * 1024 * 1024
        const val MAX_IMAGE_PIXELS = 32_000_000L
        val SUPPORTED_DIRECT_MIMES = setOf("image/jpeg", "image/png", "image/gif", "image/webp")
    }
}
