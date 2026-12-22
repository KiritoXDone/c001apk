package com.example.c001apk.compose.ui.topic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.RatingPeriod
import com.example.c001apk.compose.logic.model.RatingPoint
import com.example.c001apk.compose.logic.state.LoadingState
import com.example.c001apk.compose.ui.component.MiuixActionButton
import com.example.c001apk.compose.ui.component.MiuixTabRow
import com.example.c001apk.compose.ui.component.cards.LoadingCard
import kotlin.math.ceil
import kotlin.math.floor
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun RatingTrend(state: ProductRatingState) {
    val charts = state.trends
    val periods = RatingPeriod.entries.filter { !charts[it].isNullOrEmpty() }
    var selected by rememberSaveable { mutableStateOf(RatingPeriod.WEEK) }
    val active = selected.takeIf { it in periods } ?: periods.firstOrNull()

    RatingSection(stringResource(R.string.product_rating_trend)) {
        if (periods.size > 1) {
            MiuixTabRow(
                tabs = periods.map {
                    stringResource(
                        when (it) {
                            RatingPeriod.DAY -> R.string.product_rating_day
                            RatingPeriod.WEEK -> R.string.product_rating_week
                            RatingPeriod.MONTH -> R.string.product_rating_month
                        },
                    )
                },
                selectedTabIndex = periods.indexOf(active),
                onTabSelected = { selected = periods[it] },
                modifier = Modifier.fillMaxWidth().testTag("product_rating_period"),
            )
        }
        if (active != null) {
            TrendWindow(active, charts.getValue(active))
        }
        when (val status = state.chartState) {
            is LoadingState.Error -> LoadingCard(state = status, onClick = state::loadTrends)
            LoadingState.Loading -> if (active == null) LoadingCard(state = status)
            LoadingState.Empty, is LoadingState.Success -> if (active == null) {
                Text(stringResource(R.string.product_rating_no_trend), style = MiuixTheme.textStyles.body2)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrendWindow(period: RatingPeriod, points: List<RatingPoint>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val capacity = (maxWidth.value / (48 * LocalDensity.current.fontScale)).toInt().coerceIn(3, 7)
        var requestedPage by rememberSaveable(period, capacity, points.size) { mutableIntStateOf(0) }
        val page = requestedPage.coerceIn(0, points.lastIndex / capacity)
        val end = points.size - page * capacity
        val start = (end - capacity).coerceAtLeast(0)
        val visible = points.subList(start, end)
        var selectedIndex by rememberSaveable(period, capacity, points.size, page) {
            mutableIntStateOf(visible.lastIndex)
        }
        val selected = selectedIndex.coerceIn(visible.indices)
        val point = visible[selected]
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(point.date, style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.SemiBold)
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TrendLegend(
                    MiuixTheme.colorScheme.primary,
                    stringResource(R.string.label_rating),
                    point.score?.let { formatRating(it) } ?: "—",
                )
                TrendLegend(
                    MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    stringResource(R.string.product_rating_count),
                    point.count?.let { formatRatingCount(it) } ?: "—",
                )
            }
            TrendPlot(visible, selected) { selectedIndex = it }
            if (points.size > capacity) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MiuixActionButton(onClick = { requestedPage = page + 1 }, enabled = start > 0) {
                        Text(stringResource(R.string.product_rating_earlier))
                    }
                    MiuixActionButton(onClick = { requestedPage = page - 1 }, enabled = page > 0) {
                        Text(stringResource(R.string.product_rating_later))
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendLegend(color: Color, label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).background(color))
        Text(label, style = MiuixTheme.textStyles.footnote1)
        Text(value, style = MiuixTheme.textStyles.body2, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TrendPlot(points: List<RatingPoint>, selected: Int, onSelect: (Int) -> Unit) {
    val colors = MiuixTheme.colorScheme
    val scores = points.mapNotNull { it.score }
    val low = floor(((scores.minOrNull() ?: 0f) - 0.5f).coerceAtLeast(0f))
    val high = ceil(((scores.maxOrNull() ?: 10f) + 0.5f).coerceAtMost(10f))
    val countMax = points.maxOf { it.count ?: 0 }
    val style = MiuixTheme.textStyles.footnote1
    Row(Modifier.fillMaxWidth().height(144.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
            Text(formatRating(high), style = style, color = colors.primary)
            Text(formatRating(low), style = style, color = colors.primary)
        }
        Box(Modifier.weight(1f).fillMaxHeight()) {
            Canvas(Modifier.matchParentSize()) {
                val step = size.width / points.size
                val top = 8.dp.toPx()
                val height = size.height - 2 * top
                val bottom = top + height
                val muted = colors.onSurfaceVariantSummary
                for (i in 0..4) {
                    val y = top + i * height / 4
                    drawLine(muted.copy(alpha = 0.15f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                }
                var last: Offset? = null
                points.forEachIndexed { index, point ->
                    val x = (index + 0.5f) * step
                    val barHeight = height * (point.count ?: 0) / countMax.coerceAtLeast(1)
                    drawRect(
                        muted.copy(alpha = if (index == selected) 0.45f else 0.18f),
                        Offset(x - step * 0.23f, bottom - barHeight),
                        Size(step * 0.46f, barHeight),
                    )
                    last = point.score?.let { score ->
                        val position = Offset(x, bottom - (score - low) / (high - low) * height)
                        last?.let { drawLine(colors.primary, it, position, 2.dp.toPx()) }
                        drawCircle(colors.primary, (if (index == selected) 5.dp else 3.dp).toPx(), position)
                        position
                    }
                }
            }
            Row(Modifier.matchParentSize()) {
                points.forEachIndexed { index, point ->
                    val score = point.score?.let { formatRating(it) } ?: "—"
                    val count = point.count?.let { formatRatingCount(it) } ?: "—"
                    val label = listOf(
                        point.date,
                        stringResource(R.string.label_rating) + " " + score,
                        stringResource(R.string.product_rating_count) + " " + count,
                    ).joinToString(", ")
                    Box(
                        Modifier.weight(1f).fillMaxHeight().selectable(index == selected) { onSelect(index) }
                            .semantics { contentDescription = label },
                    )
                }
            }
        }
        Column(
            Modifier.fillMaxHeight(),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(formatRatingCount(countMax), style = style, color = colors.onSurfaceVariantSummary)
            Text("0", style = style, color = colors.onSurfaceVariantSummary)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(points.first().date, style = style, color = colors.onSurfaceVariantSummary)
        if (points.size > 1) Text(points.last().date, style = style, color = colors.onSurfaceVariantSummary)
    }
}
