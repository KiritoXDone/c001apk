package com.example.c001apk.compose.util

import android.content.ContentResolver
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

/**
 * Created by bggRGjQaUbCoE on 2024/6/7
 */
object OSSUtil {

    fun getImageDimensionsAndMD5(
        contentResolver: ContentResolver,
        uri: Uri
    ): Pair<Triple<Int, Int, String>?, ByteArray?> {
        var dimensions: Triple<Int, Int, String>? = null
        var md5Hash: ByteArray? = null

        try {
            dimensions = contentResolver.openInputStream(uri)?.use { inputStream ->
                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeStream(inputStream, null, options)
                val mime = options.outMimeType ?: return@use null
                var width = options.outWidth
                var height = options.outHeight
                val rotation = getRotation(contentResolver, uri)
                if (rotation == 90 || rotation == 270) {
                    val swapped = width
                    width = height
                    height = swapped
                }
                Triple(width, height, mime)
            }
            md5Hash = contentResolver.openInputStream(uri)?.use { inputStream ->
                calculateMD5(inputStream)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return Pair(dimensions, md5Hash)
    }

    fun getImageDimensionsAndMD5(file: File): Pair<Triple<Int, Int, String>?, ByteArray?> {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, options)
        val mime = options.outMimeType ?: return Pair(null, null)
        var width = options.outWidth
        var height = options.outHeight
        val rotation = getRotation(file)
        if (rotation == 90 || rotation == 270) {
            val swapped = width
            width = height
            height = swapped
        }
        val md5Hash = file.inputStream().use(::calculateMD5)
        return Pair(Triple(width, height, mime), md5Hash)
    }

    private fun getRotation(file: File): Int = try {
        rotationFromOrientation(
            ExifInterface(file.path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            ),
        )
    } catch (_: IOException) {
        0
    }

    private fun getRotation(
        contentResolver: ContentResolver,
        uri: Uri
    ): Int {
        return try {
            contentResolver.openInputStream(uri)?.use { stream ->
                rotationFromOrientation(
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    ),
                )
            } ?: 0
        } catch (_: IOException) {
            0
        }
    }

    private fun rotationFromOrientation(orientation: Int): Int = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90
        ExifInterface.ORIENTATION_ROTATE_180 -> 180
        ExifInterface.ORIENTATION_ROTATE_270 -> 270
        else -> 0
    }

    private fun calculateMD5(input: InputStream): ByteArray {
        val md = MessageDigest.getInstance("MD5")
        val buffer = ByteArray(8192)
        var bytesRead = input.read(buffer)
        while (bytesRead > 0) {
            md.update(buffer, 0, bytesRead)
            bytesRead = input.read(buffer)
        }
        return md.digest()
    }

    fun ByteArray.toHex(): String {
        val hexString = StringBuilder()
        for (byte in this) {
            hexString.append(String.format("%02x", byte))
        }
        return hexString.toString()
    }

}