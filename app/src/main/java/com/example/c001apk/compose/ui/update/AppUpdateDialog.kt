package com.example.c001apk.compose.ui.update

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.platform.LocalConfiguration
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
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.update.ReleaseInfo
import com.example.c001apk.compose.logic.update.UpdateState
import com.example.c001apk.compose.logic.update.UpdateStatus
import com.example.c001apk.compose.ui.component.MiuixMenu
import com.example.c001apk.compose.ui.component.MiuixMenuItem
import com.example.c001apk.compose.ui.component.miuixOverlayInteraction
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.ListPopupDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

internal val UpdateMenuPosition = ListPopupDefaults.dropdownPositionProvider(horizontalMargin = 12.dp, verticalMargin = 0.dp)

@Composable
internal fun AppUpdateDialog(
    release: ReleaseInfo,
    download: UpdateState,
    onConfirm: () -> Unit,
    onIgnore: () -> Unit,
    onOpenRelease: () -> Unit,
    onDismiss: () -> Unit,
    starting: Boolean = false,
    visible: Boolean = true,
    onDismissFinished: () -> Unit = {},
) {
    val language = LocalConfiguration.current.locales[0].language
    val notes = remember(release.notes, language) { formatReleaseNotes(release.notes, language) }
    val downloading = download.status == UpdateStatus.DOWNLOADING
    val verifying = download.status == UpdateStatus.VERIFYING
    var expanded by remember { mutableStateOf(false) }
    WindowDialog(
        show = visible,
        modifier = Modifier.testTag("dialog_app_update").miuixOverlayInteraction(visible),
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
    ) {
        Column {
            Box(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Text(
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 44.dp),
                    text = stringResource(R.string.update_new_version, release.version),
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(Modifier.align(Alignment.CenterEnd)) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape)
                            .background(MiuixTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                            .clickable(role = Role.Button) { expanded = true }
                            .testTag("btn_update_more"),
                        contentAlignment = Alignment.Center,
                    ) {
                        val label = stringResource(R.string.update_dialog_more)
                        val color = MiuixTheme.colorScheme.onSurface
                        Canvas(Modifier.size(19.dp).semantics { contentDescription = label }) {
                            val unit = size.width * 0.867f / 24f
                            for (offset in -1..1) drawCircle(color, 2 * unit, center + Offset(7 * unit * offset, 0f))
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
            Column(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                if (notes.isNotBlank()) {
                    Text(
                        notes,
                        modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())
                            .testTag("update_release_notes"),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    modifier = Modifier.weight(1f).testTag("btn_update_not_now"),
                    text = stringResource(if (starting || download.busy) R.string.update_hide else R.string.update_not_now),
                    onClick = onDismiss,
                )
                val modifier = Modifier.weight(1f).testTag("btn_update_confirm")
                if (downloading || (starting && !verifying)) {
                    DownloadProgressButton(
                        modifier = modifier,
                        percent = if (downloading) download.percent else 0,
                        canCancel = downloading && download.downloadId >= 0,
                        onCancel = onConfirm,
                    )
                } else {
                    TextButton(
                        modifier = modifier,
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

private fun formatReleaseNotes(body: String, language: String): String {
    val sections = body.split(Regex("""(?m)^---[ \t]*\r?$"""), limit = 2)
    val notes = if (language == "zh") sections.last() else sections.first()
    return notes.trim().lineSequence().joinToString("\n") { line ->
        val text = line.replace(Regex("""\[([^]]+)]\([^)]+\)"""), "$1").replace("`", "")
        when {
            text.startsWith("- ") -> "• ${text.removePrefix("- ")}"
            text.startsWith("## ") -> text.removePrefix("## ")
            else -> text
        }
    }
}
