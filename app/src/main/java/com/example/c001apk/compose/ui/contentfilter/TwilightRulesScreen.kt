package com.example.c001apk.compose.ui.contentfilter

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.logic.filter.ContentFilterPreferences
import com.example.c001apk.compose.logic.filter.FilterKind
import com.example.c001apk.compose.logic.filter.TwilightRule
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.BackButton
import com.example.c001apk.compose.ui.component.MiuixScaffold
import com.example.c001apk.compose.ui.component.MiuixTopBar
import com.example.c001apk.compose.ui.component.settings.SwitchListItem
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun TwilightRulesScreen(onBack: () -> Unit) {
    val model: ContentFilterViewModel = hiltViewModel()
    val json = LocalUserPreferences.current.contentFilterJson
    val prefs = remember(json) { ContentFilterPreferences.decode(json) }
    val snapshot = prefs.twilight
    MiuixScaffold(topBar = { MiuixTopBar(title = stringResource(R.string.twilight_rules_title), navigationIcon = { BackButton(onBack) }) }) { padding ->
        LazyColumn(contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp)) {
            item(key = "header", contentType = "header") {
                Text(if (snapshot == null) stringResource(R.string.twilight_empty) else stringResource(R.string.twilight_version, snapshot.revision, snapshot.rules.size),
                    Modifier.padding(24.dp), color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
            items(snapshot?.rules.orEmpty(), key = { it.key }, contentType = { "rule" }) { rule ->
                TwilightRuleRow(
                    rule = rule,
                    checked = rule.key !in prefs.disabledTwilightRules,
                    enabled = !model.saving,
                    onCheckedChange = { enabled ->
                        model.update { it.copy(disabledTwilightRules = if (enabled) it.disabledTwilightRules - rule.key else it.disabledTwilightRules + rule.key) }
                    },
                )
            }
            item(key = "error", contentType = "error") {
                model.error?.let { Text(it, Modifier.padding(24.dp), color = MiuixTheme.colorScheme.error) }
            }
        }
    }
}

@Composable
private fun TwilightRuleRow(
    rule: TwilightRule,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val feedLabel = stringResource(R.string.label_feed)
    val commentLabel = stringResource(R.string.label_comment)
    val userCardLabel = stringResource(R.string.label_user_card)
    val andSeparator = stringResource(R.string.filter_and)
    val levelLabel = stringResource(if (rule.level == "strict") R.string.filter_strict else R.string.filter_standard)
    val distanceLabel = if (rule.kind == "text") stringResource(R.string.filter_distance, rule.maxDistance) else null
    val exceptionsText = remember(rule.exceptions) {
        if (rule.exceptions.isNotEmpty()) rule.exceptions.joinToString(", ") else null
    }
    val exceptionsLabel = exceptionsText?.let { stringResource(R.string.filter_exception_terms, it) }
    val summary = remember(rule, feedLabel, commentLabel, userCardLabel, andSeparator, levelLabel, distanceLabel, exceptionsLabel) {
        val scopes = rule.scopes.joinToString(", ") {
            when (it) {
                "feed" -> feedLabel
                "comment" -> commentLabel
                else -> userCardLabel
            }
        }
        val matching = if (rule.kind == "text") {
            rule.groups.joinToString(andSeparator) { it.joinToString(" / ") }
        } else {
            rule.values.joinToString(", ")
        }
        listOfNotNull("$levelLabel · $scopes", matching, distanceLabel, exceptionsLabel).joinToString("\n")
    }
    val kind = remember(rule.kind) { FilterKind.valueOf(rule.kind.uppercase(Locale.ROOT)) }
    SwitchListItem(checked, kind.icon, rule.reason, summary, enabled = enabled, onValueChanged = onCheckedChange)
}
