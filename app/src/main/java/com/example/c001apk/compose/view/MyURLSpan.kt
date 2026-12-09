package com.example.c001apk.compose.view

import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.text.TextPaint
import android.text.style.ClickableSpan
import android.view.View
import androidx.core.graphics.ColorUtils
import com.example.c001apk.compose.util.CoolapkLink

/**
 * Created by bggRGjQaUbCoE on 2024/6/4
 */
class MyURLSpan(
    private val mUrl: String,
    private val linkTextColor: Int,
    private val onShowTotalReply: (() -> Unit)? = null,
    private val onOpenLink: (String, String?) -> Unit,
    private val onShowImages: (String) -> Unit,
    val isHyperlink: Boolean = false,
    private val showUnderline: Boolean = isHyperlink,
    val linkGroupId: Int = 0,
) :
    ClickableSpan() {

    var isPressed: Boolean = false

    private var cachedSourceTypeface: Typeface? = null
    private var cachedMediumTypeface: Typeface? = null

    override fun onClick(widget: View) {
        val target = mUrl.trim()
        if (target.isNotEmpty()) {
            when {
                target.contains("/feed/replyList") -> onShowTotalReply?.let { it() }

                CoolapkLink.isCoolapkImageHost(target) -> onShowImages(target)

                else -> onOpenLink(target, null)
            }
        }
    }

    override fun updateDrawState(ds: TextPaint) {
        super.updateDrawState(ds)
        ds.color =
            if (isPressed) {
                ColorUtils.setAlphaComponent(
                    linkTextColor,
                    (Color.alpha(linkTextColor) * 0.7f).toInt(),
                )
            } else {
                linkTextColor
            }
        ds.isUnderlineText = showUnderline
        if (isHyperlink) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val current = ds.typeface
                val currentWeight = current?.weight ?: 400
                if (currentWeight < 500) {
                    if (cachedMediumTypeface == null || cachedSourceTypeface !== current) {
                        cachedSourceTypeface = current
                        cachedMediumTypeface =
                            Typeface.create(current, 500, current?.isItalic == true)
                    }
                    ds.typeface = cachedMediumTypeface
                }
            } else {
                ds.isFakeBoldText = true
            }
            if (isPressed) {
                ds.bgColor = ColorUtils.setAlphaComponent(linkTextColor, 36)
            }
        }
    }
}