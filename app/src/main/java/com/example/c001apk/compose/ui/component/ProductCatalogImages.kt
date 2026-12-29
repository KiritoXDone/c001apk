package com.example.c001apk.compose.ui.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private val LocalCatalogImages = staticCompositionLocalOf<CatalogImages?> { null }

@Composable
internal fun ProductCatalogImages(content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val images = remember { CatalogImages(scope) }
    CompositionLocalProvider(LocalCatalogImages provides images, content = content)
}

@Composable
internal fun CatalogImageSlot(
    modifier: Modifier,
    isBrand: Boolean = false,
    content: @Composable (Modifier) -> Unit,
) {
    val images = LocalCatalogImages.current
    if (images == null || images.isReady(isBrand)) {
        content(modifier)
    } else {
        Spacer(modifier)
        SideEffect(images::start)
    }
}

private class CatalogImages(private val scope: CoroutineScope) {
    private var started = false
    private var productsReady by mutableStateOf(false)
    private var brandsReady by mutableStateOf(false)

    fun isReady(isBrand: Boolean) = if (isBrand) brandsReady else productsReady

    // 从首批图片进入组合时开始计帧，分类内后续翻页和滚动不再等待。
    fun start() {
        if (started) return
        started = true
        scope.launch {
            withFrameNanos { productsReady = true }
            withFrameNanos { brandsReady = true }
        }
    }
}
