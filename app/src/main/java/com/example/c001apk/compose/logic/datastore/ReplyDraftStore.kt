package com.example.c001apk.compose.logic.datastore

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.c001apk.compose.logic.model.OSSUploadPrepareModel
import com.example.c001apk.compose.util.OSSUtil.getImageDimensionsAndMD5
import com.example.c001apk.compose.util.OSSUtil.toHex
import com.example.c001apk.compose.util.UploadImageConverter
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
internal data class ReplyEditorDraft(
    val text: String,
    val checked: Boolean,
    val images: List<ReplyDraftImage>,
)

@Serializable
internal data class ReplyDraftImage(
    val fileName: String,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val checksum: String,
) {
    fun checksumBytes(): ByteArray = Base64.decode(checksum, Base64.NO_WRAP)

    fun toUploadModel() =
        OSSUploadPrepareModel(
            name = "${fileName.replace("-", "")}.${mimeType.removePrefix("image/")}",
            resolution = "${width}x$height",
            md5 = checksumBytes().toHex(),
        )
}

internal class ReplyDraftStore(context: Context) {
    private val app = context.applicationContext
    private val preferences = app.getSharedPreferences("reply_drafts", Context.MODE_PRIVATE)
    private val imageDirectory = File(app.filesDir, "reply_draft_images")

    fun key(accountId: String, target: List<String>): String =
        MessageDigest.getInstance("SHA-256")
            .digest(Json.encodeToString(listOf(accountId) + target).toByteArray())
            .toHex()

    fun load(key: String): ReplyEditorDraft? =
        read(key)?.let { draft ->
            draft.copy(images = draft.images.filter { File(imageDirectory, it.fileName).isFile })
        }

    fun save(key: String, draft: ReplyEditorDraft?) {
        val previous = read(key)
        if (draft == previous) return
        with(preferences.edit()) {
            if (draft == null) remove(key) else putString(key, Json.encodeToString(draft))
            apply()
        }
        val retainedNames = draft?.images.orEmpty().mapTo(hashSetOf()) { it.fileName }
        deleteImages(previous?.images.orEmpty().filter { it.fileName !in retainedNames })
    }

    fun imageUri(image: ReplyDraftImage): Uri = imageUri(File(imageDirectory, image.fileName))

