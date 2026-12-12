package com.timetrace.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.timetrace.core.ui.theme.BackdropState

/**
 * Whether the floating action button should be drawn as 液态玻璃 (Kyant0/AndroidLiquidGlass),
 * provided once by the app shell from 设置 · 样式.
 *
 * The button itself still decides whether the choice can actually render: it needs a
 * recorded backdrop (a frosted tier) and the API-33 lens/highlight path. Everywhere else it
 * silently keeps the default frost instead of drawing a clear rectangle.
 */
val LocalLiquidGlassFab = staticCompositionLocalOf { false }

/**
 * The liquid-glass half of [FrostedFab]: a refunded glass face over the screen's existing
 * recording, with edge refraction, a spectrum fringe and an SDF rim.
 *
 * The library normally records its own full-screen layer (`Modifier.layerBackdrop`). That
 * would mean a second full-size offscreen pass every frame next to the one the chrome
 * already pays for. [RecordedBackdrop] instead draws the recording that
 * [BackdropState] already holds, aligned by the difference between the two positions in
 * the root, so the glass costs a small 56dp layer and its effects — not another screen.
 *
 * The known limitation: the library fills its whole rectangular layer, so the caller clips
 * this surface to [fabShape] and its shadow is omitted; the rim comes from
 * [Highlight.Default] instead. That is also why this lives behind an explicit setting
 * rather than replacing the default button.
 */
@Composable
internal fun LiquidGlassFabSurface(
    state: BackdropState,
    fabShape: Shape,
    modifier: Modifier = Modifier
) {
    val backdrop = remember(state) { RecordedBackdrop(state) }
    // Barely there: enough to give the rim something to sit on over bright paper, not a
    // Material container colour. The tier's own surface role keeps it theme-aware.
    val surface = MaterialTheme.colorScheme.surface.copy(alpha = 0.26f)

    Box(
        modifier = modifier
            .fillMaxSize()
            // The library's effects run over the whole layer, so the shape has to be
            // enforced here; without this the blur would show as a square.
            .graphicsLayer {
                clip = true
                shape = fabShape
            }
            .drawBackdrop(
                backdrop = backdrop,
                shape = { fabShape },
                effects = {
                    // vibrancy first on purpose: it is what makes `blur` reserve the
                    // padding the lens needs (see the library's Blur.kt). Reversing the
                    // order produces a dark, clamped edge.
                    vibrancy()
                    blur(6.dp.toPx())
                    lens(
                        refractionHeight = 10.dp.toPx(),
                        refractionAmount = 18.dp.toPx(),
                        chromaticAberration = true
                    )
                },
                highlight = { Highlight.Default },
                // No library shadow: it would be clipped by the shape clip above. The
                // existing 1dp border is dropped for the same reason — the SDF rim is
                // what keeps the button visible over a light list.
                shadow = null,
                onDrawSurface = { drawRect(surface) }
            )
    ) {
        // The sampled face is the whole content; the FAB's icon is a sibling in
        // FrostedFab so it stays crisp above the refraction.
    }
}

/**
 * A [Backdrop] over an already-recorded [BackdropState].
 *
 * `drawBackdrop` hands us the button's own coordinates, so translating the recording by
 * `button.positionInRoot - recording.positionInRoot` puts the pixels that are actually
 * behind the button under it. The recording is produced earlier in the same frame by the
 * screen's `Modifier.backdropSource`, which is the same contract [FrostedFill] relies on.
 */
private class RecordedBackdrop(
    private val state: BackdropState
) : Backdrop {

    override val isCoordinatesDependent: Boolean = true

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?
    ) {
        val button = coordinates ?: return
        val offset = button.positionInRoot() - state.originInRoot
        withTransform({ translate(-offset.x, -offset.y) }) {
            drawLayer(state.layer)
        }
    }
}
