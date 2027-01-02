package com.example.c001apk.compose.ui.update

import android.text.format.Formatter
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.c001apk.compose.BuildConfig
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.update.ReleaseInfo
import com.example.c001apk.compose.logic.update.UpdateState
import com.example.c001apk.compose.logic.update.UpdateStatus
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.MiuixMenu
import com.example.c001apk.compose.ui.component.MiuixMenuItem
import com.example.c001apk.compose.ui.component.miuixDialogScrollFade
import com.example.c001apk.compose.ui.component.miuixOverlayInteraction
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ListPopupDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

internal val UpdateMenuPosition = ListPopupDefaults.dropdownPositionProvider(horizontalMargin = 12.dp, verticalMargin = 0.dp)

private val StarAccentLight = Color(0xFFD98200)
private val StarAccentDark = Color(0xFFFFC247)

// Miuix 符号集无五角星，单独绘制圆润五角星对应 GitHub Star。
private val GitHubStarIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "GitHubStar",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2.5f)
            curveTo(12.46f, 2.5f, 12.88f, 2.76f, 13.08f, 3.18f)
            lineTo(15.32f, 7.72f)
            lineTo(20.33f, 8.45f)
            curveTo(20.8f, 8.52f, 21.18f, 8.84f, 21.33f, 9.29f)
            curveTo(21.48f, 9.73f, 21.36f, 10.22f, 21.02f, 10.55f)
            lineTo(17.4f, 14.08f)
            lineTo(18.25f, 19.07f)
            curveTo(18.33f, 19.53f, 18.14f, 20f, 17.76f, 20.28f)
            curveTo(17.38f, 20.55f, 16.88f, 20.59f, 16.46f, 20.37f)
            lineTo(12f, 18.02f)
            lineTo(7.54f, 20.37f)
            curveTo(7.12f, 20.59f, 6.62f, 20.55f, 6.24f, 20.28f)
            curveTo(5.86f, 20f, 5.67f, 19.53f, 5.75f, 19.07f)
            lineTo(6.6f, 14.08f)
            lineTo(2.98f, 10.55f)
            curveTo(2.64f, 10.22f, 2.52f, 9.73f, 2.67f, 9.29f)
            curveTo(2.82f, 8.84f, 3.2f, 8.52f, 3.67f, 8.45f)
            lineTo(8.68f, 7.72f)
            lineTo(10.92f, 3.18f)
            curveTo(11.12f, 2.76f, 11.54f, 2.5f, 12f, 2.5f)
            close()
        }
    }.build()
}

internal sealed interface ReleaseNoteBlock {
    val text: String

