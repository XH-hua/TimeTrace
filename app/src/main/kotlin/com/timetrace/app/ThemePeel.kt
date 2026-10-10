package com.timetrace.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import kotlin.math.hypot

/**
 * Where a theme change should look like it came from, in root coordinates.
 *
 * Reported by the control that was used (the 主题 chip row in 设置 · 外观) rather than taken
 * from wherever the finger happened to land. The difference is small and the reason is not:
 * a finger reports where the *touch* was, which for a chip is its edge or its label, while the
 * circle is supposed to grow out of the thing that changed. It also takes the finger out of
 * the picture for changes nobody touched — 跟随系统 switching at night has no finger at all,
 * and the old implementation's "last place anyone pressed" was a worse answer than the middle
 * of the screen.
 *
 * The default does nothing, so a screen that never reports an anchor (or a build where the
 * settings page is not composed yet) simply gets the fallback origin.
 */
val LocalThemePeelAnchor = staticCompositionLocalOf<(Offset) -> Unit> { { } }

/**
 * The outgoing screen, held over the incoming one and wiped away by a growing circle.
 *
 * This is what makes the theme change a *reveal* instead of a fade: inside the circle the
 * pixels are the real, live, already-recoloured app — the top bar's own tint and hairline
 * included — and outside it they are the picture of how the app looked a moment ago. The
 * earlier version drew a circle of the *incoming paper* instead, which is why the interface
 * appeared to switch all at once when the circle finished: a flat colour is not an interface,
 * and the top bar's surface only existed once the real tree was revealed.
 *
 * Two details that are load-bearing:
 *
 * - **Offscreen.** The circle is punched with `DstOut`, which clears whatever is already in
 *   the layer. Without its own compositing layer that "whatever" is the whole app.
 * - **The rim is a gradient, not a hard edge.** A two-stop radial gradient that is opaque to
 *   94% and transparent at the rim hides the polygon edge of a circle drawn at 2.6x density
 *   without turning the reveal into a soft blur.
 */
@Composable
fun ThemePeelOverlay(
    sheet: ImageBitmap?,
    origin: Offset,
    revealed: () -> Float,
    modifier: Modifier = Modifier
) {
    if (sheet == null) return
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawImage(
                    image = sheet,
                    dstSize = IntSize(size.width.toInt(), size.height.toInt())
                )
                // Read in the draw phase, so a frame of the reveal invalidates drawing only.
                val progress = revealed()
                if (progress <= 0f) return@drawWithContent
                val radius = peelReach(size, origin) * progress
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0f to Color.Black,
                            0.94f to Color.Black,
                            1f to Color.Transparent
                        ),
                        center = origin,
                        radius = radius
                    ),
                    radius = radius,
                    center = origin,
                    blendMode = BlendMode.DstOut
                )
            }
    )
}

/**
 * The radius at which the circle has swallowed the whole screen from [origin]: the distance to
 * the farthest corner.
 *
 * Pulled out of the draw lambda because this is the one part of the peel that is arithmetic
 * rather than taste, and the invariant is worth asserting without a device: whatever the
 * origin, the circle has to cover *every* corner by the time the reveal ends. Getting it wrong
 * leaves a wedge of the old screen in a corner — the kind of thing a test catches and a
 * screenshot taken mid-animation does not.
 */
fun peelReach(size: Size, origin: Offset): Float = hypot(
    maxOf(origin.x, size.width - origin.x),
    maxOf(origin.y, size.height - origin.y)
)
