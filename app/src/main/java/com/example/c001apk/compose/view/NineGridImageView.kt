package com.example.c001apk.compose.view

/*
MIT License

Copyright (c) 2021 Plain

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
*/

import android.content.Context
import android.graphics.Color
import android.graphics.PorterDuff
import android.util.AttributeSet
import android.view.ViewGroup
import android.widget.ImageView
import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.ui.geometry.Rect
import androidx.core.view.setPadding
import androidx.lifecycle.LifecycleOwner
import coil.dispose
import coil.request.CachePolicy
import coil.target.ImageViewTarget
import com.example.c001apk.compose.R
import com.example.c001apk.compose.constant.Constants.EMPTY_STRING
import com.example.c001apk.compose.constant.Constants.SUFFIX_THUMBNAIL
import com.example.c001apk.compose.util.CookieUtil
import com.example.c001apk.compose.util.ImageShowUtil
import com.example.c001apk.compose.util.bindRecoverableImage
import com.example.c001apk.compose.util.dp
import com.example.c001apk.compose.util.http2https
import com.example.c001apk.compose.util.isGifUrl
import com.example.c001apk.compose.util.sharedGifDecoderFactory
import com.example.c001apk.media.RichMediaHint
import com.example.c001apk.media.coolApkRichMediaHint

