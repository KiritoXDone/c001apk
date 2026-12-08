package com.example.c001apk.compose.logic.filter

import java.util.EnumSet

/** Literal matching only. All groups must fit in one bounded UTF-16 window in one sentence. */
internal class TwilightFilterEngine(preferences: ContentFilterPreferences) {
    private class Compiled(val rule: TwilightRule) {
        val scopes: Set<FilterScope> = EnumSet.noneOf(FilterScope::class.java).apply {
            for (scope in rule.scopes) {
                when (scope) {
                    "feed" -> add(FilterScope.FEED)
                    "comment" -> add(FilterScope.COMMENT)
                    "user" -> add(FilterScope.USER)
                }
            }
        }
        val valuesSet: Set<String> = if (rule.kind == "text") emptySet() else rule.values.toHashSet()
        val groups: List<List<String>> = if (rule.kind == "text") rule.groups.map { it.map(::normalizeFilterText) } else emptyList()
        val exceptions: List<String> = if (rule.kind == "text") rule.exceptions.map(::normalizeFilterText) else emptyList()
        val matchReason: String = "秋风 · ${rule.reason}"
        val matchKey: String = rule.key
    }

    private val rules = preferences.twilight?.rules.orEmpty()
        .filter { rule ->
            rule.key !in preferences.disabledTwilightRules &&
                (rule.level != "strict" || preferences.twilightStrict)
        }
        .map(::Compiled)

    fun match(input: FilterInput, visibleSentences: () -> List<String>): ContentFilterMatch? {
        if (rules.isEmpty()) return null
        var sanitizedSentences: List<String>? = null
        fun sentences(): List<String> =
            sanitizedSentences ?: visibleSentences().map(::maskExcludedTerms).also { sanitizedSentences = it }

        for (compiled in rules) {
            if (input.scope !in compiled.scopes) continue
            val rule = compiled.rule
            val matched = when (rule.kind) {
                "author" -> input.author != null && input.author in compiled.valuesSet
                "topic" -> input.topics.any { it in compiled.valuesSet } || input.topicIds.any { it in compiled.valuesSet }
                "text" -> sentences().any { sentence ->
                    compiled.exceptions.none(sentence::contains) && matchesGroups(sentence, compiled.groups, rule.maxDistance)
                }
                else -> false
            }
            if (matched) return ContentFilterMatch(compiled.matchKey, compiled.matchReason)
        }
        return null
    }
}

private val EXCLUDED_TERM_MASKS = EXCLUDED_TERMS.map { it to " ".repeat(it.length) }

private fun maskExcludedTerms(sentence: String): String {
    var result = sentence
    for ((term, mask) in EXCLUDED_TERM_MASKS) {
        if (result.indexOf(term) >= 0) {
            result = result.replace(term, mask)
        }
    }
    return result
}

private data class Occurrence(val start: Int, val end: Int, val group: Int)

internal fun matchesGroups(sentence: String, groups: List<List<String>>, distance: Int): Boolean {
    if (groups.isEmpty()) return false
    // 单组规则只需检查是否存在任意命中且词长满足窗口上限。
    if (groups.size == 1) {
        return groups[0].any { term -> term.length <= distance && sentence.indexOf(term) >= 0 }
    }
    for (group in groups) {
        var found = false
        for (term in group) {
            if (sentence.indexOf(term) >= 0) {
                found = true
                break
            }
        }
        if (!found) return false
    }
    val hits = ArrayList<Occurrence>()
    groups.forEachIndexed { index, terms ->
        for (term in terms) {
            var start = sentence.indexOf(term)
            while (start >= 0) {
                hits.add(Occurrence(start, start + term.length, index))
                start = sentence.indexOf(term, start + 1)
            }
        }
    }
    hits.sortBy { it.end }
    val latest = IntArray(groups.size) { -1 }
    var covered = 0
    for (hit in hits) {
        val prev = latest[hit.group]
        if (prev < 0) {
            latest[hit.group] = hit.start
            covered++
        } else if (hit.start > prev) {
            latest[hit.group] = hit.start
        }
        if (covered == latest.size) {
            var earliest = latest[0]
            for (i in 1 until latest.size) {
                if (latest[i] < earliest) earliest = latest[i]
            }
            if (hit.end - earliest <= distance) return true
        }
    }
    return false
}
