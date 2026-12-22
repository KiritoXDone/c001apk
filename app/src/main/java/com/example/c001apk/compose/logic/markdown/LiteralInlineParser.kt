package com.example.c001apk.compose.logic.markdown

import org.commonmark.node.Text
import org.commonmark.parser.beta.InlineContentParser
import org.commonmark.parser.beta.InlineContentParserFactory
import org.commonmark.parser.beta.ParsedInline
import org.commonmark.parser.beta.Position
import org.commonmark.parser.beta.Scanner

internal object LiteralInlineParser : InlineContentParserFactory {
    private val triggers = setOf('*', ':', 'w', 'W')
    private const val URL_BOUNDARIES = "<>\"'`\\，。！？；：、（）【】《》“”‘’"

    override fun getTriggerCharacters() = triggers

    override fun create() = InlineContentParser { state ->
        val scanner = state.scanner()
        if (scanner.peek() == '*') parseNumericAsterisk(scanner) else parseBareUrl(scanner)
    }

    private fun parseNumericAsterisk(scanner: Scanner): ParsedInline? {
        // 规格和算式中的乘号不能跨数字配对成斜体。
        if (!Character.isDigit(scanner.peekPreviousCodePoint())) return null
        scanner.next()
        if (!Character.isDigit(scanner.peekCodePoint())) return null
        return ParsedInline.of(Text("*"), scanner.position())
    }

    private fun parseBareUrl(scanner: Scanner): ParsedInline? {
        val start = scanner.position()
        if (scanner.peek() == ':') {
            if (!Character.isLetter(scanner.peekPreviousCodePoint()) || !scanner.next("://")) return null
        } else {
            repeat(3) { if (!scanner.next('w') && !scanner.next('W')) return null }
            if (!scanner.next('.')) return null
        }
        if (!scanner.peek().isLetterOrDigit() && scanner.peek() != '[') return null

        val end = scanUrlEnd(scanner)
        return ParsedInline.of(Text(scanner.getSource(start, end).content), end)
    }

    private fun scanUrlEnd(scanner: Scanner): Position {
        var parentheses = 0
        var bracketStart: Position? = null
        var trailing: Position? = null
        var marker = Scanner.END
        var markerLength = 0
        while (scanner.hasNext()) {
            val c = scanner.peek()
            if (c.isWhitespace() || c in URL_BOUNDARIES) break
            when (c) {
                '(' -> parentheses++
                ')' -> if (parentheses == 0) break else parentheses--
                '[' -> bracketStart = trailing ?: scanner.position()
                ']' -> {
                    val opening = bracketStart ?: break
                    scanner.next()
                    // 保留网址中的查询参数和 IPv6 地址，跳过紧跟网址的 Markdown 链接和图片。
                    if (scanner.peek() == '(') return opening
                    bracketStart = null
                    trailing = null
                    continue
                }
                '*', '_', '~' -> {
                    // 路径段两端的同组符号属于网址，普通文件名中的单个符号不参与配对。
                    val before = scanner.position()
                    if (c == marker) {
                        repeat(markerLength) { scanner.next(c) }
                        marker = Scanner.END
                        trailing = if (markerLength == 1 && scanner.peek() == c) before else null
                    } else {
                        trailing = trailing ?: before
                        val startsSegment = scanner.peekPreviousCodePoint().toChar() in "/?#&="
                        marker = if (startsSegment) c else Scanner.END
                        markerLength = scanner.matchMultiple(c)
                    }
                    continue
                }
            }
            trailing = if (c in ".,;:!?") trailing ?: scanner.position() else null
            scanner.next()
        }
        return trailing ?: scanner.position()
    }
}
