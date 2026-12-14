package com.example.c001apk.compose.ui.component.cards

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import com.example.c001apk.compose.R
import com.example.c001apk.compose.constant.Constants.EMPTY_STRING
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.model.IgnoredAppUpdate
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.MiuixMenuItem
import com.example.c001apk.compose.ui.component.MiuixMoreMenu
import com.example.c001apk.compose.ui.theme.cardBg
import com.example.c001apk.compose.util.DateUtils.fromToday
import com.example.c001apk.compose.util.Utils.getAppVersion
import com.example.c001apk.compose.util.noRippleClickable
import top.yukonga.miuix.kmp.basic.Button as FilledTonalButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Created by bggRGjQaUbCoE on 2024/6/12 */
@Composable
fun AppUpdateCard(
    modifier: Modifier = Modifier,
    data: HomeFeedResponse.Data,
    onViewApp: (String) -> Unit,
    onDownloadApk: (String, String, String, String, String) -> Unit,
    ignoredRule: IgnoredAppUpdate? = null,
    onIgnoreOnce: (() -> Unit)? = null,
    onIgnoreForever: (() -> Unit)? = null,
    onRestore: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    var isMenuExpanded by remember { mutableStateOf(false) }
    val remoteVersionKey = remember(data.apkversioncode, data.apkversionname) {
        IgnoredAppUpdate.remoteVersionKey(data.apkversioncode, data.apkversionname)
    }
    val hasMoreMenu = if (ignoredRule == null) {
        (remoteVersionKey.isNotEmpty() && onIgnoreOnce != null) || onIgnoreForever != null
    } else {
        true
    }

    ConstraintLayout(
        modifier =
            modifier
                .fillMaxWidth()
                .squircleSurface(cardBg(), 16.dp)
                .clickable {
                    onViewApp(data.packageName.orEmpty())
                }
                .padding(10.dp)
                .animateContentSize(),
    ) {
        val (icon, title, bit, version, time, size, ignoredTag, log, actions) = createRefs()

        CoilLoader(
            url = data.logo,
            modifier =
                Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).aspectRatio(1f).constrainAs(
                    icon,
                ) {
                    start.linkTo(parent.start)
                    top.linkTo(parent.top)
                },
        )

        val archText = when (data.pkgBitType) {
            1 -> stringResource(R.string.app_arch_32)
            2,
            3 -> stringResource(R.string.app_arch_64)
            else -> EMPTY_STRING
        }

        Text(
            text = data.title.orEmpty(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier.padding(start = 10.dp).constrainAs(title) {
                    start.linkTo(icon.end)
                    top.linkTo(parent.top)
                    end.linkTo(if (archText.isEmpty()) actions.start else bit.start)
                    width = Dimension.preferredWrapContent
                    horizontalBias = 0f
                },
        )

        if (archText.isNotEmpty()) {
            Text(
                text = archText,
                modifier =
                    Modifier.padding(start = 6.dp).constrainAs(bit) {
                        start.linkTo(title.end)
                        end.linkTo(actions.start)
                        bottom.linkTo(title.bottom)
                        top.linkTo(title.top)
                        horizontalBias = 0f
                    },
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }

        Text(
            text =
                run {
                    if (data.localVersionName.isNullOrEmpty()) {
                        val ver = getAppVersion(context, data.packageName.orEmpty())
                        data.localVersionName = ver.first
                        data.localVersionCode = ver.second
                    }
                    "${data.localVersionName}(${data.localVersionCode}) > ${data.apkversionname}(${data.apkversioncode})"
                },
            modifier =
                Modifier.padding(horizontal = 10.dp).constrainAs(version) {
                    start.linkTo(icon.end)
                    top.linkTo(title.bottom)
                    end.linkTo(actions.start)
                    width = Dimension.fillToConstraints
                },
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )

        Text(
            text = fromToday(data.lastupdate ?: 0),
            modifier =
                Modifier.padding(start = 10.dp).constrainAs(time) {
                    start.linkTo(icon.end)
                    top.linkTo(version.bottom)
                },
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )

        Text(
            text = data.apksize.orEmpty(),
            modifier =
                Modifier.padding(start = 10.dp).constrainAs(size) {
                    start.linkTo(time.end)
                    top.linkTo(version.bottom)
                },
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )

        if (ignoredRule != null) {
            Text(
                text =
                    stringResource(
                        if (ignoredRule.isPermanent) R.string.update_ignored_forever_tag
                        else R.string.update_ignored_once_tag,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier.padding(start = 10.dp).constrainAs(ignoredTag) {
                        start.linkTo(size.end)
                        end.linkTo(parent.end)
                        top.linkTo(version.bottom)
                        width = Dimension.preferredWrapContent
                        horizontalBias = 0f
                    },
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.primary,
            )
        }

        Text(
            text = data.changelog.orEmpty(),
            modifier =
                Modifier.padding(start = 10.dp)
                    .constrainAs(log) {
                        start.linkTo(icon.end)
                        top.linkTo(time.bottom)
                        end.linkTo(parent.end)
                        width = Dimension.fillToConstraints
                    }
                    .noRippleClickable {
                        expanded = !expanded
                    },
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = if (expanded) Int.MAX_VALUE else 2,
            overflow = TextOverflow.Ellipsis,
        )

        Row(
            modifier =
                Modifier.constrainAs(actions) {
                    top.linkTo(parent.top)
                    end.linkTo(parent.end)
                },
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasMoreMenu) {
                MiuixMoreMenu(
                    expanded = isMenuExpanded,
                    onExpandedChange = { isMenuExpanded = it },
                ) {
                    if (ignoredRule == null) {
                        if (remoteVersionKey.isNotEmpty() && onIgnoreOnce != null) {
                            MiuixMenuItem(
                                text = { Text(stringResource(R.string.update_ignore_once)) },
                                onClick = {
                                    isMenuExpanded = false
                                    onIgnoreOnce()
                                },
                            )
                        }
                        if (onIgnoreForever != null) {
                            MiuixMenuItem(
                                text = { Text(stringResource(R.string.update_ignore_forever)) },
                                onClick = {
                                    isMenuExpanded = false
                                    onIgnoreForever()
                                },
                            )
                        }
                    } else {
                        MiuixMenuItem(
                            text = { Text(stringResource(R.string.action_download)) },
                            onClick = {
                                isMenuExpanded = false
                                onDownloadApk(
                                    data.packageName.orEmpty(),
                                    data.id.orEmpty(),
                                    data.title.orEmpty(),
                                    data.apkversionname.orEmpty(),
                                    data.apkversioncode.orEmpty(),
                                )
                            },
                        )
                        if (!ignoredRule.isPermanent && onIgnoreForever != null) {
                            MiuixMenuItem(
                                text = { Text(stringResource(R.string.update_ignore_forever)) },
                                onClick = {
                                    isMenuExpanded = false
                                    onIgnoreForever()
                                },
                            )
                        }
                    }
                }
            }

            if (ignoredRule != null && onRestore != null) {
                FilledTonalButton(onClick = onRestore) {
                    Text(text = stringResource(R.string.update_restore))
                }
            } else {
                FilledTonalButton(
                    onClick = {
                        onDownloadApk(
                            data.packageName.orEmpty(),
                            data.id.orEmpty(),
                            data.title.orEmpty(),
                            data.apkversionname.orEmpty(),
                            data.apkversioncode.orEmpty(),
                        )
                    },
                ) {
                    Text(text = stringResource(R.string.action_download))
                }
            }
        }
    }
}
