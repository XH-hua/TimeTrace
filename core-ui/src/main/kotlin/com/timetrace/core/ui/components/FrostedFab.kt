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
                alpha = arrival
                val scale = 0.72f + 0.28f * arrival
                scaleX = scale
                scaleY = scale
                translationX = (1f - arrival) * 56.dp.toPx()
            }
            .clip(shape)
            // A hairline, because a frosted button has no shadow to lift it off the page
            // and over a light list an untinted one is nearly invisible.
            .border(1.dp, panelBorderColor(), shape)
            .onGloballyPositioned { originInRoot = it.positionInRoot() }
    ) {
        if (radius != null) {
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
            containerColor = if (frosted) Color.Transparent else FloatingActionButtonDefaults.containerColor,
            // The default shadow is a filled, blurred rounded rect. With a transparent
            // container it stops being a shadow and becomes a grey blob visible straight
            // through the button, which is exactly what a frosted FAB must not have.
            elevation = if (frosted) {
                FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
            } else {
                FloatingActionButtonDefaults.elevation()
            },
            contentColor = if (frosted) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            },
            content = content
        )
    }
}
