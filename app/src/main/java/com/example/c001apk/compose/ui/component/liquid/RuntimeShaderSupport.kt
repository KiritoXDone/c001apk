package com.example.c001apk.compose.ui.component.liquid

import android.os.Build

internal fun isMiuixRuntimeShaderAvailable(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU