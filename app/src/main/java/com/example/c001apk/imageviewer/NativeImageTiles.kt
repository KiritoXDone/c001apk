package com.example.c001apk.imageviewer

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Region
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors
import kotlin.math.ceil
import kotlin.math.floor

internal class NativeImageTiles(
    private val decoder: BitmapRegionDecoder,
    private val rawToImage: Matrix,
    private val allowHdr: Boolean = true,
) {
    private data class TileRequest(val region: Rect, val sample: Int)

    private val imageToRaw = Matrix().also(rawToImage::invert)
    private val rawWidth = decoder.width
    private val rawHeight = decoder.height
    private val handler = Handler(Looper.getMainLooper())
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val tileBounds = RectF()
    private val visibleRawScratch = RectF()
    private val clippedScratch = Rect()
    private val decoded = LinkedHashMap<TileRequest, Bitmap>(MAX_CACHED_TILES + 1, 0.75f, true)
    private val attempted = mutableSetOf<TileRequest>()
    private var needed = emptySet<TileRequest>()
    private var lastGridSample = 0
    private var lastFirstCol = -1
    private var lastLastCol = -1
    private var lastFirstRow = -1
    private var lastLastRow = -1
    private var decoding = false
    private var closed = false
    @Volatile private var viewportRevision = 0
    var onTilesChanged: (() -> Unit)? = null

    private fun clearActiveViewport() {
        if (needed.isEmpty() && decoded.isEmpty()) return
        needed = emptySet()
        lastGridSample = 0
        lastFirstCol = -1
        viewportRevision++
        decoded.clear()
        attempted.clear()
    }

    fun updateViewport(visible: RectF?, scale: Float) {
        if (closed) return
        if (visible == null || visible.isEmpty) {
            clearActiveViewport()
            return
        }
        visibleRawScratch.set(visible)
        imageToRaw.mapRect(visibleRawScratch)
        clippedScratch.set(
            floor(visibleRawScratch.left).toInt().coerceIn(0, rawWidth),
            floor(visibleRawScratch.top).toInt().coerceIn(0, rawHeight),
            ceil(visibleRawScratch.right).toInt().coerceIn(0, rawWidth),
            ceil(visibleRawScratch.bottom).toInt().coerceIn(0, rawHeight),
        )
        if (clippedScratch.isEmpty) {
            clearActiveViewport()
            return
        }
        var sample = 1
        while (sample < MAX_SAMPLE && sample * 2f * scale <= 1f) sample *= 2
        while (sample < MAX_SAMPLE && tileCount(clippedScratch, sample) > MAX_TILES) sample *= 2
        if (tileCount(clippedScratch, sample) > MAX_TILES) {
            clearActiveViewport()
            return
        }
        val edge = TILE_EDGE * sample
        val firstCol = clippedScratch.left / edge
        val lastCol = (clippedScratch.right - 1) / edge
        val firstRow = clippedScratch.top / edge
        val lastRow = (clippedScratch.bottom - 1) / edge
        // 缩放平移未跨瓦片网格边界时直接返回，避免每帧分配集合与矩形对象。
        if (
            sample == lastGridSample &&
                firstCol == lastFirstCol &&
                lastCol == lastLastCol &&
                firstRow == lastFirstRow &&
                lastRow == lastLastRow
        ) {
            return
        }
        lastGridSample = sample
        lastFirstCol = firstCol
        lastLastCol = lastCol
        lastFirstRow = firstRow
        lastLastRow = lastRow

        val requests = buildSet((lastCol - firstCol + 1) * (lastRow - firstRow + 1)) {
            for (row in firstRow..lastRow) {
                val top = row * edge
                val bottom = top + minOf(edge, rawHeight - top)
                for (col in firstCol..lastCol) {
                    val left = col * edge
                    val right = left + minOf(edge, rawWidth - left)
                    add(TileRequest(Rect(left, top, right, bottom), sample))
                }
            }
        }
        needed = requests
        viewportRevision++
        trimDecodedCache()
        attempted.retainAll(needed)
        for (request in needed) {
            if (request in decoded) attempted.add(request)
        }
        decodeNeededTiles()
    }

    private fun trimDecodedCache() {
        // 保留少量离屏瓦片做微幅抖动缓冲，同时清除不同采样率的旧瓦片。
        val iterator = decoded.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.key.sample != lastGridSample) {
                iterator.remove()
            }
        }
        val lruIterator = decoded.entries.iterator()
        while (decoded.size > MAX_CACHED_TILES && lruIterator.hasNext()) {
            val entry = lruIterator.next()
            if (entry.key !in needed) {
                lruIterator.remove()
            }
        }
    }

    private fun tileCount(visible: Rect, sample: Int): Long {
        val edge = TILE_EDGE * sample
        val columns = (visible.right - 1) / edge - visible.left / edge + 1
        val rows = (visible.bottom - 1) / edge - visible.top / edge + 1
        return columns.toLong() * rows
    }

    private fun decodeNeededTiles() {
        if (closed || decoding) return
        val requests = needed - attempted
        if (requests.isEmpty()) return
        val revision = viewportRevision
        decoding = true
        decoderExecutor.execute {
            val completed = mutableMapOf<TileRequest, Bitmap?>()
            for (request in requests) {
                if (revision != viewportRevision) break
                completed[request] = try {
                    decoder.decodeRegion(request.region, BitmapFactory.Options().apply {
                        inSampleSize = request.sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    })?.also { tile ->
                        if (!allowHdr && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                            tile.hasGainmap()
                        ) {
                            tile.gainmap = null
                        }
                    }
                } catch (_: RuntimeException) {
                    null
                }
            }
            handler.post {
                decoding = false
                if (closed) {
                    decoder.recycle()
                    return@post
                }
                var changed = false
                completed.forEach { (request, bitmap) ->
                    if (request in needed) {
                        attempted.add(request)
                        if (bitmap != null) {
                            decoded[request] = bitmap
                            changed = true
                        }
                    }
                }
                if (changed) {
                    trimDecodedCache()
                    onTilesChanged?.invoke()
                }
                decodeNeededTiles()
            }
        }
    }

    @Suppress("DEPRECATION")
    fun clipDecodedTiles(canvas: Canvas) {
        for (request in needed) {
            if (request !in decoded) continue
            tileBounds.set(request.region)
            rawToImage.mapRect(tileBounds)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                canvas.clipOutRect(tileBounds)
            } else {
                canvas.clipRect(tileBounds, Region.Op.DIFFERENCE)
            }
        }
    }

    fun draw(canvas: Canvas) {
        if (decoded.isEmpty() || needed.isEmpty()) return
        val saved = canvas.save()
        canvas.concat(rawToImage)
        for (request in needed) {
            val bitmap = decoded[request] ?: continue
            canvas.drawBitmap(bitmap, null, request.region, paint)
        }
        canvas.restoreToCount(saved)
    }

    fun close() {
        if (closed) return
        closed = true
        viewportRevision++
        onTilesChanged = null
        decoded.clear()
        needed = emptySet()
        if (!decoding) decoder.recycle()
    }

    private companion object {
        const val TILE_EDGE = 512
        const val MAX_TILES = 24
        const val MAX_CACHED_TILES = 36
        const val MAX_SAMPLE = 512
        val decoderExecutor = Executors.newFixedThreadPool(2)
    }
}
