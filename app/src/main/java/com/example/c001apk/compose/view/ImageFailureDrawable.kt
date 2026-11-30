package com.example.c001apk.compose.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import com.example.c001apk.compose.R
import kotlin.math.roundToInt

// 空间足够时，在原生 Miuix 重试图标下显示操作提示。
class ImageFailureDrawable(context: Context) : Drawable() {
    private val retryLabel = context.getString(R.string.image_tap_retry)
    private val density = context.resources.displayMetrics.density
    private val paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            val attributes =
                context.obtainStyledAttributes(intArrayOf(android.R.attr.textColorSecondary))
            color = attributes.getColor(0, Color.GRAY)
            attributes.recycle()
            textAlign = Paint.Align.CENTER
            textSize = 12 * density
        }
    private val retryIcon = checkNotNull(ContextCompat.getDrawable(context, R.drawable.miuix_refresh))
        .mutate().apply { setTint(paint.color) }

    override fun draw(canvas: Canvas) {
        val showText = bounds.width() >= 80 * density && bounds.height() >= 64 * density
        val x = bounds.exactCenterX()
        val y = bounds.exactCenterY() - if (showText) 9 * density else 0f
        val radius = minOf(14 * density, bounds.width() / 2f, bounds.height() / 2f)
        retryIcon.setBounds(
            (x - radius).roundToInt(),
            (y - radius).roundToInt(),
            (x + radius).roundToInt(),
            (y + radius).roundToInt(),
        )
        retryIcon.draw(canvas)
        if (showText) {
            canvas.drawText(retryLabel, x, y + 28 * density, paint)
        }
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        retryIcon.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        retryIcon.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Android") override fun getOpacity() = PixelFormat.TRANSLUCENT
}
