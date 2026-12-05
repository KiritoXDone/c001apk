package com.example.c001apk.compose.util

private val imageDimensions = Regex("(?:@|%40)([1-9][0-9]*)x([1-9][0-9]*)\\.[a-zA-Z0-9]+$")

internal fun imageDimensionsOrNull(url: String): Pair<Int, Int>? {
    val path = url.substringBefore('?').substringBefore('#')
    val dimensions = imageDimensions.find(path) ?: return null
    val width = dimensions.groupValues[1].toIntOrNull() ?: return null
    val height = dimensions.groupValues[2].toIntOrNull() ?: return null
    return width to height
}

// 酷安 CDN 可能裁切超长图，预览时使用原始图片保留完整画面。
internal fun uncroppedPreviewUrl(
    originalUrl: String,
    thumbnailUrl: String,
    dimensions: Pair<Int, Int>? = imageDimensionsOrNull(originalUrl),
): String {
    val (width, height) = dimensions ?: return thumbnailUrl
    return if (isLongImage(width, height)) originalUrl else thumbnailUrl
}

internal fun largeImagePreviewUrl(url: String): String {
    val imageUrl = url.http2https
    if (!imageUrl.startsWith("https://image.coolapk.com/") ||
        imageUrl.startsWith("https://image.coolapk.com/goods_cover/") ||
        '?' in imageUrl || '#' in imageUrl || imageUrl.isGifUrl
    ) return url
    val (width, height) = imageDimensionsOrNull(imageUrl) ?: return url
    return if (width > 1080 && !isLongImage(width, height)) "$imageUrl.m.jpg" else url
}

private fun isLongImage(width: Int, height: Int): Boolean =
    height.toLong() * 9 > width.toLong() * 22 || width.toLong() > height.toLong() * 8
