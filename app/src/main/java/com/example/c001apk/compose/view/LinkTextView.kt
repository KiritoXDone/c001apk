package com.example.c001apk.compose.view

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.Selection
import android.text.Spannable
import android.text.TextUtils
import android.text.method.LinkMovementMethod
import android.text.method.Touch
import android.text.style.ClickableSpan
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.widget.TextView
import com.example.c001apk.compose.ui.theme.DefaultFontScale
import com.example.c001apk.compose.util.CookieUtil
import com.example.c001apk.compose.util.SpannableStringBuilderUtil

//https://stackoverflow.com/questions/8558732
class LinkTextView : androidx.appcompat.widget.AppCompatTextView {

    override fun getHighlightColor(): Int {
        return Color.TRANSPARENT
    }

    private var dontConsumeNonUrlClicks = true
    var linkHit = false
    private var trackingLink = false
    private var pressedLinkSpans: List<MyURLSpan> = emptyList()

    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) :
            super(context, attrs, defStyleAttr)

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        linkHit = false
        val res = super.onTouchEvent(event)
        if (!dontConsumeNonUrlClicks) return res
        return when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                trackingLink = linkHit
                linkHit
            }
            MotionEvent.ACTION_MOVE -> trackingLink
            MotionEvent.ACTION_UP -> {
                clearPressedLink()
                val handled = linkHit || trackingLink
                trackingLink = false
                handled
            }
            MotionEvent.ACTION_CANCEL -> {
                clearPressedLink()
                trackingLink = false
                false
            }
            else -> linkHit
        }
    }

    class LocalLinkMovementMethod(private val isReply: Boolean) : LinkMovementMethod() {
        override fun onTouchEvent(
            widget: TextView,
            buffer: Spannable, event: MotionEvent
        ): Boolean {
            val action = event.action
            if (action == MotionEvent.ACTION_UP ||
                action == MotionEvent.ACTION_DOWN
            ) {
                val layout = widget.layout ?: return Touch.onTouchEvent(widget, buffer, event)
                var x = event.x.toInt()
                var y = event.y.toInt()
                x -= widget.totalPaddingLeft
                y -= widget.totalPaddingTop
                x += widget.scrollX
                y += widget.scrollY
                val isOutOfLineBounds: Boolean = if (y < 0 || y > layout.height) {
                    true
                } else {
                    val line = layout.getLineForVertical(y)
                    (x < layout.getLineLeft(line) || x > layout.getLineRight(line))
                }
                if (isOutOfLineBounds) {
                    if (widget is LinkTextView) widget.clearPressedLink()
                    Selection.removeSelection(buffer)
                    return Touch.onTouchEvent(widget, buffer, event)
                }
                val line = layout.getLineForVertical(y)
                val off = layout.getOffsetForHorizontal(line, x.toFloat())
                val link = buffer.getSpans(
                    off, off, ClickableSpan::class.java
                )
                if (link.isNotEmpty()) {
                    if (action == MotionEvent.ACTION_UP) {
                        if (widget is LinkTextView) widget.clearPressedLink()
                        link[0].onClick(widget)
                    } else {
                        if (widget is LinkTextView) {
                            (link[0] as? MyURLSpan)?.let { widget.setPressedLink(buffer, it) }
                        }
                    }
                    val linkText =
                        buffer.substring(buffer.getSpanStart(link[0]), buffer.getSpanEnd(link[0]))
                    if (widget is LinkTextView) {
                        widget.linkHit = if (isReply) true else linkText != "查看更多"
                    }
                    return true
                } else {
                    if (widget is LinkTextView) widget.clearPressedLink()
                    Selection.removeSelection(buffer)
                    return Touch.onTouchEvent(widget, buffer, event)
                }
            }
            return super.onTouchEvent(widget, buffer, event)
        }

        companion object {
            private var sInstance: LocalLinkMovementMethod? = null
            private var rInstance: LocalLinkMovementMethod? = null
            val instance: LocalLinkMovementMethod?
                get() {
                    if (sInstance == null) sInstance = LocalLinkMovementMethod(false)
                    return sInstance
                }

            val instanceR: LocalLinkMovementMethod?
                get() {
                    if (rInstance == null) rInstance = LocalLinkMovementMethod(true)
                    return rInstance
                }
        }
    }

    private var boundIsReply: Boolean? = null
    private var boundTextSizeSp: Float = Float.NaN
    private var boundIsBold: Boolean? = null
    private var boundLineSpacingMultiplier: Float = Float.NaN
    private var boundMaxLines: Int? = null
    private var boundEllipsize: TextUtils.TruncateAt? = null
    private var boundTextColor: Int? = null
    private var boundRawText: String? = null
    private var boundLinkColor: Int = 0
    private var boundRenderedTextSizePx: Float = Float.NaN
    private var boundShowEmoji: Boolean? = null

    private var currentOnShowTotalReply: (() -> Unit)? = null
    private var currentOnOpenLink: (String, String?) -> Unit = { _, _ -> }
    private var currentOnShowImages: (String) -> Unit = {}

    fun setPressedLink(buffer: Spannable, target: MyURLSpan) {
        clearPressedLink()
        val matched =
            if (target.linkGroupId != 0) {
                buffer
                    .getSpans(0, buffer.length, MyURLSpan::class.java)
                    .filter { it.linkGroupId == target.linkGroupId }
            } else {
                listOf(target)
            }
        if (matched.isEmpty()) return
        matched.forEach { it.isPressed = true }
        pressedLinkSpans = matched
        invalidate()
    }

    fun clearPressedLink() {
        if (pressedLinkSpans.isEmpty()) return
        pressedLinkSpans.forEach { it.isPressed = false }
        pressedLinkSpans = emptyList()
        invalidate()
    }

    fun resetForReuse() {
        clearPressedLink()
        linkHit = false
        trackingLink = false
        boundRawText = null
        boundShowEmoji = null
        currentOnShowTotalReply = null
        currentOnOpenLink = { _, _ -> }
        currentOnShowImages = {}
        text = null
    }

    fun setStyle(
        isBold: Boolean,
        lineSpacingMultiplier: Float,
        maxLines: Int?,
        ellipsize: TextUtils.TruncateAt,
        textColor: Int,
    ) {
        if (boundIsBold != isBold) {
            boundIsBold = isBold
            setTypeface(null, if (isBold) Typeface.BOLD else Typeface.NORMAL)
        }
        if (boundLineSpacingMultiplier != lineSpacingMultiplier) {
            boundLineSpacingMultiplier = lineSpacingMultiplier
            setLineSpacing(0.0f, lineSpacingMultiplier)
        }
        val resolvedMaxLines = maxLines ?: Int.MAX_VALUE
        val resolvedEllipsize = if (maxLines != null) ellipsize else null
        if (boundMaxLines != resolvedMaxLines || boundEllipsize != resolvedEllipsize) {
            boundMaxLines = resolvedMaxLines
            boundEllipsize = resolvedEllipsize
            this.maxLines = resolvedMaxLines
            this.ellipsize = resolvedEllipsize
        }
        if (boundTextColor != textColor) {
            boundTextColor = textColor
            setTextColor(textColor)
        }
    }

    fun setParams(
        isReply: Boolean = false,
        size: Float,
        fontScale: Float,
    ) {
        if (boundIsReply != isReply) {
            boundIsReply = isReply
            movementMethod =
                if (isReply) LocalLinkMovementMethod.instanceR else LocalLinkMovementMethod.instance
        }
        val scaledSize = size * fontScale * DefaultFontScale
        if (boundTextSizeSp != scaledSize) {
            boundTextSizeSp = scaledSize
            setTextSize(TypedValue.COMPLEX_UNIT_SP, scaledSize)
        }
    }

    fun setSpText(
        text: String,
        color: Int,
        onShowTotalReply: (() -> Unit)? = null,
        onOpenLink: (String, String?) -> Unit,
        onShowImages: (String) -> Unit,
    ) {
        currentOnShowTotalReply = onShowTotalReply
        currentOnOpenLink = onOpenLink
        currentOnShowImages = onShowImages
        val showEmoji = CookieUtil.showEmoji
        val currentSizePx = textSize
        // 内容与排版参数未变化时直接复用已有 Spannable，跳过 HTML 解析与 View 重排。
        if (
            boundRawText == text &&
                boundLinkColor == color &&
                boundRenderedTextSizePx == currentSizePx &&
                boundShowEmoji == showEmoji
        ) {
            return
        }
        boundRawText = text
        boundLinkColor = color
        boundRenderedTextSizePx = currentSizePx
        boundShowEmoji = showEmoji
        val spText = SpannableStringBuilderUtil.setText(
            context,
            text,
            currentSizePx,
            color,
            { currentOnShowTotalReply?.invoke() },
            { url, title -> currentOnOpenLink(url, title) },
            { url -> currentOnShowImages(url) },
        )
        setText(spText)
    }

}
