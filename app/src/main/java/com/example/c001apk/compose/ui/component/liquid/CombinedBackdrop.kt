// Adapted from Kyant0/AndroidLiquidGlass and compose-miuix-ui examples (Apache 2.0).

// 联合采样参考 Miuix example 与 BoxProxy c283e77d，来源见 THIRD_PARTY_PORTS.md。
package com.example.c001apk.compose.ui.component.liquid

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import top.yukonga.miuix.kmp.blur.Backdrop

@Stable
class CombinedBackdrop(
    private val first: Backdrop,
    private val second: Backdrop
) : Backdrop {
    override val isCoordinatesDependent: Boolean =
        first.isCoordinatesDependent || second.isCoordinatesDependent

    override val offsetResidualX: Float get() = first.offsetResidualX
    override val offsetResidualY: Float get() = first.offsetResidualY

    // Only expose a bounded surface when it contains both recordings. Otherwise the union
    // remains unbounded so clamping cannot discard pixels from the second surface.
    override val backdropCoordinates: LayoutCoordinates?
        get() {
            val outer = first.backdropCoordinates?.takeIf { it.isAttached } ?: return null
            val inner = second.backdropCoordinates?.takeIf { it.isAttached } ?: return null
            val bottomRight = Offset(inner.size.width.toFloat(), inner.size.height.toFloat())
            return try {
                fun contains(corner: Offset): Boolean {
                    val position = outer.localPositionOf(inner, corner)
                    return position.x >= -0.5f && position.y >= -0.5f &&
                        position.x <= outer.size.width + 0.5f && position.y <= outer.size.height + 0.5f
                }
                outer.takeIf {
                    contains(Offset.Zero) && contains(Offset(bottomRight.x, 0f)) &&
                        contains(bottomRight) && contains(Offset(0f, bottomRight.y))
                }
            } catch (_: Exception) {
                null
            }
        }

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Float
    ) {
        with(first) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
        with(second) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
    }
}

@Composable
fun rememberCombinedBackdrop(first: Backdrop, second: Backdrop): Backdrop =
    remember(first, second) { CombinedBackdrop(first, second) }
