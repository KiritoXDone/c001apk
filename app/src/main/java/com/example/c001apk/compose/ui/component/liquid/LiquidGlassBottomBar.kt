// Adapted from compose-miuix-ui example IosLiquidGlassNavigationBar (Apache 2.0).

// 改编自 BoxProxy c283e77d（GPL-3.0），原始 Apache-2.0 来源见 THIRD_PARTY_PORTS.md。
package com.example.c001apk.compose.ui.component.liquid

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.example.c001apk.compose.ui.component.liquid.DampedDragAnimation
import com.example.c001apk.compose.ui.component.liquid.InteractiveHighlight
import com.example.c001apk.compose.ui.component.liquid.InnerShadow
import com.example.c001apk.compose.ui.component.liquid.innerShadow
import com.example.c001apk.compose.ui.component.liquid.lens
import com.example.c001apk.compose.ui.component.liquid.rememberCombinedBackdrop
import com.example.c001apk.compose.ui.component.liquid.vibrancy
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.EdgeLightSource
import top.yukonga.miuix.kmp.material.EdgePeak
import top.yukonga.miuix.kmp.material.EdgeStroke
import top.yukonga.miuix.kmp.material.drawEdgeStroke
import top.yukonga.miuix.kmp.material.sensor.rememberDeviceTilt
import top.yukonga.miuix.kmp.theme.LocalContentColor as MiuixLocalContentColor

private val LocalLiquidGlassBottomBarContentColor = staticCompositionLocalOf { Color.Unspecified }
private val LocalLiquidGlassBottomBarTabScale = staticCompositionLocalOf { { 1f } }
private val LocalLiquidGlassBottomBarSelectedIndex = staticCompositionLocalOf { 0 }
private val LocalLiquidGlassBottomBarTabActivator =
    staticCompositionLocalOf<(Int) -> Unit> {
        error("LiquidGlassBottomBarItem must be used inside LiquidGlassBottomBar")
    }

private val iosIndicatorSpecular: EdgeStroke =
    EdgeStroke(
        width = 1.dp,
        bevel = 2.0.dp,
        color = Color.White.copy(alpha = 0.12f),
        primary =
            EdgeLightSource(x = 0.5f, y = -0.3f, z = -0.05f, color = Color.White, intensity = 1f),
        secondary =
            EdgeLightSource(x = 0.5f, y = 0.8f, z = -0.5f, color = Color.White, intensity = 0.4f),
        // The gravity-rotated lights sweep horizontally, so follow each light's own XY direction.
        peak = EdgePeak.Axial,
    )

internal object LiquidGlassBottomBarDefaults {
    val MinContentHeight = 56.dp
    val ContentPadding = 4.dp
    val MinHeight = MinContentHeight + ContentPadding * 2
}

private object LiquidGlassParameters {
    val panelBlurRadius = 4.dp
    val panelRefractionHeight = 24.dp
    val panelRefractionAmount = 24.dp
    val panelMinPadding = 40.dp
    const val panelHighlightAlpha = 0.75f
    val pillRefractionHeight = 10.dp
    val pillRefractionAmount = 14.dp
    const val pillChromaticAberration = 0.5f
}

private const val LIGHT_REF_X = 0.5f
private const val LIGHT_REF_Y = 0.7f
private const val GRAVITY_DIR_THRESHOLD_SQ = 0.01f

// 3° quantization step for the gravity direction: finer changes are imperceptible.
private const val GRAVITY_ANGLE_STEP_RAD = (3.0 * PI / 180.0).toFloat()

/**
 * In-screen-plane gravity direction angle (radians, quantized to 3° steps).
 *
 * Returned as [State] so the read can be deferred to the draw phase: the sensor writes tilt state
 * unthrottled (~50Hz), and a composition-time read would recompose the whole caller scope on every
 * tick. The derivedStateOf equality check then drops invalidations to quantization-step crossings.
 */
