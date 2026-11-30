package com.example.c001apk.compose.ui.component.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import com.example.c001apk.compose.ui.component.LocalPopupBackdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference

data class SelectionItem<T>(val label: String, val value: T)

// 原生 Glass 单选入口在右侧显示当前值，并由该值展开菜单。
@Composable
fun <T> SelectionListItem(
    title: String,
    value: T?,
    selections: List<SelectionItem<T>>,
    onSelected: (T) -> Unit,
    leadingImageVector: ImageVector? = null,
    enabled: Boolean = true,
) {
    val canSelect = enabled && selections.isNotEmpty()
    val selectedIndex = selections.indexOfFirst { it.value == value }
    PreferenceCard {
        GlassDropdownPreference(
            items = selections.map { it.label },
            selectedIndex = selectedIndex,
            backdrop = LocalPopupBackdrop.current?.rawBackdrop,
            modifier = if (canSelect) Modifier else Modifier.semantics(mergeDescendants = true) { disabled() },
            title = title,
            enabled = canSelect,
            startAction =
                leadingImageVector?.let { icon ->
                    { PreferenceLeadingIcon(icon, canSelect) }
                },
            onSelectedIndexChange = { index -> onSelected(selections[index].value) },
        )
    }
}
