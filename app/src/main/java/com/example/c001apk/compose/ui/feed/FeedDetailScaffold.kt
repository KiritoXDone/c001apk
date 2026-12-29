package com.example.c001apk.compose.ui.feed

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.model.BottomBarStyle
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.LocalBarBackdrop
import com.example.c001apk.compose.ui.component.MiuixIconVectors
import com.example.c001apk.compose.ui.component.MiuixScaffold
import com.example.c001apk.compose.ui.component.MiuixToolbarIconButton
import com.example.c001apk.compose.ui.component.barBlur
import com.example.c001apk.compose.ui.component.liquid.LiquidGlassIconButton
import com.example.c001apk.compose.ui.component.rememberHapticClick
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButtonDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val ReplyButtonSize = GlassFloatingActionButtonDefaults.Size

@Composable
internal fun FeedDetailScaffold(
    feed: HomeFeedResponse.Data?,
    onReply: () -> Unit,
    topBar: @Composable (replyButton: @Composable () -> Unit) -> Unit,
    content: @Composable (padding: PaddingValues, replyBottomSpacing: Dp) -> Unit,
) {
    val prefs = LocalUserPreferences.current
    val canReply = prefs.isLogin && feed != null && !feed.isQuestionFeed && !feed.isVoteFeed
    val showFloatingButton = canReply && prefs.useFloatingFeedReplyButton
    val onClick = rememberHapticClick(onClick = onReply)
    MiuixScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            topBar {
                if (canReply && !showFloatingButton) {
                    MiuixToolbarIconButton(onClick = onClick) {
                        Icon(
                            imageVector = MiuixIconVectors.reply,
                            contentDescription = stringResource(R.string.feed_reply_action),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (showFloatingButton) FloatingFeedReplyButton(onClick)
        },
    ) { padding ->
        // Scaffold 已避开系统栏，列表末尾额外留出按钮高度和最后一条评论的间距。
        content(padding, if (showFloatingButton) ReplyButtonSize + 12.dp else 0.dp)
    }
}

@Composable
private fun FloatingFeedReplyButton(onClick: () -> Unit) {
    val prefs = LocalUserPreferences.current
    val style = prefs.effectiveBottomBarStyle
    val colors = MiuixTheme.colorScheme
    val isLight = colors.background.luminance() >= 0.5f
    val fill = if (prefs.pureBlack && !isLight) colors.surface else colors.surfaceContainer
    val backdrop = LocalBarBackdrop.current
    val modifier = Modifier.padding(end = 4.dp, bottom = 4.dp)
    val icon: @Composable () -> Unit = {
        Icon(
            imageVector = MiuixIconVectors.reply,
            contentDescription = stringResource(R.string.feed_reply_action),
            modifier = Modifier.size(28.dp),
            tint = colors.onSurface,
        )
    }
    when (style) {
        BottomBarStyle.Classic, BottomBarStyle.Floating -> {
            val blur = backdrop?.takeIf { style == BottomBarStyle.Floating }
            // 先画阴影再采样背景，避免透明按钮内部露出系统投影的多边形边缘。
            val outlined = modifier
                .dropShadow(CircleShape, Shadow(radius = 10.dp, color = Color.Black, alpha = if (isLight) 0.1f else 0.2f))
                .border(1.dp, colors.onSurface.copy(alpha = 0.08f), CircleShape)
            FloatingActionButton(
                onClick = onClick,
                modifier = if (blur == null) outlined else outlined.barBlur(blur, CircleShape),
                containerColor = if (blur == null) fill else Color.Transparent,
                shadowElevation = 0.dp,
                minWidth = ReplyButtonSize,
                minHeight = ReplyButtonSize,
                content = icon,
            )
        }
        BottomBarStyle.OS4 -> GlassFloatingActionButton(
            onClick = onClick,
            modifier = modifier,
            backdrop = backdrop?.rawBackdrop,
            material = GlassTopAppBarDefaults.buttonMaterial(),
            fill = fill,
            size = ReplyButtonSize,
            content = icon,
        )
        BottomBarStyle.LiquidGlass -> LiquidGlassIconButton(
            onClick = onClick,
            modifier = modifier,
            backdrop = backdrop?.rawBackdrop,
            containerColor = if (backdrop == null) fill else fill.copy(alpha = 0.56f),
            isInLightTheme = isLight,
            size = ReplyButtonSize,
            content = icon,
        )
    }
}
