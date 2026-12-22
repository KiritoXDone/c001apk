package com.example.c001apk.compose.ui.topic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.ProductRating
import com.example.c001apk.compose.logic.model.RatingAudience
import com.example.c001apk.compose.logic.model.RatingCommentFilter
import com.example.c001apk.compose.logic.model.RatingFilter
import com.example.c001apk.compose.logic.model.RatingRecord
import com.example.c001apk.compose.logic.state.FooterState
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.FooterCard
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.MiuixNavigationSheet
import com.example.c001apk.compose.ui.component.MiuixTabRow
import java.text.NumberFormat
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ProductRatingEntry(rating: ProductRating, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().testTag("product_rating_entry")
            .squircleClip(14.dp).background(colors.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            formatRating(rating.score),
            style = MiuixTheme.textStyles.title3,
            fontWeight = FontWeight.Bold,
            color = colors.primary,
        )
        Text(
            audienceLabel(rating.audience),
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.body2,
        )
        Text(
            stringResource(R.string.product_rating_details),
            style = MiuixTheme.textStyles.footnote1,
            color = colors.onSurfaceVariantSummary,
        )
        Icon(MiuixIconVectors.chevronForward, null, Modifier.size(16.dp), tint = colors.onSurfaceVariantSummary)
    }
}

@Composable
internal fun ProductRatingSheet(
    title: String,
    state: ProductRatingState,
    onDismiss: () -> Unit,
    onViewUser: (String) -> Unit,
    onViewFeed: (String) -> Unit,
) {
    LaunchedEffect(state) { state.open() }
    MiuixNavigationSheet(onDismissRequest = onDismiss) { dismiss ->
        Column(
            Modifier.fillMaxSize().testTag("product_rating_sheet"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title.ifBlank { stringResource(R.string.product_rating_details) },
                    modifier = Modifier.weight(1f),
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = dismiss) {
                    Icon(MiuixIconVectors.close1, stringResource(R.string.action_close), Modifier.size(20.dp))
                }
            }
            if (state.ratings.size > 1) {
                MiuixTabRow(
                    tabs = state.ratings.map { audienceLabel(it.audience) },
                    selectedTabIndex = state.selectedIndex,
                    onTabSelected = state::selectAudience,
                    modifier = Modifier.widthIn(max = 680.dp).padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("product_rating_audience"),
                )
            }
            key(state.selectedIndex) {
                RatingList(state, onViewUser, onViewFeed)
            }
        }
    }
}

