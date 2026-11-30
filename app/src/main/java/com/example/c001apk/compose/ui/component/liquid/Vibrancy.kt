// Adapted from compose-miuix-ui examples (Apache 2.0).

// 改编自 BoxProxy c283e77d（GPL-3.0），原始 Apache-2.0 来源见 THIRD_PARTY_PORTS.md。
package com.example.c001apk.compose.ui.component.liquid

import top.yukonga.miuix.kmp.blur.BackdropEffectScope
import top.yukonga.miuix.kmp.blur.colorControls

fun BackdropEffectScope.vibrancy() {
    colorControls(
        brightness = 0f,
        contrast = 1f,
        saturation = 1.5f
    )
}
