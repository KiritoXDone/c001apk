package com.example.c001apk.compose.ui.contentfilter

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.c001apk.compose.logic.filter.*
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.*
import com.example.c001apk.compose.ui.component.settings.*
import top.yukonga.miuix.kmp.basic.Text
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ContentFilterScreen(onBack: () -> Unit, onEdit: (String?) -> Unit, onRemoteRules: () -> Unit) {
    val model: ContentFilterViewModel = hiltViewModel()
    val json = LocalUserPreferences.current.contentFilterJson
    val prefs = remember(json) { ContentFilterPreferences.decode(json) }
    val rulesByKind = remember(prefs.rules) { prefs.rules.groupBy { it.kind } }
    MiuixScaffold(topBar = { MiuixTopBar(title = stringResource(R.string.settings_content_filter), navigationIcon = { BackButton(onBack) }) }) { padding ->
        LazyColumn(contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp)) {
            item(key = "local", contentType = "group") {
                PreferenceGroup(title = stringResource(R.string.filter_local)) {
                    SwitchListItem(prefs.enabled, MiuixIconVectors.filter, stringResource(R.string.filter_enable), stringResource(R.string.filter_enable_summary), enabled = !model.saving) {
                        enabled -> model.update { it.copy(enabled = enabled) }
                    }
                    SwitchListItem(
                        prefs.hideFiltered,
                        MiuixIconVectors.hide,
                        stringResource(R.string.filter_hide_content),
                        stringResource(R.string.filter_hide_content_summary),
                        enabled = !model.saving,
                    ) { hideFiltered ->
                        model.update { it.copy(hideFiltered = hideFiltered) }
                    }
                    FilterScope.entries.forEach { scope ->
                        SwitchListItem(scope in prefs.scopes, scope.icon, stringResource(scope.titleRes), enabled = !model.saving) { enabled ->
                            model.update { it.copy(scopes = if (enabled) it.scopes + scope else it.scopes - scope) }
                        }
                    }
                }
            }
            twilightRulesPreferences(prefs, model.saving, model.importMessage,
                onDetails = onRemoteRules,
                onImport = model::importTwilight, onRemove = model::removeTwilight, onUpdate = model::update)
            item(key = "personal", contentType = "group") {
                PreferenceGroup(title = stringResource(R.string.filter_personal)) {
                    BasicListItem(headlineText = stringResource(R.string.filter_add), supportingText = stringResource(R.string.filter_add_summary), onClick = { onEdit(null) })
                }
                if (prefs.rules.isEmpty()) Text(stringResource(R.string.filter_empty), Modifier.padding(24.dp), color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
            FilterKind.entries.forEach { kind ->
                val rules = rulesByKind[kind].orEmpty()
                if (rules.isNotEmpty()) item(key = kind.name, contentType = "section") { top.yukonga.miuix.kmp.basic.SmallTitle(stringResource(kind.titleRes)) }
                items(rules, key = { it.id }, contentType = { "rule" }) { rule ->
                    ContentRuleRow(rule = rule, onEdit = onEdit)
                }
            }
            item(key = "exceptions", contentType = "group") {
                PreferenceGroup(title = stringResource(R.string.filter_exceptions)) {
                    BasicListItem(headlineText = stringResource(R.string.filter_clear_exceptions), supportingText = stringResource(R.string.filter_exception_count, prefs.allowedContent.size), onClick = {
                        model.update { it.copy(allowedContent = emptySet()) }
                    }.takeIf { prefs.allowedContent.isNotEmpty() })
                }
            }
            item(key = "error", contentType = "error") { model.error?.let { Text(it, Modifier.padding(24.dp), color = MiuixTheme.colorScheme.error) } }
        }
    }
}

@Composable
private fun ContentRuleRow(rule: ContentRule, onEdit: (String?) -> Unit) {
    val stateLabel = stringResource(if (rule.enabled) R.string.filter_enabled else R.string.filter_disabled)
    val feedLabel = stringResource(FilterScope.FEED.titleRes)
    val commentLabel = stringResource(FilterScope.COMMENT.titleRes)
    val userLabel = stringResource(FilterScope.USER.titleRes)
    val supportingText = remember(rule, stateLabel, feedLabel, commentLabel, userLabel) {
        val scopes = rule.scopes.joinToString(", ") { scope ->
            when (scope) {
                FilterScope.FEED -> feedLabel
                FilterScope.COMMENT -> commentLabel
                FilterScope.USER -> userLabel
            }
        }
        "$stateLabel · $scopes · ${rule.terms.joinToString(", ")}"
    }
    BasicListItem(
        headlineText = rule.title,
        leadingImageVector = rule.kind.icon,
        supportingText = supportingText,
        onClick = { onEdit(rule.id) },
    )
}