@Composable
private fun rememberQuantizedGravityAngle(): State<Float> {
    val tiltState = rememberDeviceTilt()
    return remember(tiltState) {
        derivedStateOf {
            val tilt = tiltState.value
            val gx = tilt.gravityX
            val gy = tilt.gravityY
            val gMagSq = gx * gx + gy * gy
            if (gMagSq > GRAVITY_DIR_THRESHOLD_SQ) {
                (atan2(gy, gx) / GRAVITY_ANGLE_STEP_RAD).roundToInt() * GRAVITY_ANGLE_STEP_RAD
            } else {
                // Near-flat: the in-plane gravity direction is unstable, pin to (0, -1).
                (-PI / 2).toFloat()
            }
        }
    }
}

/**
 * [base] with its two lights rotated to the gravity angle plus [extraDegrees]: the primary leads
 * and the secondary sits 180° opposite, reproducing the removed `dualPeak` two-peak sweep under
 * [EdgePeak.Axial]. Both keep their own `z`, colour and intensity.
 *
 * Read `.value` only at draw time (see [rememberLiquidGlassGravityAngle]); the rotated copy is
 * cached, re-allocating only when the angle crosses a quantization step.
 */
@Composable
private fun rememberGravityRotatedStroke(
    gravityAngle: State<Float>,
    base: EdgeStroke,
    extraDegrees: Float,
): State<EdgeStroke> {
    return remember(gravityAngle, base, extraDegrees) {
        derivedStateOf {
            val rad = gravityAngle.value + (extraDegrees * PI / 180.0).toFloat()
            val opposite = rad + PI.toFloat()
            base.copy(
                primary = base.primary.copy(x = LIGHT_REF_X + cos(rad), y = LIGHT_REF_Y + sin(rad)),
                secondary =
                    base.secondary.copy(
                        x = LIGHT_REF_X + cos(opposite),
                        y = LIGHT_REF_Y + sin(opposite),
                    ),
            )
        }
    }
}

@Composable
internal fun rememberLiquidGlassGravityAngle(backdrop: Backdrop?): State<Float>? {
    if (backdrop == null || !isMiuixRuntimeShaderAvailable()) return null
    return rememberQuantizedGravityAngle()
}

@Composable
private fun rememberLiquidGlassPanelModifier(
    backdrop: Backdrop?,
    stroke: State<EdgeStroke>?,
    containerColor: Color,
    isInLightTheme: Boolean,
    pressProgress: () -> Float,
): Modifier = remember(backdrop, stroke, containerColor, isInLightTheme, pressProgress) {
    Modifier.dropShadow(
        shape = CircleShape,
        shadow = Shadow(
            radius = 10.dp,
            color = Color.Black,
            alpha = if (isInLightTheme) 0.1f else 0.2f,
        ),
    ).then(
        if (backdrop == null) {
            Modifier.background(containerColor, CircleShape)
                .border(
                    width = 1.dp,
                    color = if (isInLightTheme) Color.Black.copy(alpha = 0.06f)
                        else Color.White.copy(alpha = 0.10f),
                    shape = CircleShape,
                )
                .clip(CircleShape)
        } else {
            val panelStroke = requireNotNull(stroke)
            Modifier.drawBackdrop(
                backdrop = backdrop,
                shape = { CircleShape },
                effects = {
                    padding = maxOf(padding, LiquidGlassParameters.panelMinPadding.toPx())
                    vibrancy()
                    val blurRadius = LiquidGlassParameters.panelBlurRadius.toPx()
                    blur(blurRadius, blurRadius)
                    lens(
                        refractionHeight = LiquidGlassParameters.panelRefractionHeight.toPx(),
                        refractionAmount = LiquidGlassParameters.panelRefractionAmount.toPx(),
                    )
                },
                layerBlock = {
                    val scale = lerp(
                        start = 1f,
                        stop = 1f + 16.dp.toPx() / size.width.coerceAtLeast(1f),
                        fraction = pressProgress(),
                    )
                    scaleX = scale
                    scaleY = scale
                },
                onDrawFront = {
                    drawEdgeStroke(
                        shape = CircleShape,
                        stroke = panelStroke.value,
                        alpha = LiquidGlassParameters.panelHighlightAlpha,
                    )
                },
                onDrawSurface = { drawRect(containerColor) },
            )
        },
    )
}

