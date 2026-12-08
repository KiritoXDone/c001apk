package com.example.c001apk.compose.logic.filter

import androidx.datastore.core.DataStore
import com.example.c001apk.compose.logic.datastore.UserPreferencesCompat
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Singleton
class ContentFilterStore @Inject constructor(private val preferences: DataStore<UserPreferencesCompat>) {
    val data = preferences.data
        .map { it.contentFilterJson }
        .distinctUntilChanged()
        .map { ContentFilterPreferences.decode(it) }
        .distinctUntilChanged()

    suspend fun update(change: (ContentFilterPreferences) -> ContentFilterPreferences) {
        preferences.updateData { current ->
            current.copy(contentFilterJson = change(ContentFilterPreferences.decode(current.contentFilterJson)).encode())
        }
    }

    suspend fun save(rule: ContentRule) = update { current ->
        current.copy(rules = current.rules.filterNot { it.id == rule.id } + rule)
    }

    suspend fun remove(id: String) = update { it.copy(rules = it.rules.filterNot { rule -> rule.id == id }) }

    suspend fun disable(id: String) = update {
        if (id.startsWith("twilight:")) it.copy(disabledTwilightRules = it.disabledTwilightRules + id)
        else it.copy(rules = it.rules.map { rule -> if (rule.id == id) rule.copy(enabled = false) else rule })
    }

    suspend fun importTwilight(candidate: TwilightRuleSet) = update { current ->
        current.twilight?.let { previous ->
            require(candidate.revision > previous.revision || candidate == previous) { "远程版本过旧或同版本内容改变，保留已有规则" }
        }
        current.copy(twilight = candidate)
    }
}
