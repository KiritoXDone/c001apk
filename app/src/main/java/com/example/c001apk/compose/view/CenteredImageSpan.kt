package com.example.c001apk.compose.view

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.text.style.ImageSpan
import androidx.core.graphics.withTranslation

class CenteredImageSpan(drawableRes: Drawable, private val size: Int, private val group: String?) :
    ImageSpan(drawableRes) {

    override fun getSize(
        paint: Paint,
        text: CharSequence?,
        start: Int,
        end: Int,
        fm: Paint.FontMetricsInt?
    ): Int {
        return if (group in listOf("[楼主]", "[层主]", "[置顶]"))
            super.getSize(paint, text, start, end, fm)
        else size
    }

    override fun draw(
        canvas: Canvas, text: CharSequence,
        start: Int, end: Int, x: Float,
        top: Int, y: Int, bottom: Int, paint: Paint
    ) {
        // image to draw
        val b = drawable
        // font metrics of text to be replaced
        val fm = paint.fontMetricsInt
        val transY = ((y + fm.descent + y + fm.ascent) / 2
                - b.bounds.bottom / 2)
        canvas.save()
        canvas.translate(x, transY.toFloat())
        b.draw(canvas)
        canvas.restore()
    }
}

class InlineLinkIconSpan(
    drawable: Drawable,
    private val iconSizePx: Int,
    private val leadingGapPx: Int,
    private val trailingGapPx: Int,
) : ImageSpan(drawable) {

    override fun getSize(
        paint: Paint,
        text: CharSequence?,
        start: Int,
        end: Int,
        fm: Paint.FontMetricsInt?,
    ): Int = leadingGapPx + iconSizePx + trailingGapPx

    override fun draw(
        canvas: Canvas,
        text: CharSequence,
        start: Int,
        end: Int,
        x: Float,
        top: Int,
        y: Int,
        bottom: Int,
        paint: Paint,
    ) {
        val b = drawable
        val fm = paint.fontMetricsInt
        val transY = ((y + fm.descent + y + fm.ascent) / 2f - b.bounds.height() / 2f)
        canvas.withTranslation(x = x + leadingGapPx, y = transY) {
            b.draw(this)
        }
    }
}