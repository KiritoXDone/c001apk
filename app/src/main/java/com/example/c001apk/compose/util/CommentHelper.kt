package com.example.c001apk.compose.util

import android.content.Context
import android.text.Editable
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import androidx.appcompat.content.res.AppCompatResources
import com.example.c001apk.compose.view.CenteredImageSpan
import java.util.regex.Pattern

class EmojiTextWatcher(
    private val context: Context,
    private val size: Float,
    private val primary: Int,
    private val onAfterTextChanged: (() -> Unit)? = null,
) : TextWatcher {

    private var pendingRange: EditableReplaceRange? = null
    private var isApplyingSpans = false

    companion object {
        private val AT_PATTERN = Pattern.compile("@[\\w\\-._]+")
        private val TAG_PATTERN = Pattern.compile("#[^# @]+#")
        private val EMOJI_PATTERN = Pattern.compile("\\[[^\\]]+\\]")
    }

    override fun afterTextChanged(editable: Editable) {
        val pending = pendingRange
        if (pending != null && !isApplyingSpans) {
            val start = pending.start.coerceIn(0, editable.length)
            val end = pending.end.coerceIn(start, editable.length)
            pendingRange = null
            isApplyingSpans = true
            try {
                if (end > start) {
                    setEmoticonSpan(editable, EMOJI_PATTERN, start, end)
                    tintPatternColor(editable, AT_PATTERN, start, end)
                    tintPatternColor(editable, TAG_PATTERN, start, end)
                }
            } finally {
                isApplyingSpans = false
            }
        }
        onAfterTextChanged?.let { it() }
    }

    override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}

    override fun onTextChanged(
        charSequence: CharSequence,
        start: Int,
        before: Int,
        count: Int,
    ) {
        if (isApplyingSpans) return
        pendingRange = mergeEditableChangeRange(pendingRange, start, before, count)
    }

    private fun tintPatternColor(spannable: Spannable, pattern: Pattern, start: Int, total: Int) {
        val region = pattern.matcher(spannable).region(start, total)
        while (region.find()) {
            val matchStart = region.start()
            val matchEnd = matchStart + region.group().length
            if (hasExactSpan(spannable, matchStart, matchEnd, ForegroundColorSpan::class.java)) {
                continue
            }
            spannable.setSpan(
                ForegroundColorSpan(primary),
                matchStart,
                matchEnd,
                33,
            )
        }
    }

    private fun setEmoticonSpan(spannable: Spannable, pattern: Pattern, start: Int, total: Int) {
        // 整段替换时旧图片可能保留在原区间，按替换后的表情码重新生成。
        spannable.getSpans(start, total, CenteredImageSpan::class.java).forEach(spannable::removeSpan)
        val matcher = pattern.matcher(spannable).region(start, total)
        while (matcher.find()) {
            val group = matcher.group()
            val matchStart = matcher.start()
            val matchEnd = matcher.end()
            EmojiUtils.emojiMap[group]?.let {
                AppCompatResources.getDrawable(context, it)?.let { emoji ->
                    if (group in listOf("[楼主]", "[层主]", "[置顶]"))
                        emoji.setBounds(0, 0, (size * 2).toInt(), size.toInt())
                    else emoji.setBounds(0, 0, (size * 1.4).toInt(), (size * 1.4).toInt())
                    val imageSpan = CenteredImageSpan(emoji, (size * 1.4).toInt(), group)
                    spannable.setSpan(
                        imageSpan,
                        matchStart,
                        matchEnd,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                }
            }
        }
    }

    private fun hasExactSpan(
        spannable: Spannable,
        start: Int,
        end: Int,
        type: Class<*>,
    ): Boolean =
        spannable.getSpans(start, end, type).any {
            spannable.getSpanStart(it) == start && spannable.getSpanEnd(it) == end
        }
}

object FastDeleteAtUserKeyListener : View.OnKeyListener {
    override fun onKey(view: View, keyCode: Int, keyEvent: KeyEvent): Boolean {
        val editText = view as EditText
        if (keyCode == KeyEvent.KEYCODE_DEL && keyEvent.action == KeyEvent.ACTION_DOWN) {
            if (removeFastDelete(editText)) {
                return true
            }

            val text = editText.text
            val selectionStart = editText.selectionStart
            if (selectionStart <= 0) {
                return false
            }
            val charAt = text[selectionStart - 1]
            if (charAt != ' ' && charAt != ':' || selectionStart != editText.selectionEnd) {
                return false
            }
            val lastIndexOfAt = lastIndexOfAt(text, selectionStart)
            val lastIndexOfTopicStart = lastIndexOfTopicStart(text, selectionStart)
            if (lastIndexOfAt >= 0 && lastIndexOfAt > lastIndexOfTopicStart) {
                val cArr = CharArray(selectionStart - lastIndexOfAt)
                android.text.TextUtils.getChars(text, lastIndexOfAt, selectionStart, cArr, 0)
                if (!AT_PATTERN.matcher(String(cArr)).matches()) {
                    return false
                }
                text.delete(lastIndexOfAt, selectionStart)
                return true
            }
            if (lastIndexOfTopicStart >= 0 && lastIndexOfTopicStart > lastIndexOfAt) {
                val cArr2 = CharArray(selectionStart - lastIndexOfTopicStart)
                android.text.TextUtils.getChars(
                    text,
                    lastIndexOfTopicStart,
                    selectionStart,
                    cArr2,
                    0,
                )
                if (TAG_PATTERN.matcher(String(cArr2)).matches()) {
                    text.delete(lastIndexOfTopicStart, selectionStart)
                    return true
                }
            }
        }
        return false
    }

