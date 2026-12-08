package com.example.c001apk.media

import java.io.File
import java.io.RandomAccessFile
import java.nio.charset.StandardCharsets

internal data class EmbeddedMediaInfo(
    val hasUltraHdr: Boolean,
    val declaresMotionPhoto: Boolean,
    val embeddedVideoLength: Long?,
    val declaredVideoLength: Long?,
    val presentationTimestampUs: Long?,
) {
    val hasMotionPhoto: Boolean
        get() = declaresMotionPhoto || embeddedVideoLength != null
}

internal object MotionPhotoParser {

    private const val MAX_XMP_SCAN_BYTES = 512 * 1024
    private const val MAX_TAIL_SCAN_BYTES = 64L * 1024 * 1024
    private const val TAIL_SCAN_BUFFER_BYTES = 64 * 1024
    private const val TAIL_SCAN_OVERLAP_BYTES = 8

    private val itemTagRegex = Regex("""<[^>]+Item:Mime=\"video/mp4\"[^>]*>""")
    private val lengthRegex = Regex("""Item:Length=\"(\d+)\"""")
    private val microVideoOffsetRegex = Regex("""GCamera:MicroVideoOffset=\"(\d+)\"""")
    private val onePlusVideoLengthRegex = Regex("""OpCamera:VideoLength=\"(\d+)\"""")
    private val presentationTimestampRegex =
        Regex("""(?:GCamera:)?MotionPhotoPresentationTimestampUs=\"(\d+)\"""")

    fun parse(
        file: File,
        expectMotionPhoto: Boolean = false,
    ): EmbeddedMediaInfo {
        if (!file.isFile || file.length() < 16L) {
            return EmbeddedMediaInfo(false, false, null, null, null)
        }

        val xmp = readXmpMetadata(file)
        val hasUltraHdr = xmp.isNotEmpty() && xmp.contains("hdrgm:Version", ignoreCase = true)
        val declaresMotionPhoto = expectMotionPhoto ||
            (xmp.isNotEmpty() && (
                xmp.contains("GCamera:MotionPhoto=\"1\"") ||
                    xmp.contains("GCamera:MicroVideo=\"1\"") ||
                    xmp.contains("OpCamera:OLivePhotoVersion=\"")
                ))
        val declaredVideoLength = if (xmp.isEmpty()) {
            null
        } else {
            findContainerVideoLength(xmp)
                ?: microVideoOffsetRegex.find(xmp)?.groupValues?.get(1)?.toLongOrNull()
                ?: onePlusVideoLengthRegex.find(xmp)?.groupValues?.get(1)?.toLongOrNull()
        }
        val embeddedVideoLength = declaredVideoLength
            ?.takeIf {
                (declaresMotionPhoto || expectMotionPhoto) &&
                    it in 12 until file.length() && hasFtypAtTail(file, it)
            }
            ?: if (declaresMotionPhoto || expectMotionPhoto) findMp4LengthFromTail(file) else null
        val presentationTimestampUs = if (xmp.isEmpty()) {
            null
        } else {
            presentationTimestampRegex.find(xmp)
                ?.groupValues
                ?.get(1)
                ?.toLongOrNull()
        }

        return EmbeddedMediaInfo(
            hasUltraHdr = hasUltraHdr,
            declaresMotionPhoto = declaresMotionPhoto,
            embeddedVideoLength = embeddedVideoLength,
            declaredVideoLength = declaredVideoLength,
            presentationTimestampUs = presentationTimestampUs,
        )
    }

    // JPEG 仅解析 SOS 前的 APP1 XMP 段，避免将 512 KB 压缩图像字节转为字符串做正则扫描。
    private fun readXmpMetadata(file: File): String {
        RandomAccessFile(file, "r").use { input ->
            val fileLength = input.length()
            if (fileLength >= 4L && input.readUnsignedByte() == 0xFF && input.readUnsignedByte() == 0xD8) {
                val collected = readJpegApp1Segments(input, minOf(fileLength, MAX_XMP_SCAN_BYTES.toLong()))
                if (collected != null) return collected
                input.seek(0L)
            } else {
                input.seek(0L)
            }
            val length = minOf(fileLength, MAX_XMP_SCAN_BYTES.toLong()).toInt()
            val bytes = ByteArray(length)
            input.readFully(bytes)
            return String(bytes, StandardCharsets.ISO_8859_1)
        }
    }