@Composable
internal fun LiquidGlassIconButton(
    onClick: () -> Unit,
    backdrop: Backdrop?,
    containerColor: Color,
    isInLightTheme: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = LiquidGlassBottomBarDefaults.MinHeight,
    gravityAngle: State<Float>? = null,
    content: @Composable () -> Unit,
) {
    val liquidBackdrop = backdrop?.takeIf { isMiuixRuntimeShaderAvailable() }
    val currentGravityAngle = gravityAngle ?: rememberLiquidGlassGravityAngle(liquidBackdrop)
    val stroke = currentGravityAngle?.let {
        rememberGravityRotatedStroke(it, iosIndicatorSpecular, extraDegrees = -45f)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressProgress = animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(0.7f, 300f),
        label = "liquidGlassButtonPress",
    )
    val panelPressProgress = remember(pressProgress) { { pressProgress.value } }
    val panelModifier = rememberLiquidGlassPanelModifier(
        backdrop = liquidBackdrop,
        stroke = stroke,
        containerColor = containerColor,
        isInLightTheme = isInLightTheme,
        pressProgress = panelPressProgress,
    )
    Box(
        modifier = modifier.size(size)
            .then(panelModifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                val scale = lerp(1f, 1.2f, pressProgress.value)
                scaleX = scale
                scaleY = scale
            },
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
fun RowScope.LiquidGlassBottomBarItem(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scale = LocalLiquidGlassBottomBarTabScale.current
    val contentColor = LocalLiquidGlassBottomBarContentColor.current
    val selectedIndex = LocalLiquidGlassBottomBarSelectedIndex.current
    val activateTab = LocalLiquidGlassBottomBarTabActivator.current
    Column(
        modifier
            .clip(CircleShape)
            .semantics(mergeDescendants = true) {
                selected = index == selectedIndex
                role = Role.Tab
                onClick {
                    activateTab(index)
                    true
                }
            }
            .onKeyEvent { event ->
                val isActivationKey =
                    event.key == Key.Enter ||
                        event.key == Key.NumPadEnter ||
                        event.key == Key.Spacebar
                if (isActivationKey) {
                    if (event.type == KeyEventType.KeyUp) {
                        activateTab(index)
                    }
                    true
                } else {
                    false
                }
            }
            .focusable()
            .fillMaxHeight()
            .weight(1f)
            .graphicsLayer {
                val currentScale = scale()
                scaleX = currentScale
                scaleY = currentScale
            },
        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CompositionLocalProvider(
            MiuixLocalContentColor provides contentColor,
        ) {
            content()
        }
    }
}

@Composable
fun LiquidGlassBottomBar(
    modifier: Modifier = Modifier,
    selectedIndex: () -> Int,
    onSelected: (index: Int) -> Unit,
    backdrop: Backdrop?,
    tabsCount: Int,
    accentColor: Color,
    containerColor: Color,
    contentColor: Color,
    activeContentColor: Color = accentColor,
    isInLightTheme: Boolean,
    contentHeight: Dp = LiquidGlassBottomBarDefaults.MinContentHeight,
    gravityAngle: State<Float>? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val pillShape = remember { CircleShape }
    val liquidBackdrop = backdrop?.takeIf { isMiuixRuntimeShaderAvailable() }
    val tabHeight = contentHeight.coerceAtLeast(LiquidGlassBottomBarDefaults.MinContentHeight)
    val tabsBackdrop = if (liquidBackdrop != null) rememberLayerBackdrop() else null
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val animationScope = rememberCoroutineScope()

    var totalWidthPx by remember { mutableFloatStateOf(0f) }
    val horizontalPaddingPx = with(density) { LiquidGlassBottomBarDefaults.ContentPadding.toPx() }
    val contentWidthPx = (totalWidthPx - horizontalPaddingPx * 2).coerceAtLeast(0f)

    val offsetAnimation = remember { Animatable(0f) }
    val rubberBandPx = with(density) { 4.dp.toPx() }
    val panelOffset by
        remember(rubberBandPx) {
            derivedStateOf {
                if (totalWidthPx == 0f) {
                    0f
                } else {
                    val fraction = (offsetAnimation.value / totalWidthPx).fastCoerceIn(-1f, 1f)
                    rubberBandPx * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }

    val selectedIndexValue = selectedIndex().coerceIn(0, tabsCount - 1)
    val latestSelectedIndex by rememberUpdatedState(selectedIndexValue)
    val latestTabsCount by rememberUpdatedState(tabsCount)
    val latestTabHeight by rememberUpdatedState(tabHeight)
    val latestIsLtr by rememberUpdatedState(isLtr)
    val latestHorizontalPaddingPx by rememberUpdatedState(horizontalPaddingPx)
    val onSelectedUpdated by rememberUpdatedState(onSelected)
    val indicatorWidthFraction by animateFloatAsState(
        targetValue = 1f / tabsCount,
        animationSpec = spring(),
        label = "bottomBarIndicatorWidth",
    )

    fun indexAt(positionX: Float): Int {
        val width = totalWidthPx - latestHorizontalPaddingPx * 2
        if (width <= 0f) return latestSelectedIndex
        val logicalX = if (latestIsLtr) positionX else totalWidthPx - positionX
        return ((logicalX - latestHorizontalPaddingPx) / width * latestTabsCount)
            .toInt()
            .fastCoerceIn(0, latestTabsCount - 1)
    }

    // A slot index changes meaning when an entry is inserted. Keep the center as a fraction
    // of the content width instead, so a count change cannot teleport the existing indicator.
    val dampedDragAnimation =
        remember(animationScope) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = (selectedIndexValue + 0.5f) / tabsCount,
                valueRange = 0f..1f,
                visibilityThreshold = 0.00025f,
                initialScale = 1f,
                pressedScale = { (latestTabHeight.value + 22f) / latestTabHeight.value },
                canDrag = { position -> position.x in 0f..totalWidthPx },
                onDragStarted = { position ->
                    updateValue((indexAt(position.x) + 0.5f) / latestTabsCount)
                },
                onDragStopped = {
                    val targetIndex = (targetValue * latestTabsCount - 0.5f)
                        .fastRoundToInt().fastCoerceIn(0, latestTabsCount - 1)
                    onSelectedUpdated(targetIndex)
                    updateValue((targetIndex + 0.5f) / latestTabsCount)
                    animationScope.launch { offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f)) }
                },
                onDragCancelled = {
                    updateValue((latestSelectedIndex + 0.5f) / latestTabsCount)
                    animationScope.launch { offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f)) }
                },
                onDrag = { _, dragAmount ->
                    val width = totalWidthPx - latestHorizontalPaddingPx * 2
                    if (width > 0f && dragAmount.x != 0f) {
                        val halfSlot = 0.5f / latestTabsCount
                        updateValue(
                            (targetValue + dragAmount.x / width * if (latestIsLtr) 1f else -1f)
                                .fastCoerceIn(halfSlot, 1f - halfSlot)
                        )
                        animationScope.launch {
                            offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                        }
                    }
                },
            )
        }

    var previousTabsCount by remember { mutableIntStateOf(tabsCount) }
    LaunchedEffect(dampedDragAnimation, selectedIndexValue, tabsCount) {
        val entriesChanged = previousTabsCount != tabsCount
        previousTabsCount = tabsCount
        val target = (selectedIndexValue + 0.5f) / tabsCount
        if (dampedDragAnimation.targetValue != target) {
            // Entry remapping shares the width spring and does not simulate a new press.
            dampedDragAnimation.animateToValue(target, animatePress = !entriesChanged)
        }
    }

    val indicatorWidthPx = contentWidthPx * indicatorWidthFraction
    val latestContentWidthPx by rememberUpdatedState(contentWidthPx)
    val latestIndicatorWidthPx by rememberUpdatedState(indicatorWidthPx)
    fun indicatorStart(): Float =
        (dampedDragAnimation.value * latestContentWidthPx - latestIndicatorWidthPx / 2)
            .fastCoerceIn(0f, (latestContentWidthPx - latestIndicatorWidthPx).coerceAtLeast(0f))

    fun activateTab(index: Int) {
        onSelectedUpdated(index)
    }

    val interactiveHighlight = if (liquidBackdrop != null) {
        remember(animationScope, dampedDragAnimation, isLtr) {
            InteractiveHighlight(
                animationScope = animationScope,
                position = { size, _ ->
                    Offset(
                        if (isLtr) {
                            latestHorizontalPaddingPx + indicatorStart() + latestIndicatorWidthPx / 2 + panelOffset
                        } else {
                            size.width - latestHorizontalPaddingPx - indicatorStart() -
                                latestIndicatorWidthPx / 2 + panelOffset
                        },
                        size.height / 2f,
                    )
                },
            )
        }
    } else null

    // One native lifecycle-aware sensor subscription, mounted only for liquid rendering.
    // Keep State reads in drawing so sensor ticks never recompose the navigation bar.
    val currentGravityAngle = gravityAngle ?: rememberLiquidGlassGravityAngle(liquidBackdrop)
    val baseStroke =
        currentGravityAngle?.let {
            rememberGravityRotatedStroke(it, iosIndicatorSpecular, extraDegrees = -45f)
        }
    val pillStroke =
        currentGravityAngle?.let {
            rememberGravityRotatedStroke(it, iosIndicatorSpecular, extraDegrees = 90f)
        }
    val combinedBackdrop =
        if (liquidBackdrop != null && tabsBackdrop != null) {
            rememberCombinedBackdrop(liquidBackdrop, tabsBackdrop)
        } else {
            null
        }

    // Retain callback identities across recompositions so miuix can reuse backdrop nodes.
    val panelPressProgress = remember(dampedDragAnimation) { { dampedDragAnimation.pressProgress } }
    val panelBackdropModifier = rememberLiquidGlassPanelModifier(
        backdrop = liquidBackdrop,
        stroke = baseStroke,
        containerColor = containerColor,
        isInLightTheme = isInLightTheme,
        pressProgress = panelPressProgress,
    )
    val tabsBackdropModifier = remember(liquidBackdrop, pillShape, containerColor) {
        if (liquidBackdrop == null) Modifier else
        Modifier.drawBackdrop(
            backdrop = liquidBackdrop,
            shape = { pillShape },
            effects = {
                vibrancy()
                val blurRadius = LiquidGlassParameters.panelBlurRadius.toPx()
                blur(blurRadius, blurRadius)
                lens(
                    refractionHeight =
                        LiquidGlassParameters.panelRefractionHeight.toPx(),
                    refractionAmount =
                        LiquidGlassParameters.panelRefractionAmount.toPx(),
                )
            },
            onDrawSurface = { drawRect(containerColor) },
        )
    }
    val indicatorBackdropModifier = remember(combinedBackdrop, pillShape, dampedDragAnimation, pillStroke, isInLightTheme) {
        if (combinedBackdrop == null) Modifier else
        Modifier.drawBackdrop(
            backdrop = combinedBackdrop,
            shape = { pillShape },
            effects = {
                val progress = dampedDragAnimation.pressProgress
                lens(
                    refractionHeight =
                        LiquidGlassParameters.pillRefractionHeight.toPx() *
                            progress,
                    refractionAmount =
                        LiquidGlassParameters.pillRefractionAmount.toPx() *
                            progress,
                    depthEffect = true,
                    chromaticAberration =
                        LiquidGlassParameters.pillChromaticAberration,
                )
            },
            layerBlock = {
                scaleX = dampedDragAnimation.scaleX
                scaleY = dampedDragAnimation.scaleY
                val velocity = dampedDragAnimation.velocity / 10f
                scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
            },
            onDrawFront = {
                drawEdgeStroke(
                    shape = pillShape,
                    stroke = requireNotNull(pillStroke).value,
                    alpha = dampedDragAnimation.pressProgress,
                )
            },
            onDrawSurface = {
                val progress = dampedDragAnimation.pressProgress
                drawRect(
                    color =
                        if (isInLightTheme) {
                            Color.Black.copy(alpha = 0.1f)
                        } else {
                            Color.White.copy(alpha = 0.1f)
                        },
                    alpha = 1f - progress,
                )
                drawRect(Color.Black.copy(alpha = 0.03f * progress))
            },
        )
    }

    Box(modifier = modifier, contentAlignment = Alignment.CenterStart) {
        CompositionLocalProvider(
            LocalLiquidGlassBottomBarContentColor provides contentColor,
            LocalLiquidGlassBottomBarSelectedIndex provides selectedIndexValue,
            LocalLiquidGlassBottomBarTabActivator provides ::activateTab,
        ) {
            Row(
                Modifier.fillMaxWidth()
                    .onSizeChanged { totalWidthPx = it.width.toFloat() }
                    .graphicsLayer { translationX = panelOffset }
                    .then(panelBackdropModifier)
                    .then(
                        if (interactiveHighlight != null) {
                            interactiveHighlight.modifier.then(interactiveHighlight.gestureModifier)
                        } else {
                            Modifier
                        }
                    )
                    .then(dampedDragAnimation.modifier(tabsCount to isLtr))
                    .height(tabHeight + LiquidGlassBottomBarDefaults.ContentPadding * 2)
                    .padding(LiquidGlassBottomBarDefaults.ContentPadding),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )

            if (liquidBackdrop != null && tabsBackdrop != null) {
                CompositionLocalProvider(
                    LocalLiquidGlassBottomBarTabScale provides
                        {
                            lerp(1f, 1.2f, dampedDragAnimation.pressProgress)
                        },
                    LocalLiquidGlassBottomBarContentColor provides activeContentColor,
                ) {
                    Row(
                        Modifier.clearAndSetSemantics {}
                            .fillMaxWidth()
                            .alpha(0f)
                            .layerBackdrop(tabsBackdrop)
                            .graphicsLayer { translationX = panelOffset }
                            .then(tabsBackdropModifier)
                            .then(interactiveHighlight?.modifier ?: Modifier)
                            .height(tabHeight)
                            .padding(horizontal = LiquidGlassBottomBarDefaults.ContentPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        content = content,
                    )
                }
            }

            if (contentWidthPx > 0f) {
                val indicatorWidthDp = with(density) { indicatorWidthPx.toDp() }
                val indicatorOffset: androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit = {
                    val progressOffset = indicatorStart()
                    translationX =
                        if (isLtr) progressOffset + panelOffset else -progressOffset + panelOffset
                }

                if (combinedBackdrop != null) {
                    Box(
                        Modifier.padding(horizontal = LiquidGlassBottomBarDefaults.ContentPadding)
                            .graphicsLayer(block = indicatorOffset)
                            .then(indicatorBackdropModifier)
                            .innerShadow(shape = pillShape) {
                                InnerShadow(
                                    radius = 8.dp * dampedDragAnimation.pressProgress,
                                    color = Color.Black.copy(alpha = 0.15f),
                                    alpha = dampedDragAnimation.pressProgress,
                                )
                            }
                            .height(tabHeight)
                            .width(indicatorWidthDp)
                    )
                } else {
                    val activeContentWidthDp =
                        with(density) {
                            (totalWidthPx - LiquidGlassBottomBarDefaults.ContentPadding.toPx() * 2)
                                .coerceAtLeast(0f).toDp()
                        }
                    Box(
                        modifier =
                            Modifier.padding(horizontal = LiquidGlassBottomBarDefaults.ContentPadding)
                                .graphicsLayer(block = indicatorOffset)
                                .clip(pillShape)
                                .background(accentColor.copy(alpha = 0.15f), pillShape)
                                .height(tabHeight)
                                .width(indicatorWidthDp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        CompositionLocalProvider(
                            LocalLiquidGlassBottomBarContentColor provides activeContentColor
                        ) {
                            Row(
                                Modifier.clearAndSetSemantics {}
                                    .wrapContentWidth(align = Alignment.Start, unbounded = true)
                                    .requiredWidth(activeContentWidthDp)
                                    .height(tabHeight)
                                    .graphicsLayer {
                                        val progressOffset = indicatorStart()
                                        translationX =
                                            if (isLtr) -progressOffset else progressOffset
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                content = content,
                            )
                        }
                    }
                }
            }
        }
    }
}