    private fun imageUri(file: File): Uri =
        FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)

    suspend fun importImage(source: Uri): ReplyDraftImage {
        val file = File(imageDirectory, UUID.randomUUID().toString())
        var imported = false
        try {
            val image = withContext(Dispatchers.IO) {
                imageDirectory.mkdirs()
                val resolver = app.contentResolver
                val input = resolver.openInputStream(source) ?: throw IOException("Cannot open image")
                input.use { stream ->
                    file.outputStream().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = stream.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                        }
                        output.flush()
                    }
                }
                currentCoroutineContext().ensureActive()
                if (UploadImageConverter.isHeifFile(file)) {
                    convertDraftFileToJpeg(file)
                } else {
                    val (dimensions, checksum) = getImageDimensionsAndMD5(resolver, imageUri(file))
                    if (UploadImageConverter.isHeifMime(dimensions?.third)) {
                        convertDraftFileToJpeg(file)
                    } else if (dimensions == null || checksum == null || dimensions.first <= 0 ||
                        dimensions.second <= 0 || !dimensions.third.startsWith("image/")
                    ) {
                        throw IOException("Cannot read image")
                    } else {
                        ReplyDraftImage(
                            fileName = file.name,
                            width = dimensions.first,
                            height = dimensions.second,
                            mimeType = dimensions.third,
                            checksum = Base64.encodeToString(checksum, Base64.NO_WRAP),
                        )
                    }
                }
            }
            imported = true
            return image
        } finally {
            if (!imported) withContext(NonCancellable + Dispatchers.IO) { file.delete() }
        }
    }

    private data class MigrationResult(
        val images: List<ReplyDraftImage>,
        val replaced: List<ReplyDraftImage>,
    )

    // 兼容旧版本已保存的 HEIF/AVIF 草稿：先同步持久化新索引，再删除旧原图，失败或取消时不损坏原草稿也不遗留新文件。
    suspend fun prepareAttachmentsForUpload(
        key: String?,
        text: String,
        checked: Boolean,
        images: List<ReplyDraftImage>,
    ): List<ReplyDraftImage> {
        val createdFiles = mutableListOf<File>()
        val persistedInPrefs = AtomicBoolean(false)
        var returnedToCaller = false
        try {
            val result = withContext(Dispatchers.IO) {
                val prepared = ArrayList<ReplyDraftImage>(images.size)
                val replaced = mutableListOf<ReplyDraftImage>()
                for (image in images) {
                    currentCoroutineContext().ensureActive()
                    val source = File(imageDirectory, image.fileName)
                    if (!source.isFile ||
                        (!UploadImageConverter.isHeifMime(image.mimeType) && !UploadImageConverter.isHeifFile(source))
                    ) {
                        prepared.add(image)
                        continue
                    }
                    imageDirectory.mkdirs()
                    val target = File(imageDirectory, UUID.randomUUID().toString())
                    createdFiles.add(target)
                    val converted = UploadImageConverter.convertFileToJpeg(source, target)
                    prepared.add(
                        ReplyDraftImage(
                            fileName = target.name,
                            width = converted.width,
                            height = converted.height,
                            mimeType = "image/jpeg",
                            checksum = Base64.encodeToString(converted.md5, Base64.NO_WRAP),
                        ),
                    )
                    replaced.add(image)
                }
                if (replaced.isEmpty()) return@withContext MigrationResult(prepared, emptyList())
                currentCoroutineContext().ensureActive()
                if (key != null) {
                    val saved = preferences.edit()
                        .putString(key, Json.encodeToString(ReplyEditorDraft(text, checked, prepared)))
                        .commit()
                    if (!saved) throw IOException("Failed to persist migrated reply draft")
                    persistedInPrefs.set(true)
                    deleteImages(replaced)
                    return@withContext MigrationResult(prepared, emptyList())
                }
                MigrationResult(prepared, replaced)
            }
            returnedToCaller = true
            if (result.replaced.isNotEmpty()) {
                deleteImages(result.replaced)
            }
            return result.images
        } finally {
            if (!persistedInPrefs.get() && !returnedToCaller && createdFiles.isNotEmpty()) {
                withContext(NonCancellable + Dispatchers.IO) {
                    createdFiles.forEach(File::delete)
                }
            }
        }
    }

    private suspend fun convertDraftFileToJpeg(file: File): ReplyDraftImage {
        val convertedTemp = File(imageDirectory, "${file.name}.jpg.tmp")
        try {
            val converted = UploadImageConverter.convertFileToJpeg(file, convertedTemp)
            if (file.exists() && !file.delete()) {
                throw IOException("Cannot replace original HEIF draft image")
            }
            if (!convertedTemp.renameTo(file)) {
                convertedTemp.copyTo(file, overwrite = true)
            }
            return ReplyDraftImage(
                fileName = file.name,
                width = converted.width,
                height = converted.height,
                mimeType = "image/jpeg",
                checksum = Base64.encodeToString(converted.md5, Base64.NO_WRAP),
            )
        } finally {
            convertedTemp.delete()
        }
    }

    fun deleteImages(images: List<ReplyDraftImage>) {
        if (images.isEmpty()) return
        val files = images.map { File(imageDirectory, it.fileName) }
        cleanupScope.launch { files.forEach { it.delete() } }
    }

    private fun read(key: String): ReplyEditorDraft? {
        val value = preferences.getString(key, null) ?: return null
        return try {
            Json.decodeFromString<ReplyEditorDraft>(value)
        } catch (_: SerializationException) {
            null
        }
    }

    private companion object {
        val cleanupScope = CoroutineScope(Dispatchers.IO)
    }
}
