package com.example.c001apk.compose.ui.component.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.c001apk.compose.constant.Constants.PREFIX_HTTP
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.logic.providable.userDisplayName
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.component.UserLevelBadge
import com.example.c001apk.compose.ui.ffflist.FFFListType
import com.example.c001apk.compose.util.DateUtils.fromToday
import com.example.c001apk.compose.util.ImageShowUtil
import com.example.c001apk.compose.util.Utils.richToString
import com.example.c001apk.compose.util.copyText
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal object UserProfileDefaults {
    val CoverHeight = 232.dp
    val CoverTopScrimHeight = 64.dp
    val CoverBottomFadeHeight = 28.dp
    val AvatarSize = 80.dp
    val AvatarBorder = 4.dp
    val AvatarOverlap = 24.dp
    val ContentPadding = 20.dp
    val SectionSpacing = 12.dp
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserProfileHeader(
    data: HomeFeedResponse.Data,
    coverHeight: Dp = UserProfileDefaults.CoverHeight,
    onFollow: (String, Int) -> Unit,
    onLocalFollow: () -> Unit,
    onPMUser: (String, String) -> Unit,
    onViewFFFList: (String, String) -> Unit,
) {
    val context = LocalContext.current
    val coverDescription = stringResource(R.string.user_view_cover)
    val avatarDescription = stringResource(R.string.user_view_avatar)
    val colors = MiuixTheme.colorScheme
    val prefs = LocalUserPreferences.current
    val locallyFollowed = prefs.localFollows.any { it.uid == data.uid }
    val ownProfile = prefs.isLogin && prefs.uid == data.uid
    val followed = if (prefs.isLogin) data.isFollow == 1 else locallyFollowed

    Box(Modifier.fillMaxWidth().testTag("user_profile_header")) {
        Box(
            Modifier.fillMaxWidth().height(coverHeight)
                .background(colors.surface)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    clip = true
                }
                .drawWithCache {
                    val topScrimHeightPx = UserProfileDefaults.CoverTopScrimHeight.toPx()
                    val bottomFadeHeightPx = UserProfileDefaults.CoverBottomFadeHeight.toPx()
                    val bottomFadeStartPx = size.height - bottomFadeHeightPx
                    val topScrim = Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent),
                        endY = topScrimHeightPx,
                    )
                    val fadeStepCount = 16
                    val bottomFadeStops = Array(fadeStepCount + 1) { step ->
                        val fraction = step.toFloat() / fadeStepCount
                        val alpha = 1f - fraction * fraction * (3f - 2f * fraction)
                        fraction to Color.White.copy(alpha = alpha)
                    }
                    val bottomFadeMask = Brush.verticalGradient(
                        *bottomFadeStops,
                        startY = bottomFadeStartPx,
                        endY = size.height,
                    )
                    // 只衰减封面层的透明度，两端放缓并透出层外的正文底色。
                    onDrawWithContent {
                        drawContent()
                        drawRect(topScrim, size = Size(size.width, topScrimHeightPx))
                        drawRect(bottomFadeMask, blendMode = BlendMode.DstIn)
                    }
                }
                .background(colors.secondaryContainer),
        ) {
            if (!data.cover.isNullOrBlank()) {
                UserProfileImage(
                    modifier = Modifier.fillMaxSize(),
                    url = data.cover,
                    description = coverDescription,
                )
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(
                start = UserProfileDefaults.ContentPadding,
                end = UserProfileDefaults.ContentPadding,
                top = coverHeight - UserProfileDefaults.AvatarOverlap,
            ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    Modifier.size(UserProfileDefaults.AvatarSize + UserProfileDefaults.AvatarBorder * 2)
                        .squircleBackground(colors.surface, 28.dp)
                        .padding(UserProfileDefaults.AvatarBorder)
                        .squircleClip(24.dp)
                        .squircleBackground(colors.secondaryContainer, 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(data.username.orEmpty().take(1), style = MiuixTheme.textStyles.title1)
                    if (!data.userAvatar.isNullOrBlank()) {
                        UserProfileImage(
                            modifier = Modifier.fillMaxSize(),
                            url = data.userAvatar,
                            description = avatarDescription,
                        )
                    }
                }
                Column(
                    // 头像可跨过封面下沿，身份文字始终从纯色内容区开始。
                    modifier = Modifier.weight(1f).padding(top = UserProfileDefaults.AvatarOverlap + 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProfileCopyText(
                            text = userDisplayName(data.uid, data.username),
                            onClick = { context.copyText(data.username.orEmpty()) },
                            modifier = Modifier.testTag("user_copy_name"),
                            textStyle = MiuixTheme.textStyles.title2.copy(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
                            maxLines = 2,
                        )
                        data.level?.let { level ->
                            UserLevelBadge(level = level)
                        }
                    }
                    ProfileCopyText(
                        text = "UID ${data.uid.orEmpty()}",
                        onClick = { context.copyText(data.uid.orEmpty()) },
                        modifier = Modifier.testTag("user_copy_uid"),
                        textStyle = MiuixTheme.textStyles.footnote1.copy(fontSize = 12.sp),
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                    )
                    if ((data.logintime ?: 0) > 0) {
                        Text(
                            text = stringResource(R.string.user_active_at, fromToday(data.logintime ?: 0)),
                            modifier = Modifier.testTag("user_active"),
                            style = MiuixTheme.textStyles.footnote1.copy(fontSize = 12.sp),
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
            }
            if (!data.bio.isNullOrBlank()) {
                ProfileCopyText(
                    text = data.bio.richToString(),
                    onClick = { context.copyText(data.bio) },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).testTag("user_copy_bio"),
                    textStyle = MiuixTheme.textStyles.body2.copy(fontSize = 14.sp, lineHeight = 21.sp),
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = if (ownProfile) 0.dp else 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                UserStatistic(stringResource(R.string.label_feed), (data.feed?.id ?: 0).toString(), Modifier.weight(1f))
                UserStatistic(stringResource(R.string.label_likes_received), (data.beLikeNum ?: 0).toString(), Modifier.weight(1f))
                UserStatistic(stringResource(R.string.follow), (data.follow ?: 0).toString(), Modifier.weight(1f)) {
                    onViewFFFList(data.uid.orEmpty(), FFFListType.USER_FOLLOW.name)
                }
                UserStatistic(stringResource(R.string.label_followers), (data.fans ?: 0).toString(), Modifier.weight(1f)) {
                    onViewFFFList(data.uid.orEmpty(), FFFListType.FAN.name)
                }
            }
            if (!ownProfile) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        modifier = Modifier.weight(1f).testTag("user_follow"),
                        onClick = {
                            if (prefs.isLogin) onFollow(data.uid.orEmpty(), data.isFollow ?: 0)
                            else onLocalFollow()
                        },
                        colors = if (followed) ButtonDefaults.buttonColors() else ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        if (!followed) {
                            Icon(MiuixIconVectors.add, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            stringResource(
                                if (!prefs.isLogin) {
                                    if (locallyFollowed) R.string.user_locally_followed else R.string.user_local_follow
                                } else if (data.isFollow == 1) R.string.user_following else R.string.menu_follow,
                            ),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Button(
                        modifier = Modifier.weight(1f).testTag("user_private_message"),
                        onClick = { onPMUser(data.uid.orEmpty(), data.username.orEmpty()) },
                        enabled = prefs.isLogin,
                    ) {
                        Icon(MiuixIconVectors.email, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.label_private_message), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun UserProfileImage(
    modifier: Modifier,
    url: String,
    description: String,
) {
    val context = LocalContext.current
    val userAgent = LocalUserPreferences.current.userAgent
    CoilLoader(
        modifier = modifier.semantics { contentDescription = description }
            .clickable(role = Role.Button, onClickLabel = description) {
                if (url.startsWith(PREFIX_HTTP)) {
                    ImageShowUtil.startBigImgViewSimple(
                        context = context,
                        urlList = listOf(url),
                        userAgent = userAgent,
                    )
                }
            },
        url = url,
        shouldApplyDarkFilter = false,
    )
}

@Composable
private fun UserStatistic(
    label: String,
    value: String,
    modifier: Modifier,
    onClick: (() -> Unit)? = null,
) {
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                modifier = Modifier.fillMaxWidth(),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = label,
                modifier = Modifier.fillMaxWidth(),
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
        }
    }
    if (onClick == null) {
        Box(modifier) { content() }
    } else {
        Card(
            modifier = modifier.testTag("user_stat_$label"),
            colors = top.yukonga.miuix.kmp.basic.CardDefaults.defaultColors(color = Color.Transparent),
            showIndication = true,
            onClick = onClick,
        ) { content() }
    }
}

@Composable
private fun ProfileCopyText(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle,
    color: Color = MiuixTheme.colorScheme.onSurface,
    maxLines: Int = Int.MAX_VALUE,
) {
    Card(
        modifier = modifier,
        // 文字贴边排版，不能使用卡片默认圆角裁掉首尾笔画。
        cornerRadius = 0.dp,
        colors = top.yukonga.miuix.kmp.basic.CardDefaults.defaultColors(color = Color.Transparent),
        showIndication = true,
        onClick = onClick,
    ) {
        Text(text, style = textStyle, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}