    private fun readJpegApp1Segments(input: RandomAccessFile, maxPosition: Long): String? {
        val builder = StringBuilder()
        var pos = 2L
        while (pos + 2L <= maxPosition) {
            var markerPrefix = input.read()
            pos++
            while (markerPrefix == 0xFF && pos < maxPosition) {
                val next = input.read()
                pos++
                if (next == -1) return builder.toString()
                if (next != 0xFF) {
                    markerPrefix = next
                    break
                }
            }
            if (markerPrefix == -1) return builder.toString()
            val marker = markerPrefix
            // 到达 SOS(0xDA) 或 EOI(0xD9) 后不再存在头部元数据段。
            if (marker == 0xDA || marker == 0xD9) return builder.toString()
            if (marker == 0x01 || marker in 0xD0..0xD7) continue
            if (pos + 2L > maxPosition) return null
            val segLen = input.readUnsignedShort()
            pos += 2L
            if (segLen < 2) return null
            val payloadLen = segLen - 2
            if (pos + payloadLen > maxPosition) return null
            if (marker == 0xE1 && payloadLen > 0) {
                val payload = ByteArray(payloadLen)
                input.readFully(payload)
                pos += payloadLen
                builder.append(String(payload, StandardCharsets.ISO_8859_1))
            } else {
                pos += payloadLen
                input.seek(pos)
            }
        }
        return builder.toString()
    }

    private fun findContainerVideoLength(xmp: String): Long? {
        val tag = itemTagRegex.find(xmp)?.value ?: return null
        return lengthRegex.find(tag)?.groupValues?.get(1)?.toLongOrNull()
    }

    private fun hasFtypAtTail(file: File, videoLength: Long): Boolean {
        val offset = file.length() - videoLength
        return runCatching {
            RandomAccessFile(file, "r").use { input ->
                input.seek(offset + 4L)
                val type = ByteArray(4)
                input.readFully(type)
                String(type, StandardCharsets.US_ASCII) == "ftyp"
            }
        }.getOrDefault(false)
    }

    // 使用 64 KB 滑动窗口流式扫描尾部 MP4 ftyp 盒，避免一次性分配最高 64 MB 连续数组。
    private fun findMp4LengthFromTail(file: File): Long? = runCatching {
        val fileLength = file.length()
        val scanLength = minOf(fileLength, MAX_TAIL_SCAN_BYTES)
        if (scanLength < 12L) return@runCatching null
        val scanStart = fileLength - scanLength
        val buffer = ByteArray(TAIL_SCAN_BUFFER_BYTES + TAIL_SCAN_OVERLAP_BYTES)
        RandomAccessFile(file, "r").use { input ->
            input.seek(scanStart)
            var fileOffset = scanStart
            var carry = 0
            while (fileOffset < fileLength) {
                val toRead = minOf(TAIL_SCAN_BUFFER_BYTES.toLong(), fileLength - fileOffset).toInt()
                val read = input.read(buffer, carry, toRead)
                if (read <= 0) break
                val validLen = carry + read
                val chunkStartOffset = fileOffset - carry
                for (index in 4 until validLen - 4) {
                    if (
                        buffer[index] == 'f'.code.toByte() &&
                            buffer[index + 1] == 't'.code.toByte() &&
                            buffer[index + 2] == 'y'.code.toByte() &&
                            buffer[index + 3] == 'p'.code.toByte()
                    ) {
                        val boxSize = ((buffer[index - 4].toInt() and 0xff) shl 24) or
                            ((buffer[index - 3].toInt() and 0xff) shl 16) or
                            ((buffer[index - 2].toInt() and 0xff) shl 8) or
                            (buffer[index - 1].toInt() and 0xff)
                        if (boxSize in 8..4096) {
                            val mp4Offset = chunkStartOffset + index - 4L
                            return@runCatching fileLength - mp4Offset
                        }
                    }
                }
                fileOffset += read
                carry = minOf(TAIL_SCAN_OVERLAP_BYTES, validLen)
                if (carry > 0) {
                    System.arraycopy(buffer, validLen - carry, buffer, 0, carry)
                }
            }
        }
        null
    }.getOrNull()
}
