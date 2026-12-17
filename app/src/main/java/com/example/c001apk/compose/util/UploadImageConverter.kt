package com.example.c001apk.compose.util

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

// 酷安不兼容 HEIC/HEIF/AVIF 附件，上传前转为 sRGB JPEG，其他格式保持原样。
internal object UploadImageConverter {

    const val MAX_CONVERTED_SIDE = 4096
    private const val JPEG_QUALITY = 92
    private const val HEADER_PROBE_BYTES = 512
    private const val STALE_TEMP_AGE_MS = 24L * 60 * 60 * 1000
    private const val UPLOAD_CONVERT_DIR = "upload_convert"

    private val HEIF_BRANDS = setOf(
        "heic", "heix", "hevc", "hevx", "heim", "heis", "hevm", "hevs",
        "mif1", "msf1", "avif", "avis",
    )

    data class ConvertedJpeg(
        val width: Int,
        val height: Int,
        val md5: ByteArray,
    )

    // 仅检查 ISO-BMFF ftyp 盒的品牌字段，不信任文件扩展名。
    fun isHeifHeader(bytes: ByteArray, length: Int = bytes.size): Boolean {
        val available = minOf(length, bytes.size)
        if (available < 16) return false
        if (bytes[4] != 'f'.code.toByte() ||
            bytes[5] != 't'.code.toByte() ||
            bytes[6] != 'y'.code.toByte() ||
            bytes[7] != 'p'.code.toByte()
        ) {
            return false
        }
        val boxSize =
            ((bytes[0].toLong() and 0xFF) shl 24) or
                ((bytes[1].toLong() and 0xFF) shl 16) or
                ((bytes[2].toLong() and 0xFF) shl 8) or
                (bytes[3].toLong() and 0xFF)
        val end = when {
            boxSize == 0L -> available
            boxSize >= 16L -> minOf(boxSize, available.toLong()).toInt()
            else -> return false
        }
        var offset = 8
        while (offset + 4 <= end) {
            if (offset != 12) {
                val brand = String(bytes, offset, 4, Charsets.US_ASCII)
                if (brand in HEIF_BRANDS) return true
            }
            offset += 4
        }
        return false
    }

    fun isHeifFile(file: File): Boolean =
        file.inputStream().use(::isHeifStream)

    fun isHeifUri(contentResolver: ContentResolver, uri: Uri): Boolean =
        contentResolver.openInputStream(uri)?.use(::isHeifStream) ?: false

    fun isHeifMime(mime: String?): Boolean =
        mime.equals("image/heic", ignoreCase = true) ||
            mime.equals("image/heif", ignoreCase = true) ||
            mime.equals("image/avif", ignoreCase = true)

    fun createTempJpegFile(context: Context): File {
        val dir = File(context.cacheDir, UPLOAD_CONVERT_DIR).apply { mkdirs() }
        deleteStaleFiles(dir)
        return File(dir, "${UUID.randomUUID()}.jpg")
    }