    private fun lastIndexOfAt(editable: Editable, i: Int): Int {
        for (i2 in i - 1 downTo 0) {
            if (editable[i2] == '@') {
                return i2
            }
        }
        return -1
    }

    private fun lastIndexOfTopicStart(editable: Editable, i: Int): Int {
        var i2 = 0
        for (i3 in i - 1 downTo 0) {
            if (editable[i3] == '#') {
                i2++
            }
            if (i2 == 2) {
                return i3
            }
        }
        return -1
    }

    private fun removeFastDelete(editText: EditText): Boolean {
        val spannableStringBuilder = editText.text as SpannableStringBuilder
        var selectionStart = editText.selectionStart
        val selectionEnd = editText.selectionEnd
        if (selectionEnd == selectionStart && selectionStart > 0) {
            selectionStart--
        }
        var z = false
        for (fastDeleteSpan in
            spannableStringBuilder.getSpans(
                selectionStart,
                selectionEnd,
                FastDeleteSpan::class.java,
            ) as Array<FastDeleteSpan?>) {
            val spanStart = spannableStringBuilder.getSpanStart(fastDeleteSpan)
            val spanEnd = spannableStringBuilder.getSpanEnd(fastDeleteSpan)
            spannableStringBuilder.delete(spanStart, spanEnd)
            spannableStringBuilder.removeSpan(fastDeleteSpan)
            if (spanEnd == selectionEnd) {
                z = true
            }
        }
        return z
    }

    val AT_PATTERN = Pattern.compile("@[\\w\\-._]+[\\s:]")
    val TAG_PATTERN = Pattern.compile("#[^# @]+#\\s")

    class FastDeleteSpan
}

internal data class EditableReplaceRange(val start: Int, val end: Int)

internal fun mergeEditableChangeRange(
    current: EditableReplaceRange?,
    start: Int,
    before: Int,
    count: Int,
): EditableReplaceRange? {
    val delta = count - before
    val editOldEnd = start + before
    val editNewEnd = start + count
    if (current == null) {
        return if (count > 0) EditableReplaceRange(start, editNewEnd) else null
    }
    val adjustedStart = when {
        editOldEnd <= current.start -> (current.start + delta).coerceAtLeast(0)
        start < current.start -> start
        else -> current.start
    }
    val adjustedEnd = when {
        editOldEnd <= current.end -> (current.end + delta).coerceAtLeast(adjustedStart)
        start < current.end -> editNewEnd.coerceAtLeast(adjustedStart)
        else -> current.end
    }
    val mergedStart = if (count > 0) minOf(adjustedStart, start) else adjustedStart
    val mergedEnd = if (count > 0) maxOf(adjustedEnd, editNewEnd) else adjustedEnd
    return if (mergedEnd > mergedStart) EditableReplaceRange(mergedStart, mergedEnd) else null
}

// 未获焦或反向选区时归一化半开替换区间，避免 Editable.replace 越界崩溃。
internal fun resolveEditableReplaceRange(
    length: Int,
    selectionStart: Int,
    selectionEnd: Int,
): EditableReplaceRange {
    val safeLength = length.coerceAtLeast(0)
    if (selectionStart < 0 && selectionEnd < 0) {
        return EditableReplaceRange(safeLength, safeLength)
    }
    val rawStart = (if (selectionStart >= 0) selectionStart else selectionEnd).coerceIn(0, safeLength)
    val rawEnd = (if (selectionEnd >= 0) selectionEnd else selectionStart).coerceIn(0, safeLength)
    return EditableReplaceRange(minOf(rawStart, rawEnd), maxOf(rawStart, rawEnd))
}

internal fun resolveCursorAfterReplace(
    beforeLength: Int,
    afterLength: Int,
    range: EditableReplaceRange,
): Int {
    val safeAfterLength = afterLength.coerceAtLeast(0)
    val replacedLength = (range.end - range.start).coerceAtLeast(0)
    val insertedLength = (safeAfterLength - (beforeLength.coerceAtLeast(0) - replacedLength)).coerceAtLeast(0)
    return (range.start + insertedLength).coerceIn(0, safeAfterLength)
}

internal fun EditText.replaceSelectionText(text: CharSequence) {
    val editable = editableText ?: return
    val beforeLength = editable.length
    val range = resolveEditableReplaceRange(beforeLength, selectionStart, selectionEnd)
    // 替换前先收拢选区以关闭选择手柄，避免后续设 span 触发旧 WordIterator 越界崩溃。
    if (selectionStart != selectionEnd) {
        setSelection(range.start)
    }
    editable.replace(range.start, range.end, text)
    setSelection(resolveCursorAfterReplace(beforeLength, editable.length, range))
}
