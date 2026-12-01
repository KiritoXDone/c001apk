package com.example.c001apk.compose.ui.home.topic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.c001apk.compose.ui.component.LocalTabContentPadding
import com.example.c001apk.compose.ui.component.TopBarScrollEffect
import com.example.c001apk.compose.ui.component.excludeFromCollapsingTabs
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun CategorySidebar(
    state: LazyListState,
    paddingValues: PaddingValues,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    TopBarScrollEffect { state.animateScrollToItem(0) }
    LazyColumn(
        state = state,
        modifier = modifier.fillMaxHeight()
            .background(MiuixTheme.colorScheme.surface)
            .selectableGroup()
            .excludeFromCollapsingTabs(),
        contentPadding = PaddingValues(
            top = paddingValues.calculateTopPadding() +
                LocalTabContentPadding.current.calculateTopPadding(),
            bottom = paddingValues.calculateBottomPadding(),
        ),
        overscrollEffect = null,
        content = content,
    )
}

@Composable
internal fun CategorySidebarItem(
    title: String,
    isSelected: Boolean,
    isExpanded: Boolean = false,
    isChild: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
            .background(if (isSelected) colors.surfaceContainer else Color.Transparent)
            .bringIntoViewRequester(bringIntoViewRequester)
            .selectable(selected = isSelected, role = Role.Tab) {
                onClick()
                scope.launch { bringIntoViewRequester.bringIntoView() }
            }
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(3.dp).fillMaxHeight().then(
                if (isSelected) Modifier.background(colors.primary) else Modifier,
            ),
        )
        Text(
            text = title,
            modifier = Modifier.weight(1f).padding(horizontal = 6.dp, vertical = 8.dp),
            textAlign = TextAlign.Center,
            fontSize = if (isChild) 12.sp else 14.sp,
            fontWeight = if (isExpanded || isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                isSelected -> colors.primary
                isChild -> colors.onSurfaceVariantSummary
                else -> colors.onSurface
            },
        )
    }
}