class NineGridImageView
@JvmOverloads
constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : ViewGroup(context, attrs, defStyleAttr) {

    var userAgent = ""

    var isSingle = false

    var viewerUrls: List<String>? = null
    var viewerStartIndex = 0
    var viewerThumbnailAt: ((Int) -> ImageView?)? = null

    private var boundSingleImage: ImageView? = null
    private var singleImageListener: ((ImageView, Boolean) -> Unit)? = null

    private var urlList: List<String> = emptyList()
    private var lastLoadStyle: List<Any>? = null

    private var singleImageSize = 1 to 1

    private var singleWidth = 0
    private var singleHeight = 0

    private var totalWidth = 0

    private var columns: Int = 0
    private var rows: Int = 0

    private var gap: Int = 3.dp

    var colorPrimaryContainer: Int = Color.BLACK
    var colorOnPrimaryContainer: Int = Color.WHITE

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val sizeWidth = MeasureSpec.getSize(widthMeasureSpec)
        totalWidth = sizeWidth - paddingLeft - paddingRight
        var defaultWidth = (totalWidth - gap * (3 - 1)) / 3
        if (urlList.isNotEmpty()) {
            val childrenCount = urlList.size
            if (childrenCount == 1) {
                val imgWidth = singleImageSize.first.toLong()
                val imgHeight = singleImageSize.second.toLong()
                if (isSingle) {
                    singleWidth = totalWidth
                    singleHeight =
                        if (imgHeight >= imgWidth * 22f / 9f) totalWidth * 22 / 9
                        else (totalWidth * imgHeight / imgWidth).toInt()
                } else if (imgHeight < imgWidth) {
                    singleHeight = defaultWidth * 2
                    val scaledWidth = singleHeight * imgWidth / imgHeight
                    singleWidth = scaledWidth.coerceAtMost(totalWidth.toLong()).toInt()
                    if (scaledWidth > totalWidth) {
                        singleHeight = (singleWidth * imgHeight / imgWidth).toInt()
                    }
                } else if (imgHeight > imgWidth) {
                    if (imgHeight < imgWidth * 1.5) {
                        singleWidth = defaultWidth * 2
                        singleHeight = (singleWidth * imgHeight / imgWidth).toInt()
                    } else if (imgHeight <= imgWidth * 22f / 9f) {
                        singleWidth = defaultWidth
                        singleHeight = (singleWidth * imgHeight / imgWidth).toInt()
                    } else {
                        singleWidth = defaultWidth
                        singleHeight = singleWidth * 22 / 9
                    }
                } else {
                    singleWidth = defaultWidth * 2
                    singleHeight = defaultWidth * 2
                }
            } else if (childrenCount == 2) {
                defaultWidth = (totalWidth - gap * (2 - 1)) / 2
                singleWidth = defaultWidth
                singleHeight = defaultWidth
            } else {
                singleWidth = defaultWidth
                singleHeight = defaultWidth
            }
            measureChildren(
                MeasureSpec.makeMeasureSpec(singleWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(singleHeight, MeasureSpec.EXACTLY),
            )
            val measureHeight: Int = singleHeight * rows + gap * (rows - 1)
            setMeasuredDimension(sizeWidth, measureHeight)
        } else {
            setMeasuredDimension(sizeWidth, 0)
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        layoutChildrenView()
    }

    private fun layoutChildrenView() {
        if (urlList.isEmpty() || columns <= 0) {
            return
        }
        val childrenCount = urlList.size
        val scaleType =
            if (childrenCount == 1) ImageView.ScaleType.FIT_CENTER
            else ImageView.ScaleType.CENTER_CROP
        for (i in 0 until childrenCount) {
            val row = i / columns
            val col = i % columns
            val left = (singleWidth + gap) * col + paddingLeft
            val top = (singleHeight + gap) * row + paddingTop
            val right = left + singleWidth
            val bottom = top + singleHeight
            val childrenView = getChildAt(i) as ImageView
            if (childrenView.scaleType != scaleType) {
                childrenView.scaleType = scaleType
            }
            childrenView.layout(left, top, right, bottom)
        }
    }

    private fun generateChildrenLayout(length: Int) {
        if (length <= 3) {
            rows = 1
            columns = length
        } else if (length <= 6) {
            rows = 2
            columns = 3
            if (length == 4) {
                columns = 2
            }
        } else {
            rows = 3
            columns = 3
        }
    }

    fun getImageViewAt(position: Int) = getChildAt(position) as? ImageView

    internal fun updateGifPlayback(visible: Boolean, bounds: Rect?) {
        for (i in 0 until childCount) {
            val child = getChildAt(i) as BadgedImageView
            val target = child.gifTarget ?: continue
            target.isVisible = visible && (
                bounds == null || !bounds.isEmpty &&
                    child.bottom > bounds.top && child.top < bounds.bottom &&
                    child.right > bounds.left && child.left < bounds.right
            )
        }
    }

    private fun BadgedImageView.releaseImage() {
        gifTarget?.isVisible = false
        gifTarget = null
        dispose()
        setImageDrawable(null)
        setTag(R.id.image_request_binding, null)
    }

    fun setSingleImageListener(listener: ((ImageView, Boolean) -> Unit)?) {
        if (singleImageListener === listener) return
        boundSingleImage?.let { view ->
            singleImageListener?.invoke(view, false)
            boundSingleImage = null
        }
        singleImageListener = listener
        syncSingleImageBinding()
    }

    private fun syncSingleImageBinding() {
        val current = if (urlList.size == 1) getImageViewAt(0) else null
        val previous = boundSingleImage
        if (previous === current) {
            if (current != null) singleImageListener?.invoke(current, true)
            return
        }
        if (previous != null) singleImageListener?.invoke(previous, false)
        boundSingleImage = current
        if (current != null) singleImageListener?.invoke(current, true)
    }

    fun resetForReuse() {
        setSingleImageListener(null)
        viewerUrls = null
        viewerStartIndex = 0
        viewerThumbnailAt = null
        urlList = emptyList()
        lastLoadStyle = null
        for (i in 0 until childCount) {
            val child = getChildAt(i) as? BadgedImageView ?: continue
            child.releaseImage()
            child.clearBadge()
            child.clearColorFilter()
        }
    }

    private fun obtainChildView(index: Int): BadgedImageView {
        if (index < childCount) {
            return getChildAt(index) as BadgedImageView
        }
        return BadgedImageView(context).apply {
            setCornerRadius(12.dp)
            setBorderWidth(1.dp)
            setPadding(1.dp)
            setBorderColor(context.getColor(R.color.image_stroke))
            background = AppCompatResources.getDrawable(context, R.drawable.round_corners_12)
            foreground = AppCompatResources.getDrawable(context, R.drawable.selector_bg_12_trans)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }.also { addView(it, generateDefaultLayoutParams()) }
    }

    private fun normalizeViewerUrl(url: String): String {
        val originalUrl = url.replace(SUFFIX_THUMBNAIL, EMPTY_STRING).http2https
        return if (originalUrl.isGifUrl) originalUrl else url.http2https
    }

    fun setUrlList(urlList: List<String>, singleImageSize: Pair<Int, Int>?) {
        val normalized = urlList.map(::normalizeViewerUrl)
        val useDarkFilter = CookieUtil.isDarkMode && CookieUtil.imageFilter
        val style = listOf(
            userAgent,
            useDarkFilter,
            isSingle,
            colorPrimaryContainer,
            colorOnPrimaryContainer,
        )
        if (normalized == this.urlList && style == lastLoadStyle) {
            syncSingleImageBinding()
            return
        }
        this.singleImageSize = singleImageSize ?: (1 to 1)
        this.urlList = normalized
        lastLoadStyle = style
        generateChildrenLayout(normalized.size)
        if (childCount > normalized.size) {
            for (i in normalized.size until childCount) {
                (getChildAt(i) as? BadgedImageView)?.releaseImage()
            }
            removeViews(normalized.size, childCount - normalized.size)
        }

        normalized.forEachIndexed { index, url ->
            val originalUrl = url.replace(SUFFIX_THUMBNAIL, EMPTY_STRING)
            val isGif = originalUrl.isGifUrl
            val imageView = obtainChildView(index)
            if (!isGif) imageView.gifTarget?.isVisible = false
            val gifTarget = if (isGif) imageView.gifTarget ?: GridGifTarget(imageView) else null
            imageView.gifTarget = gifTarget
            imageView.apply {
                colorPrimaryContainer = this@NineGridImageView.colorPrimaryContainer
                colorOnPrimaryContainer = this@NineGridImageView.colorOnPrimaryContainer
                // 使用 GPU ColorFilter 叠加暗色蒙层，保留 HARDWARE 位图。
                if (!isGif && useDarkFilter) {
                    setColorFilter(DARK_OVERLAY_COLOR, PorterDuff.Mode.SRC_ATOP)
                } else {
                    clearColorFilter()
                }
                val mediaHint = originalUrl.coolApkRichMediaHint()
                when (mediaHint) {
                    RichMediaHint.LIVE_PHOTO -> {
                        AppCompatResources.getDrawable(
                                context,
                                R.drawable.ic_live_photo_badge,
                            )
                            ?.let { setBadge(it, 24.dp, 24.dp) } ?: clearBadge()
                    }
                    RichMediaHint.ULTRA_HDR -> setBadge("HDR")
                    RichMediaHint.NONE -> if (isGif) setBadge("GIF") else clearBadge()
                }
            }

            imageView.bindRecoverableImage(
                url = url,
                key = url to userAgent,
                originalUrl = originalUrl.takeUnless { it == url },
                onOpen = { urlToOpen ->
                    val gallery = viewerUrls?.takeIf { it.size > normalized.size }
                    if (gallery != null) {
                        val openUrls = gallery.map(::normalizeViewerUrl).toMutableList()
                        val openIndex = (viewerStartIndex + index).coerceIn(0, openUrls.lastIndex)
                        openUrls[openIndex] = urlToOpen
                        ImageShowUtil.startBigImgView(
                            this,
                            imageView,
                            openUrls,
                            openIndex,
                            userAgent = userAgent,
                            thumbnailAt = { page ->
                                if (page == openIndex && imageView.isAttachedToWindow && imageView.isShown) {
                                    imageView
                                } else {
                                    viewerThumbnailAt?.invoke(page)
                                        ?: if (page == openIndex) imageView else null
                                }
                            },
                        )
                    } else {
                        ImageShowUtil.startBigImgView(
                            this,
                            imageView,
                            normalized.toMutableList().apply { this[index] = urlToOpen },
                            index,
                            userAgent = userAgent,
                        )
                    }
                },
            ) {
                memoryCachePolicy(CachePolicy.ENABLED)
                diskCachePolicy(CachePolicy.ENABLED)
                diskCacheKey(url)
                crossfade(200)
                if (gifTarget != null) {
                    target(gifTarget)
                    decoderFactory(sharedGifDecoderFactory)
                }
                addHeader("User-Agent", userAgent)
            }
        }
        syncSingleImageBinding()
        requestLayout()
    }

    private companion object {
        const val DARK_OVERLAY_COLOR = 0x2D000000
    }
}

// Coil 在请求完成和宿主恢复时都会自动启动动图。只在所在格可见时向目标转发启动事件。
internal class GridGifTarget(view: ImageView) : ImageViewTarget(view) {
    private var startedOwner: LifecycleOwner? = null
    var isVisible = false
        set(value) {
            if (field == value) return
            field = value
            val owner = startedOwner ?: return
            if (value) super.onStart(owner) else super.onStop(owner)
        }

    override fun onStart(owner: LifecycleOwner) {
        startedOwner = owner
        if (isVisible) super.onStart(owner)
    }

    override fun onStop(owner: LifecycleOwner) {
        startedOwner = null
        super.onStop(owner)
    }
}
