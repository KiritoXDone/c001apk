package com.example.c001apk.compose.ui.component.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.logic.providable.LocalUserPreferences
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.util.ImageShowUtil
import com.example.c001apk.compose.util.imageDimensionsOrNull
import com.example.c001apk.compose.util.largeImagePreviewUrl
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun FeedPhotoPager(
    urls: List<String>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val userAgent = LocalUserPreferences.current.userAgent
    val pagerState = rememberPagerState { urls.size }
    val heightRatio = remember(urls) {
        urls.mapNotNull(::imageDimensionsOrNull)
            .maxOfOrNull { (width, height) -> height.toFloat() / width }
            ?.coerceAtMost(4f / 3f) ?: 1f
    }
    val previews = remember(urls) { urls.map(::largeImagePreviewUrl) }

    Column(modifier) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val galleryHeight = (maxWidth * heightRatio).coerceIn(160.dp, 560.dp)
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().height(galleryHeight).testTag("feed_detail_photo_pager"),
                userScrollEnabled = urls.size > 1,
            ) { page ->
                val label = if (urls.size == 1) stringResource(R.string.image_view)
                    else stringResource(R.string.image_view_position, page + 1, urls.size)
                CoilLoader(
                    url = previews[page],
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                        .semantics { contentDescription = label }
                        .clickable(role = Role.Button) {
                            ImageShowUtil.startBigImgViewSimple(
                                context = context,
                                urlList = urls,
                                userAgent = userAgent,
                                startingPage = page,
                            )
                        },
                )
            }
        }
        if (urls.size > 1) {
            CardIndicator(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                dimension = 5.dp,
                selectedWidth = 3f,
                defColor = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.4f),
                pagerState = pagerState,
            )
        }
    }
}
