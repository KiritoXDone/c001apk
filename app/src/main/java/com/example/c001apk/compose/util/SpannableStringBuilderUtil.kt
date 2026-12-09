package com.example.c001apk.compose.util

import android.content.Context
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ClickableSpan
import android.text.style.URLSpan
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.text.HtmlCompat
import com.example.c001apk.compose.R
import com.example.c001apk.compose.view.CenteredImageSpan
import com.example.c001apk.compose.view.InlineLinkIconSpan
import com.example.c001apk.compose.view.MyURLSpan
import java.util.regex.Pattern

/**
 * Created by bggRGjQaUbCoE on 2024/6/4
 */
object SpannableStringBuilderUtil {

    private val EMOJI_PATTERN: Pattern = Pattern.compile("\\[[^\\]]+\\]")
    private val BADGE_EMOJIS = setOf("[楼主]", "[层主]", "[置顶]")
    private const val LINK_ICON_PREFIX = "\uFFFC\u2060"

    private data class HighlightedLinkEntry(
        val url: String,
        val start: Int,
        val end: Int,
        val flags: Int,
        val span: MyURLSpan,
    )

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
        val highlightedLinks = mutableListOf<HighlightedLinkEntry>()
        val urls = builder.getSpans(
            0, mess.length,
            URLSpan::class.java,
        )
        urls.forEach {
            val start = builder.getSpanStart(it)
            val end = builder.getSpanEnd(it)
            val flags = builder.getSpanFlags(it)
            val displayText = if (start in 0..end && end <= builder.length) {
                builder.subSequence(start, end).toString()
            } else {
                ""
            }
            val isHyperlink =
                CoolapkLink.isHighlightedHyperlink(it.url, displayText) &&
                    !displayText.trim().startsWith("[图片]")
            val myURLSpan =
                MyURLSpan(
                    mUrl = it.url,
                    linkTextColor = linkTextColor,
                    onShowTotalReply = onShowTotalReply,
                    onOpenLink = onOpenLink,
                    onShowImages = onShowImages,
                    isHyperlink = isHyperlink,
                )
            builder.setSpan(myURLSpan, start, end, flags)
            builder.removeSpan(it)
            if (isHyperlink && start in 0 until end) {
                highlightedLinks.add(HighlightedLinkEntry(it.url, start, end, flags, myURLSpan))
            }
        }
        if (builder.contains("://")) {
            CoolapkLink.findPlainUrls(builder).forEach { (range, url) ->
                val start = range.first
                val end = range.last + 1
                if (builder.getSpans(start, end, ClickableSpan::class.java).isEmpty()) {
                    val displayText = builder.subSequence(start, end).toString()
                    val isHyperlink = CoolapkLink.isHighlightedHyperlink(url, displayText)
                    val myURLSpan =
                        MyURLSpan(
                            mUrl = url,
                            linkTextColor = linkTextColor,
                            onShowTotalReply = onShowTotalReply,
                            onOpenLink = onOpenLink,
                            onShowImages = onShowImages,
                            isHyperlink = isHyperlink,
                        )
                    builder.setSpan(myURLSpan, start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    if (isHyperlink && start in 0 until end) {
                        highlightedLinks.add(
                            HighlightedLinkEntry(
                                url,
                                start,
                                end,
                                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
                                myURLSpan,
                            ),
                        )
                    }
                }
            }
        }
        if (highlightedLinks.isNotEmpty()) {
            val iconSizePx = (size * 0.92f).toInt().coerceAtLeast(1)
            val leadingGapUnitPx = (size * 0.14f).toInt().coerceAtLeast(1)
            val trailingGapPx = (size * 0.18f).toInt().coerceAtLeast(1)
            // 从后往前插入或替换图标占位符，避免前置偏移影响后续链接区间。
            highlightedLinks
                .sortedByDescending { it.start }
                .forEachIndexed { index, entry ->
                    val linkIcon =
                        AppCompatResources.getDrawable(mContext, R.drawable.ic_link)?.mutate()
                            ?: return@forEachIndexed
                    linkIcon.setBounds(0, 0, iconSizePx, iconSizePx)
                    DrawableCompat.setTint(linkIcon, linkTextColor)

                    val groupId = index + 1
                    val start = builder.getSpanStart(entry.span)
                    val end = builder.getSpanEnd(entry.span)
                    if (start !in 0 until end) return@forEachIndexed
                    val label = builder.subSequence(start, end)
                    val redundantPrefixLen = CoolapkLink.linkLabelPrefixLength(label)
                    val leadingGapPx =
                        if (start > 0 && !builder[start - 1].isWhitespace()) leadingGapUnitPx
                        else 0

                    builder.removeSpan(entry.span)
                    val prefixLen = LINK_ICON_PREFIX.length
                    val newEnd =
                        if (redundantPrefixLen > 0) {
                            var trimEnd = start + redundantPrefixLen
                            while (trimEnd < end && builder[trimEnd] == ' ') trimEnd++
                            builder.replace(start, trimEnd, LINK_ICON_PREFIX)
                            end - (trimEnd - start) + prefixLen
                        } else {
                            builder.insert(start, LINK_ICON_PREFIX)
                            end + prefixLen
                        }
                    builder.setSpan(
                        InlineLinkIconSpan(linkIcon, iconSizePx, leadingGapPx, trailingGapPx),
                        start,
                        start + 1,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                    // 图标段不画下划线，文本段保留下划线，两端共用同一分组与点击行为。
                    builder.setSpan(
                        MyURLSpan(
                            mUrl = entry.url,
                            linkTextColor = linkTextColor,
                            onShowTotalReply = onShowTotalReply,
                            onOpenLink = onOpenLink,
                            onShowImages = onShowImages,
                            isHyperlink = true,
                            showUnderline = false,
                            linkGroupId = groupId,
                        ),
                        start,
                        start + prefixLen,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                    builder.setSpan(
                        MyURLSpan(
                            mUrl = entry.url,
                            linkTextColor = linkTextColor,
                            onShowTotalReply = onShowTotalReply,
                            onOpenLink = onOpenLink,
                            onShowImages = onShowImages,
                            isHyperlink = true,
                            showUnderline = true,
                            linkGroupId = groupId,
                        ),
                        start + prefixLen,
                        newEnd,
                        entry.flags,
                    )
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