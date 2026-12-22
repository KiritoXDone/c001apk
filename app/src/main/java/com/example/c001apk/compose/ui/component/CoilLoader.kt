package com.example.c001apk.compose.ui.component

import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.c001apk.compose.R
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.util.CookieUtil
import com.example.c001apk.compose.util.http2https
import com.example.c001apk.compose.util.isGifUrl
import com.example.c001apk.compose.util.logImageFailure
import com.example.c001apk.compose.util.sharedGifDecoderFactory
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val DARK_MODE_IMAGE_COLOR_FILTER = ColorFilter.tint(Color(0x2D000000), BlendMode.SrcAtop)

/** Created by bggRGjQaUbCoE on 2024/6/11 */
@Composable
fun CoilLoader(
    modifier: Modifier = Modifier,
    url: String?,
    colorFilter: Long? = null,
    contentScale: ContentScale = ContentScale.Crop,
    allowHardware: Boolean = true,
    shouldApplyDarkFilter: Boolean = true,
    onSuccess: ((Drawable) -> Unit)? = null,
) {
    val prefs = LocalUserPreferences.current
    url?.let {
        val context = LocalContext.current
        val imageUrl = remember(it) { it.http2https }
        val isGif = remember(imageUrl) { imageUrl.isGifUrl }
        val playback = if (isGif) rememberInlineGifPlayback() else null
        var failed by remember(imageUrl) { mutableStateOf(false) }
        var attempt by remember(imageUrl) { mutableIntStateOf(0) }
        val userAgent = prefs.userAgent
        val isDarkMode = prefs.isDarkMode()
        // 使用 GPU ColorFilter 替代 CPU 位图变换，保留 HARDWARE 位图并避免重复拷贝。
        val composeColorFilter =
            remember(isGif, colorFilter, shouldApplyDarkFilter, isDarkMode, CookieUtil.imageFilter) {
                when {
                    isGif -> null
                    colorFilter != null -> ColorFilter.tint(Color(colorFilter), BlendMode.SrcAtop)
                    shouldApplyDarkFilter && isDarkMode && CookieUtil.imageFilter ->
                        DARK_MODE_IMAGE_COLOR_FILTER
                    else -> null
                }
            }
        val imageRequest =
            remember(context, imageUrl, userAgent, isGif, allowHardware, attempt) {
                ImageRequest.Builder(context)
                    .allowHardware(allowHardware)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .diskCacheKey(imageUrl)
                    .data(imageUrl)
                    .addHeader("User-Agent", userAgent)
                    .apply {
                        if (isGif) decoderFactory(sharedGifDecoderFactory)
                        if (attempt > 0) setParameter("retry_attempt", attempt, memoryCacheKey = null)
                    }
                    .crossfade(true)
                    .build()
            }
        Box(modifier = modifier, propagateMinConstraints = true) {
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = contentScale,
                colorFilter = composeColorFilter,
                modifier = Modifier.fillMaxWidth().then(playback?.modifier ?: Modifier),
                onLoading = { playback?.onPlaybackChange = null },
                onSuccess = {
                    failed = false
                    val animation = it.result.drawable as? Animatable
                    if (animation != null) {
                        playback?.onPlaybackChange = { visible ->
                            if (visible) animation.start() else animation.stop()
                        }
                    }
                    onSuccess?.invoke(it.result.drawable)
                },
                onError = {
                    failed = true
                    logImageFailure(it.result.throwable)
                },
            )
            if (failed) {
                Box(
                    Modifier.matchParentSize().background(MiuixTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    IconButton(
                        onClick = {
                            failed = false
                            attempt++
                        },
                    ) {
                        Icon(
                            MiuixIconVectors.refresh,
                            contentDescription = stringResource(R.string.image_retry),
                            modifier = Modifier.size(20.dp),
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }
    }
}