@Composable
private fun RatingList(
    state: ProductRatingState,
    onViewUser: (String) -> Unit,
    onViewFeed: (String) -> Unit,
) {
    val rating = state.selectedRating
    val records = state.records
    LazyColumn(
        Modifier.widthIn(max = 680.dp).fillMaxSize().testTag("product_rating_list"),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp, top = 10.dp,
            bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
        ),
    ) {
        item("distribution") { RatingDistribution(rating) }
        if (rating.aspects.isNotEmpty()) {
            item("aspects") {
                RatingSection(stringResource(R.string.product_rating_aspects)) {
                    rating.aspects.forEach { aspect ->
                        RatingMeter(aspect.name, aspect.score / 10, formatRating(aspect.score))
                    }
                }
            }
        }
        item("trends") { RatingTrend(state) }
        item("filters") {
            SectionTitle(stringResource(R.string.product_rating_records))
            RatingFilters(state.filter, state::selectFilter)
        }
        itemsIndexed(records, key = { _, record -> record.id }, contentType = { _, _ -> "rating" }) { index, record ->
            RatingRecordRow(record, onViewUser, onViewFeed)
            if (index == records.lastIndex && state.footer is FooterState.Success) {
                LaunchedEffect(records.size) { state.loadRecords() }
            }
        }
        if (records.isEmpty() && state.footer is FooterState.End) {
            item("empty") {
                Text(
                    stringResource(R.string.product_rating_no_records),
                    modifier = Modifier.padding(vertical = 16.dp),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        } else {
            FooterCard(footerState = state.footer, loadMore = state::loadRecords)
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun RatingFilters(filter: RatingFilter, onChange: (RatingFilter) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("product_rating_stars"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (star in listOf(null, 5, 4, 3, 2, 1)) {
            val label = if (star == null) stringResource(R.string.label_all)
            else stringResource(R.string.product_rating_stars, star)
            RatingFilterButton(label, filter.star == star, Modifier.weight(1f)) {
                onChange(filter.copy(star = star))
            }
        }
    }
    FlowRow(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("product_rating_filters"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val detailed = filter.detailedOnly == true
        RatingFilterButton(stringResource(R.string.product_rating_detailed_only), detailed) {
            onChange(filter.copy(detailedOnly = !detailed))
        }
        for (comment in listOf(RatingCommentFilter.WITH_COMMENT, RatingCommentFilter.WITHOUT_COMMENT)) {
            val active = filter.comment == comment
            val label = if (comment == RatingCommentFilter.WITH_COMMENT) R.string.product_rating_with_comment
            else R.string.product_rating_without_comment
            RatingFilterButton(stringResource(label), active) {
                onChange(filter.copy(comment = if (active) RatingCommentFilter.ALL else comment))
            }
        }
    }
}

@Composable
private fun RatingFilterButton(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        modifier = modifier.semantics { selected = active },
        onClick = onClick,
        minWidth = 36.dp,
        minHeight = 36.dp,
        insideMargin = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
        colors = if (active) ButtonDefaults.buttonColorsPrimary() else ButtonDefaults.buttonColors(),
    ) {
        Text(label, style = MiuixTheme.textStyles.footnote1)
    }
}

@Composable
private fun RatingDistribution(rating: ProductRating) {
    val total = rating.stars?.sum()
    RatingSection(audienceLabel(rating.audience)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RatingMetric(formatRating(rating.score), stringResource(R.string.label_rating), Modifier.weight(1f))
            (rating.count ?: total)?.let {
                RatingMetric(formatRatingCount(it), stringResource(R.string.product_rating_count), Modifier.weight(1f))
            }
        }
        if (total != null && total > 0) {
            for (stars in 5 downTo 1) {
                val count = rating.stars[stars - 1]
                RatingMeter(
                    label = stringResource(R.string.product_rating_stars, stars),
                    fraction = count.toFloat() / total,
                    value = formatRatingCount(count),
                )
            }
        }
    }
    if (rating.recentCount != 0 && (rating.recentScore != null || rating.positivePercent != null)) {
        RatingSection(stringResource(R.string.product_rating_recent)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rating.recentScore?.let {
                    RatingMetric(formatRating(it), stringResource(R.string.label_rating), Modifier.weight(1f))
                }
                rating.recentCount?.let {
                    RatingMetric(formatRatingCount(it), stringResource(R.string.product_rating_count), Modifier.weight(1f))
                }
                rating.positivePercent?.let {
                    val locale = LocalConfiguration.current.locales[0]
                    val percent = remember(locale) {
                        NumberFormat.getPercentInstance(locale).apply { maximumFractionDigits = 1 }
                    }
                    RatingMetric(
                        percent.format(it / 100.0),
                        stringResource(R.string.product_rating_positive),
                        Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun RatingSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(bottom = 12.dp)
            .squircleClip(18.dp).background(MiuixTheme.colorScheme.surfaceContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionTitle(title)
        content()
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, style = MiuixTheme.textStyles.body1, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun RatingMetric(value: String, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MiuixTheme.textStyles.title3.copy(fontSize = 22.sp),
            color = MiuixTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
        Text(label, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

@Composable
private fun RatingMeter(label: String, fraction: Float, value: String) {
    val colors = MiuixTheme.colorScheme
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1.3f), style = MiuixTheme.textStyles.footnote1)
        Box(Modifier.weight(2.7f).height(7.dp).squircleClip(4.dp).background(colors.primary.copy(alpha = 0.12f))) {
            Box(Modifier.fillMaxWidth(fraction).height(7.dp).squircleClip(4.dp).background(colors.primary))
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            Text(value, style = MiuixTheme.textStyles.footnote1, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun RatingRecordRow(
    record: RatingRecord,
    onViewUser: (String) -> Unit,
    onViewFeed: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        Modifier.fillMaxWidth()
            .clickable(
                enabled = record.feedId != null || record.uid != null,
                onClickLabel = stringResource(if (record.feedId != null) R.string.notice_view_post else R.string.user_profile),
            ) {
                if (record.feedId != null) onViewFeed(record.feedId) else record.uid?.let(onViewUser)
            }
            .heightIn(min = 60.dp).padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (record.avatar != null) {
            CoilLoader(
                url = record.avatar,
                modifier = Modifier.size(36.dp).squircleClip(18.dp)
                    .clickable(enabled = record.uid != null, onClickLabel = stringResource(R.string.user_profile)) {
                        record.uid?.let(onViewUser)
                    },
            )
        }
        Text(
            record.username ?: stringResource(R.string.label_anonymous_user),
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.body2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (record.isOwner) {
            Text(stringResource(R.string.product_rating_owner_badge), color = colors.primary, style = MiuixTheme.textStyles.footnote1)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(stringResource(R.string.product_rating_stars, record.stars), fontWeight = FontWeight.SemiBold)
            if (record.hasDetails) {
                Text(
                    stringResource(R.string.product_rating_detailed),
                    color = colors.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.footnote1,
                )
            }
        }
    }
}

@Composable
private fun audienceLabel(audience: RatingAudience): String = stringResource(
    when (audience) {
        RatingAudience.OWNERS -> R.string.product_rating_owners
        RatingAudience.EVERYONE -> R.string.product_rating_everyone
    },
)

@Composable
internal fun formatRating(score: Float): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 1 } }
        .format(score)
}

@Composable
internal fun formatRatingCount(count: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { NumberFormat.getIntegerInstance(locale) }.format(count)
}
