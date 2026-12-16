package com.timetrace.core.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.theme.BackdropState
import com.timetrace.core.ui.theme.FrostedFill
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.LocalVisualCapabilities
import com.timetrace.core.ui.theme.LocalVisualSpec
import com.timetrace.core.ui.theme.VisualStyle
import com.timetrace.core.ui.theme.chromeHighlight
import com.timetrace.core.ui.theme.fabBlurRadius
import com.timetrace.core.ui.theme.fabTint
import com.timetrace.core.ui.theme.panelBorderColor

/**
 * The floating action button, frosted when the tier blurs.
 *
 * The caller must hand in a [BackdropState] that records the content this button floats
 * over — with [com.timetrace.core.ui.theme.tierPaper] painted in so the recording is
 * opaque. Two reasons it cannot reuse the shell's recording: a layer cannot be sampled
 * while it is being recorded (and this button lives inside that one), and the recording
 * would contain the button itself.
 */
@Composable
fun FrostedFab(
    state: BackdropState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val radius = fabBlurRadius()
    val shape = FloatingActionButtonDefaults.shape
    val frosted = radius != null
    // 液态玻璃 needs the API-33 lens/highlight path. The recording it samples is forced on
    // by the screens that own the backdrop, so every visual tier can feed it; on older
    // devices the button keeps the tier's normal frost.
    val liquid = (
        LocalLiquidGlassFab.current || LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS
    ) && LocalVisualCapabilities.current.liquidGlass
    // Both branches draw their own surface; letting Material's opaque container sit on top
    // would hide the glass entirely on a tier without a blur radius of its own.
    val selfDrawn = liquid || frosted
    var originInRoot by remember { mutableStateOf(Offset.Zero) }
    val motion = LocalMotion.current

    // The button arrives rather than appearing.
    //
    // This is the only thing on a page that floats free of it, so it is given a longer,
    // slower settle than the page it sits on: the page's own move is 240ms and this is a
    // soft spring, which reads as "the button came to rest after the page did" instead of as
    // one rigid sheet sliding in. The travel is deliberately generous — 56dp sideways on top
    // of whatever the page itself is doing — because a small nudge on a small element is
    // exactly what reads as rushed.
    var arrived by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { arrived = true }
    val arrival by animateFloatAsState(
        targetValue = if (arrived) 1f else 0f,
        animationSpec = motion.spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "fabArrival"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                // Fading a backdrop-sampling surface as one offscreen layer exposes its
                // rectangular render target against transparency (black on some GPUs).
                // Keep the glass surface fully opaque and animate its arrival geometrically.
                val scale = 0.72f + 0.28f * arrival
                scaleX = scale
                scaleY = scale
                translationX = (1f - arrival) * 56.dp.toPx()
            }
            // AndroidLiquidGlass paints its own SDF rim and shadow. The old hairline belongs
            // only to the project's frost tiers and would double that rim on a liquid face.
            .then(
                if (liquid) {
                    Modifier
                } else {
                    Modifier.clip(shape).border(1.dp, panelBorderColor(), shape)
                }
            )
            .onGloballyPositioned { originInRoot = it.positionInRoot() }
    ) {
        if (liquid) {
            LiquidGlassFabSurface(
                state = state,
                fabShape = shape,
                modifier = Modifier.matchParentSize()
            )
        } else if (radius != null) {
            FrostedFill(
                state = state,
                panelOriginInRoot = originInRoot,
                blurRadius = radius,
                scrim = SolidColor(fabTint()),
                highlight = chromeHighlight()
            )
        }
        FloatingActionButton(
            onClick = onClick,
            shape = shape,
            containerColor = if (selfDrawn) Color.Transparent else FloatingActionButtonDefaults.containerColor,
            // The default shadow is a filled, blurred rounded rect. With a transparent
            // container it stops being a shadow and becomes a grey blob visible straight
            // through the button, which is exactly what a frosted FAB must not have.
            elevation = if (selfDrawn) {
                FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
            } else {
                FloatingActionButtonDefaults.elevation()
            },
            contentColor = if (selfDrawn) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            },
            content = content
        )
    }
}