    data class Heading(override val text: String) : ReleaseNoteBlock
    data class Bullet(override val text: String) : ReleaseNoteBlock
    data class Paragraph(override val text: String) : ReleaseNoteBlock
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppUpdateDialog(
    release: ReleaseInfo,
    download: UpdateState,
    onConfirm: () -> Unit,
    onIgnore: () -> Unit,
    onOpenRelease: () -> Unit,
    onDismiss: () -> Unit,
    onOpenGitHub: () -> Unit = {},
    starting: Boolean = false,
    visible: Boolean = true,
    onDismissFinished: () -> Unit = {},
    currentVersion: String = BuildConfig.APP_VERSION,
) {
    val context = LocalContext.current
    val language = LocalConfiguration.current.locales[0].language
    val noteBlocks = remember(release.notes, language) { parseReleaseNoteBlocks(release.notes, language) }
    val packageSize = remember(release.asset?.sizeBytes, context) {
        release.asset?.let { Formatter.formatFileSize(context, it.sizeBytes) }
    }
    val downloading = download.status == UpdateStatus.DOWNLOADING
    val verifying = download.status == UpdateStatus.VERIFYING
    val colors = MiuixTheme.colorScheme
    val isDarkTheme = colors.surface.luminance() < 0.5f
    var expanded by remember { mutableStateOf(false) }

    WindowDialog(
        show = visible,
        modifier = Modifier.testTag("dialog_app_update").miuixOverlayInteraction(visible),
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
    ) {
        Column {
            Box(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .squircleBackground(colors.primary.copy(alpha = 0.12f), 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (download.ready) MiuixIconVectors.ok else MiuixIconVectors.update,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.update_new_version, release.version),
                        style = MiuixTheme.textStyles.title4,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(Modifier.align(Alignment.TopEnd)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.onBackground.copy(alpha = 0.08f))
                            .clickable(role = Role.Button) { expanded = true }
                            .testTag("btn_update_more"),
                        contentAlignment = Alignment.Center,
                    ) {
                        val label = stringResource(R.string.update_dialog_more)
                        val dotColor = colors.onSurface
                        Canvas(Modifier.size(19.dp).semantics { contentDescription = label }) {
                            val unit = size.width * 0.867f / 24f
                            for (offset in -1..1) drawCircle(dotColor, 2 * unit, center + Offset(7 * unit * offset, 0f))
                        }
                    }
                    MiuixMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        positionProvider = UpdateMenuPosition,
                    ) {
                        MiuixMenuItem(
                            modifier = Modifier.testTag("menu_update_ignore"),
                            text = { Text(stringResource(R.string.update_skip_version)) },
                            onClick = { expanded = false; onIgnore() },
                        )
                        MiuixMenuItem(
                            modifier = Modifier.testTag("menu_update_release_page"),
                            text = { Text(stringResource(R.string.update_view_page)) },
                            onClick = { expanded = false; onOpenRelease() },
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val targetVersion = release.version.toString()
                val versionBadge = if (currentVersion.isNotBlank() && currentVersion != targetVersion) {
                    "v$currentVersion → v$targetVersion"
                } else {
                    "v$targetVersion"
                }
                UpdateMetaBadge(text = versionBadge)
                if (release.version.betaNumber != null) {
                    UpdateMetaBadge(
                        text = stringResource(R.string.update_channel_test),
                        containerColor = colors.primary.copy(alpha = 0.12f),
                        contentColor = colors.primary,
                    )
                }
                packageSize?.let { UpdateMetaBadge(text = it) }
            }

            if (noteBlocks.isNotEmpty()) {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(top = 14.dp)
                        .squircleBackground(colors.onBackground.copy(alpha = 0.045f), 16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.update_whats_new),
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceVariantSummary,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .miuixDialogScrollFade(scrollState)
                            .verticalScroll(scrollState)
                            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                            .testTag("update_release_notes"),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        noteBlocks.forEachIndexed { index, block ->
                            when (block) {
                                is ReleaseNoteBlock.Heading -> {
                                    Text(
                                        text = block.text,
                                        modifier = Modifier.padding(top = if (index == 0) 0.dp else 4.dp),
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                    )
                                }
                                is ReleaseNoteBlock.Bullet -> {
                                    Text(
                                        text = "• ${block.text}",
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        color = colors.onSurfaceContainer,
                                    )
                                }
                                is ReleaseNoteBlock.Paragraph -> {
                                    Text(
                                        text = block.text,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        color = colors.onSurfaceContainer,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            GitHubStarSupportButton(
                isDarkTheme = isDarkTheme,
                onClick = onOpenGitHub,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .testTag("btn_update_github_star"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    modifier = Modifier.weight(1f).testTag("btn_update_not_now"),
                    text = stringResource(if (starting || download.busy) R.string.update_hide else R.string.update_not_now),
                    onClick = onDismiss,
                )
                val confirmModifier = Modifier.weight(1f).testTag("btn_update_confirm")
                if (downloading || (starting && !verifying)) {
                    DownloadProgressButton(
                        modifier = confirmModifier,
                        percent = if (downloading) download.percent else 0,
                        canCancel = downloading && download.downloadId >= 0,
                        onCancel = onConfirm,
                    )
                } else {
                    TextButton(
                        modifier = confirmModifier,
                        text = stringResource(
                            when {
                                verifying -> R.string.update_verifying
                                download.ready -> R.string.apk_download_installer
                                else -> R.string.update_title
                            },
                        ),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        enabled = !download.busy && release.asset != null,
                        onClick = onConfirm,
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateMetaBadge(
    text: String,
    containerColor: Color = MiuixTheme.colorScheme.onBackground.copy(alpha = 0.06f),
    contentColor: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
) {
    Text(
        text = text,
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun GitHubStarSupportButton(
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val accent = if (isDarkTheme) StarAccentDark else StarAccentLight
    val container = accent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f)
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            color = container,
            contentColor = colors.onSurface,
        ),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (isDarkTheme) 0.20f else 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (MiuixIconVectors.isSolar) MiuixIconVectors.favorites else GitHubStarIcon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.update_github_star_title),
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.update_github_star_summary),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = MiuixIconVectors.chevronForward,
                contentDescription = null,
                tint = colors.onSurfaceVariantSummary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun DownloadProgressButton(
    percent: Int,
    canCancel: Boolean,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progressLabel = stringResource(R.string.update_progress, percent)
    val cancelLabel = stringResource(R.string.apk_download_cancel)
    Button(
        modifier = modifier.semantics {
            if (canCancel) onClick(label = cancelLabel, action = null)
        },
        colors = ButtonDefaults.buttonColorsPrimary(),
        enabled = canCancel,
        onClick = onCancel,
    ) {
        val color = LocalContentColor.current
        Canvas(modifier = Modifier.size(20.dp)) {
            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            inset(stroke.width / 2) {
                drawCircle(color, alpha = 0.24f, style = stroke)
                if (percent > 0) {
                    drawArc(color, startAngle = -90f, sweepAngle = 360f * percent / 100, useCenter = false, style = stroke)
                }
            }
            if (canCancel) {
                val side = 7.dp.toPx()
                drawRoundRect(
                    color = color,
                    topLeft = center - Offset(side / 2, side / 2),
                    size = Size(side, side),
                    cornerRadius = CornerRadius(1.5.dp.toPx()),
                )
            }
        }
        val style = MiuixTheme.textStyles.button
        // 数字与中文的字体度量不同，按同排「收起」的单行高度对齐。
        val labelHeight = rememberTextMeasurer().measure(stringResource(R.string.update_hide), style, maxLines = 1).size.height
        Text(
            text = stringResource(R.string.update_percent, percent),
            modifier = Modifier
                .padding(start = 6.dp)
                .heightIn(min = with(LocalDensity.current) { labelHeight.toDp() })
                .wrapContentHeight()
                .clearAndSetSemantics { contentDescription = progressLabel },
            style = style,
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = style.fontSize),
            maxLines = 1,
        )
    }
}

internal fun parseReleaseNoteBlocks(body: String, language: String): List<ReleaseNoteBlock> {
    val sections = body.split(Regex("""(?m)^---[ \t]*\r?$"""), limit = 2)
    val notes = if (language == "zh") sections.last() else sections.first()
    return notes.trim()
        .lineSequence()
        .map { line ->
            line.replace(Regex("""\[([^]]+)]\([^)]+\)"""), "$1")
                .replace("`", "")
                .trimStart()
        }
        .filter(String::isNotBlank)
        .mapNotNull { text ->
            val trimmed = text.trimEnd()
            when {
                text.startsWith("### ") || trimmed == "###" -> ReleaseNoteBlock.Heading(trimmed.removePrefix("###").trim())
                text.startsWith("## ") || trimmed == "##" -> ReleaseNoteBlock.Heading(trimmed.removePrefix("##").trim())
                text.startsWith("# ") || trimmed == "#" -> ReleaseNoteBlock.Heading(trimmed.removePrefix("#").trim())
                text.startsWith("- ") || trimmed == "-" -> ReleaseNoteBlock.Bullet(trimmed.removePrefix("-").trim())
                text.startsWith("* ") || trimmed == "*" -> ReleaseNoteBlock.Bullet(trimmed.removePrefix("*").trim())
                else -> ReleaseNoteBlock.Paragraph(trimmed)
            }.takeIf { it.text.isNotEmpty() }
        }
        .toList()
}
