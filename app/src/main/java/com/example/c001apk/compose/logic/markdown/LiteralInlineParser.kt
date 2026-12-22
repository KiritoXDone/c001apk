package com.example.c001apk.compose.logic.markdown

import org.commonmark.node.Text
import org.commonmark.parser.beta.InlineContentParser
import org.commonmark.parser.beta.InlineContentParserFactory
import org.commonmark.parser.beta.ParsedInline

internal object LiteralInlineParser : InlineContentParserFactory {
    override fun getTriggerCharacters() = setOf('*')

    override fun create() = InlineContentParser { state ->
        val scanner = state.scanner()
        // 规格和算式中的乘号不能跨数字配对成斜体。
        if (
            Character.isDigit(scanner.peekPreviousCodePoint()) &&
                scanner.next('*') &&
                Character.isDigit(scanner.peekCodePoint())
        ) {
            ParsedInline.of(Text("*"), scanner.position())
        } else {
            ParsedInline.none()
        }
    }
}
