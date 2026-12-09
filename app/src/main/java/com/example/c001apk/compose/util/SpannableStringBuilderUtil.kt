package com.example.c001apk.compose.util

import android.content.Context
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ClickableSpan
import android.text.style.URLSpan
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.text.HtmlCompat
import com.example.c001apk.compose.view.CenteredImageSpan
import com.example.c001apk.compose.view.MyURLSpan
import java.util.regex.Pattern

/**
 * Created by bggRGjQaUbCoE on 2024/6/4
 */
object SpannableStringBuilderUtil {

    private val EMOJI_PATTERN: Pattern = Pattern.compile("\\[[^\\]]+\\]")
    private val BADGE_EMOJIS = setOf("[楼主]", "[层主]", "[置顶]")

    fun setText(
        mContext: Context,
        text: String,
        size: Float,
        linkTextColor: Int,
        onShowTotalReply: (() -> Unit)? = null,
        onOpenLink: (String, String?) -> Unit,
        onShowImages: (String) -> Unit,
    ): SpannableStringBuilder {
        val htmlSource = if ('\n' in text) text.replace("\n", "<br/>") else text
        val mess = HtmlCompat.fromHtml(
            htmlSource,
            HtmlCompat.FROM_HTML_MODE_COMPACT,
        )
        val builder = SpannableStringBuilder(mess)
        val urls = builder.getSpans(
            0, mess.length,
            URLSpan::class.java,
        )
        urls.forEach {
            val myURLSpan =
                MyURLSpan(
                    it.url,
                    linkTextColor,
                    onShowTotalReply,
                    onOpenLink,
                    onShowImages,
                )
            builder.setSpan(
                myURLSpan,
                builder.getSpanStart(it),
                builder.getSpanEnd(it),
                builder.getSpanFlags(it),
            )
            builder.removeSpan(it)
        }
        if (builder.contains("://")) {
            CoolapkLink.findPlainUrls(builder).forEach { (range, url) ->
                val start = range.first
                val end = range.last + 1
                if (builder.getSpans(start, end, ClickableSpan::class.java).isEmpty()) {
                    builder.setSpan(
                        MyURLSpan(
                            url,
                            linkTextColor,
                            onShowTotalReply,
                            onOpenLink,
                            onShowImages,
                        ),
                        start,
                        end,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                }
            }
        }
        if (CookieUtil.showEmoji && '[' in builder) {
            val matcher = EMOJI_PATTERN.matcher(builder)
            val emojiSize = (size * 1.3).toInt()
            val badgeWidth = (size * 2).toInt()
            val badgeHeight = size.toInt()
            while (matcher.find()) {
                val group = matcher.group()
                EmojiUtils.emojiMap[group]?.let {
                    AppCompatResources.getDrawable(mContext, it)?.mutate()?.let { emoji ->
                        if (group == "[图片]")
                            DrawableCompat.setTint(emoji, linkTextColor)

                        if (group in BADGE_EMOJIS) {
                            emoji.setBounds(0, 0, badgeWidth, badgeHeight)
                            DrawableCompat.setTint(emoji, linkTextColor)
                        } else
                            emoji.setBounds(0, 0, emojiSize, emojiSize)
                        val imageSpan = CenteredImageSpan(emoji, emojiSize, group)
                        builder.setSpan(
                            imageSpan,
                            matcher.start(),
                            matcher.end(),
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
                        )
                    }
                }
            }
        }
        return builder
    }

}