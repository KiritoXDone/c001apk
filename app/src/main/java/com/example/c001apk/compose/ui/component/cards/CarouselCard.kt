package com.example.c001apk.compose.ui.component.cards

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.constant.Constants.EMPTY_STRING
import com.example.c001apk.compose.logic.model.HomeFeedResponse
import com.example.c001apk.compose.ui.component.CoilLoader
import com.example.c001apk.compose.ui.theme.cardBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import top.yukonga.miuix.kmp.squircle.squircleSurface

/** Created by bggRGjQaUbCoE on 2024/6/3 */
@Composable
fun CarouselCard(
    modifier: Modifier = Modifier,
    entities: List<HomeFeedResponse.Entities>?,
    onOpenLink: (String, String) -> Unit,
) {

    entities?.let {
        Box {
            val dataList =
                remember(it) {
                    if (it.size > 1) {
                        ArrayList<HomeFeedResponse.Entities>(it.size + 2).apply {
                            add(it.last())
                            addAll(it)
                            add(it.first())
                        }
                    } else {
                        it
                    }
                }

            val pagerState =
                rememberPagerState(initialPage = if (it.size > 1) 1 else 0) { dataList.size }

            if (it.size > 1) {
                LaunchedEffect(pagerState) {
                    snapshotFlow { pagerState.currentPage }.collectLatest { page ->
                        if (page == 0) {
                            delay(500)
                            pagerState.scrollToPage(pagerState.pageCount - 2)
                        } else if (page == pagerState.pageCount - 1) {
                            delay(500)
                            pagerState.scrollToPage(1)
                        }
                    }
                }
            }

            HorizontalPager(
                modifier =
                    modifier.fillMaxWidth().wrapContentHeight().squircleSurface(cardBg(), 16.dp),
                state = pagerState,
                beyondViewportPageCount = if (it.size > 1) 1 else 0,
            ) { index ->
                val item = dataList[index]
                CoilLoader(
                    url = item.pic,
                    modifier =
                        Modifier.fillMaxWidth().aspectRatio(4.5f).clickable {
                            onOpenLink(
                                item.url.orEmpty(),
                                item.title?.replace("_首页轮播", EMPTY_STRING).orEmpty(),
                            )
                        },
                )
            }

            if (pagerState.pageCount > 1) {
                CardIndicator(
                    modifier =
                        Modifier.align(Alignment.BottomEnd).padding(bottom = 5.dp, end = 20.dp),
                    pagerState = pagerState,
                    isCarousel = true,
                    defColor = Color.White.copy(alpha = 0.5f),
                    selectedColor = Color.White,
                )
            }
        }
    }
}
