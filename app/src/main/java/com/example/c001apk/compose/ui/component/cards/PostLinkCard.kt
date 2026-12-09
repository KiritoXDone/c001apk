package com.example.c001apk.compose.ui.component.cards

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PostLinkCard(
    url: String,
    title: String?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    iconUrl: String? = null,
    containerColor: Color = MiuixTheme.colorScheme.surfaceContainerHigh,
    onLongClick: (() -> Unit)? = null,
    onOpenLink: (String, String?) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val cornerRadius = 14.dp
    val displaySubtitle = remember(url, subtitle) { formatLinkCardSubtitle(url, subtitle) }
    val cleanTitle = title?.trim().orEmpty()
    val hasDistinctTitle = cleanTitle.isNotEmpty() && cleanTitle != displaySubtitle
    val primaryText = if (cleanTitle.isNotEmpty()) cleanTitle else displaySubtitle
    if (primaryText.isEmpty() && url.isBlank()) return

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .squircleClip(cornerRadius)
                .squircleSurface(containerColor, cornerRadius)
                .squircleBorder(
                    width = 0.5.dp,
                    color = colors.dividerLine,
                    cornerRadius = cornerRadius,
                )
                .combinedClickable(
                    role = Role.Button,
                    onClick = { onOpenLink(url, cleanTitle.ifEmpty { title }) },
                    onLongClick = onLongClick,
                )
                .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!iconUrl.isNullOrBlank()) {
            CoilLoader(
                url = iconUrl,
                modifier = Modifier.size(40.dp).squircleClip(10.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = primaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style =
                    MiuixTheme.textStyles.body2.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                color = if (hasDistinctTitle) colors.onSurface else colors.primary,
            )

            if (hasDistinctTitle && displaySubtitle.isNotEmpty()) {
                Text(
                    text = displaySubtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MiuixTheme.textStyles.footnote1.copy(fontSize = 12.sp),
                    color = colors.primary,
                )
            }
        }

        Icon(
            imageVector = MiuixIconVectors.chevronForward,
            contentDescription = null,
            tint = colors.onSurfaceVariantActions,
            modifier = Modifier.size(16.dp),
        )
    }
}

internal fun formatLinkCardSubtitle(url: String, subtitle: String?): String {
    val custom = subtitle?.trim().orEmpty()
    if (custom.isNotEmpty()) return custom
    val raw = url.trim()
    return when {
        raw.startsWith("https://", ignoreCase = true) -> raw.substring(8)
        raw.startsWith("http://", ignoreCase = true) -> raw.substring(7)
        else -> raw
    }
}