    fun convertFileToJpeg(source: File, destination: File): ConvertedJpeg {
        val decoded = decodeOrientedBitmap(source)
            ?: throw IOException("Unable to decode HEIF/AVIF image")
        val flattened = flattenAlphaForJpeg(decoded)
        try {
            val md = MessageDigest.getInstance("MD5")
            destination.outputStream().use { rawOut ->
                DigestOutputStream(rawOut, md).use { digestOut ->
                    if (!flattened.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, digestOut)) {
                        throw IOException("Unable to encode JPEG")
                    }
                    digestOut.flush()
                }
            }
            return ConvertedJpeg(
                width = flattened.width,
                height = flattened.height,
                md5 = md.digest(),
            )
        } finally {
            if (flattened !== decoded) flattened.recycle()
            decoded.recycle()
        }
    }

    // 受限流式拷贝，避免大文件一次性进入内存；超限时返回 false 并清理目标。
    fun copyUriBounded(
        contentResolver: ContentResolver,
        sourceUri: Uri,
        destination: File,
        maxBytes: Long,
    ): Boolean {
        val input = contentResolver.openInputStream(sourceUri) ?: throw IOException("Cannot open image")
        input.use { stream ->
            destination.outputStream().use { output ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0L
                while (true) {
                    val read = stream.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > maxBytes) return false
                    output.write(buffer, 0, read)
                }
                output.flush()
            }
        }
        return true
    }

    private fun isHeifStream(input: InputStream): Boolean {
        val header = ByteArray(HEADER_PROBE_BYTES)
        var total = 0
        while (total < header.size) {
            val read = input.read(header, total, header.size - total)
            if (read <= 0) break
            total += read
        }
        return total >= 16 && isHeifHeader(header, total)
    }

    private fun decodeOrientedBitmap(source: File): Bitmap? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                decodeWithImageDecoder(source)
            } catch (_: IOException) {
                decodeLegacy(source)
            }
        } else {
            decodeLegacy(source)
        }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeWithImageDecoder(source: File): Bitmap {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(source)) { decoder, info, _ ->
            val width = info.size.width
            val height = info.size.height
            val longest = max(width, height)
            if (longest > MAX_CONVERTED_SIDE) {
                val scale = MAX_CONVERTED_SIDE.toDouble() / longest
                decoder.setTargetSize(
                    max(1, (width * scale).roundToInt()),
                    max(1, (height * scale).roundToInt()),
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                decoder.isMutableRequired = true
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && bitmap.hasGainmap()) {
            bitmap.gainmap = null
        }
        return bitmap
    }

    private fun decodeLegacy(source: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.path, bounds)
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0) return null

        var sample = 1
        while (ceil(max(width, height).toDouble() / sample) > MAX_CONVERTED_SIDE) {
            sample *= 2
        }
        val decoded = BitmapFactory.decodeFile(
            source.path,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            },
        ) ?: return null

        val orientation = readOrientation(source)
        val transform = orientationMatrix(orientation, decoded.width, decoded.height)
        val oriented = if (transform.isIdentity) {
            decoded
        } else {
            try {
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, transform, true)
                    .also { if (it !== decoded) decoded.recycle() }
            } catch (e: RuntimeException) {
                decoded.recycle()
                throw e
            }
        }
        val longest = max(oriented.width, oriented.height)
        if (longest <= MAX_CONVERTED_SIDE) return oriented

        val scale = MAX_CONVERTED_SIDE.toDouble() / longest
        val targetWidth = max(1, (oriented.width * scale).roundToInt())
        val targetHeight = max(1, (oriented.height * scale).roundToInt())
        return try {
            Bitmap.createScaledBitmap(oriented, targetWidth, targetHeight, true)
                .also { if (it !== oriented) oriented.recycle() }
        } catch (e: RuntimeException) {
            oriented.recycle()
            throw e
        }
    }

    private fun flattenAlphaForJpeg(source: Bitmap): Bitmap {
        if (!source.hasAlpha()) return source
        val opaque = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        Canvas(opaque).apply {
            drawColor(Color.WHITE)
            drawBitmap(source, 0f, 0f, null)
        }
        return opaque
    }

    private fun readOrientation(file: File): Int = try {
        ExifInterface(file.path).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
        )
    } catch (_: IOException) {
        ExifInterface.ORIENTATION_NORMAL
    }

    private fun orientationMatrix(orientation: Int, width: Int, height: Int): Matrix {
        val w = width.toFloat()
        val h = height.toFloat()
        val values = when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> floatArrayOf(-1f, 0f, w, 0f, 1f, 0f)
            ExifInterface.ORIENTATION_ROTATE_180 -> floatArrayOf(-1f, 0f, w, 0f, -1f, h)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> floatArrayOf(1f, 0f, 0f, 0f, -1f, h)
            ExifInterface.ORIENTATION_TRANSPOSE -> floatArrayOf(0f, 1f, 0f, 1f, 0f, 0f)
            ExifInterface.ORIENTATION_ROTATE_90 -> floatArrayOf(0f, -1f, h, 1f, 0f, 0f)
            ExifInterface.ORIENTATION_TRANSVERSE -> floatArrayOf(0f, -1f, h, -1f, 0f, w)
            ExifInterface.ORIENTATION_ROTATE_270 -> floatArrayOf(0f, 1f, 0f, -1f, 0f, w)
            else -> return Matrix()
        }
        return Matrix().apply { setValues(values + floatArrayOf(0f, 0f, 1f)) }
    }

    private fun deleteStaleFiles(dir: File) {
        val cutoff = System.currentTimeMillis() - STALE_TEMP_AGE_MS
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                file.delete()
            }
        }
    }
}
