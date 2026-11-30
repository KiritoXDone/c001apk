package com.example.c001apk.compose.ui.follow

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.component.MiuixActionButton
import com.example.c001apk.compose.ui.component.MiuixTabRow
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text

@Composable
internal fun LocalFollowSourceTabs(
    selectedFilter: LocalFollowSourceFilter,
    onSelectFilter: (LocalFollowSourceFilter) -> Unit,
) {
    val filters = LocalFollowSourceFilter.entries
    val labels = filters.map { filter ->
        stringResource(
            when (filter) {
                LocalFollowSourceFilter.ALL -> R.string.label_all
                LocalFollowSourceFilter.USER -> R.string.label_user
                LocalFollowSourceFilter.TOPIC -> R.string.label_topic
                LocalFollowSourceFilter.DEVICE -> R.string.label_device
            },
        )
    }
    MiuixTabRow(
        tabs = labels,
        selectedTabIndex = selectedFilter.ordinal,
        onTabSelected = { onSelectFilter(filters[it]) },
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).testTag("local_follow_sources"),
    )
}

@Composable
internal fun LocalFollowWarning(message: String, onRetry: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        BasicComponent(title = message, endActions = {
            MiuixActionButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
        })
    }
}
