package com.example.c001apk.compose.ui.component

import android.graphics.Point
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.c001apk.compose.R
import com.example.c001apk.compose.ui.theme.C001apkViewTheme
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Text

internal enum class ImageAction(@StringRes val titleRes: Int, val icon: @Composable () -> ImageVector) {
    LOAD_ORIGINAL(R.string.image_viewer_original, { MiuixIconVectors.hd }),
    SAVE_IMAGE(R.string.image_save, { MiuixIconVectors.download }),
    SAVE_LIVE_PHOTO(R.string.image_save_live, { MiuixIconVectors.motionPhoto }),
    SAVE_ALL(R.string.image_save_all, { MiuixIconVectors.layers }),
    SHARE(R.string.image_share, { MiuixIconVectors.share }),
    COPY_URL(R.string.image_copy_url, { MiuixIconVectors.link }),
}

internal fun showImageViewerMenu(
    host: ViewGroup,
    anchor: Point,
    actions: List<ImageAction>,
    onAction: (ImageAction) -> Unit,
) {
    val menu = ComposeView(host.context)
    val alignment = if (anchor.x < host.width / 2) {
        PopupPositionProvider.Align.Start
    } else {
        PopupPositionProvider.Align.End
    }
    menu.setContent {
        // 系统栏由全屏看图页管理，菜单只使用应用主题和缩放偏好。
        C001apkViewTheme(shouldStyleSystemBars = false) {
            MiuixRootPopupHost {
                var expanded by remember { mutableStateOf(true) }
                var selection by remember { mutableStateOf<ImageAction?>(null) }
                Box(Modifier.absoluteOffset { IntOffset(anchor.x, anchor.y) }.size(1.dp)) {
                    MiuixMenu(
                        expanded = expanded,
                        alignment = alignment,
                        enableWindowDim = false,
                        onDismissRequest = { expanded = false },
                        onDismissFinished = {
                            host.removeView(menu)
                            selection?.let(onAction)
                        },
                    ) {
                        actions.forEach { action ->
                            MiuixMenuItem(
                                text = { Text(stringResource(action.titleRes)) },
                                leadingIcon = { Icon(action.icon(), null, Modifier.size(24.dp)) },
                                onClick = {
                                    selection = action
                                    expanded = false
                                },
                            )
                        }
                    }
                }
            }
        }
    }
    host.addView(menu)
}
