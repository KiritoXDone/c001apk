package com.example.c001apk.compose.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.menu.WindowIconCascadingDropdownMenu

@Composable
internal fun MiuixCascadingMenu(
    entries: List<DropdownEntry>,
    useSearchCircleButton: Boolean = false,
    content: @Composable () -> Unit,
) {
    if (!shouldUseGlassMenu()) {
        WindowIconCascadingDropdownMenu(entries = entries) { content() }
        return
    }
    var expanded by remember { mutableStateOf(false) }
    var isHeldDown by remember { mutableStateOf(false) }
    val backdrop = LocalPopupBackdrop.current?.rawBackdrop
    val visuals = GlassPopupDefaults.visuals(
        material = if (backdrop != null) GlassPopupDefaults.material() else null,
    )
    MiuixMenuBox {
        val anchor = checkNotNull(LocalMiuixMenuAnchor.current)
        if (useSearchCircleButton) {
            MiuixSearchCircleButton(
                onClick = {
                    isHeldDown = true
                    expanded = true
                },
                holdDownState = isHeldDown,
                content = content,
            )
        } else {
            MiuixMenuIconButton(
                onClick = {
                    isHeldDown = true
                    expanded = true
                },
                holdDownState = isHeldDown,
                content = content,
            )
        }
        MiuixPopupOverlay(expanded, onDismissFinished = { isHeldDown = false }) { visible, reportContent ->
            GlassIconDropdownMenu(
                show = visible,
                onDismissRequest = { expanded = false },
                anchor = anchor.anchor,
                anchorContent = { anchor.content() },
                modifier = Modifier.composed {
                    // 跟随原生面板的实际挂载，图标副本会在展开完成后提前移除。
                    reportContent()
                    Modifier
                },
                entries = entries,
                backdrop = backdrop,
                visuals = visuals,
                collapseOnSelection = true,
            )
        }
    }
}
