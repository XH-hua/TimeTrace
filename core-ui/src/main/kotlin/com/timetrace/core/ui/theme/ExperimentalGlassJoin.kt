package com.timetrace.core.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import kotlin.math.abs
import kotlin.math.min

private class GlassContacts {
    var bar by mutableStateOf<Rect?>(null)
    var fab by mutableStateOf<Rect?>(null)
    var fabTranslationX by mutableFloatStateOf(0f)
}

private val LocalGlassContacts = staticCompositionLocalOf<GlassContacts?> { null }

@Composable
internal fun Modifier.trackGlassContact(role: KyantGlassRole): Modifier {
    val contacts = LocalGlassContacts.current ?: return this
    if (role != KyantGlassRole.CHROME && role != KyantGlassRole.FLOATING_BUTTON) return this
    return onGloballyPositioned {
        val origin = it.positionInRoot()
        val rect = Rect(origin.x, origin.y, origin.x + it.size.width, origin.y + it.size.height)
        if (role == KyantGlassRole.CHROME) contacts.bar = rect else contacts.fab = rect
    }
}

@Composable
internal fun ReportGlassFabTranslation(horizontalPx: Float) {
    val contacts = LocalGlassContacts.current ?: return
    SideEffect { contacts.fabTranslationX = horizontalPx }
}

internal data class GlassJoin(val bounds: Rect, val start: Offset, val end: Offset, val width: Float)

internal fun glassJoin(bar: Rect, fab: Rect, reach: Float, fabTranslationX: Float): GlassJoin? {
    val barRadius = min(bar.width, bar.height) / 2f
    val fabRadius = min(fab.width, fab.height) / 2f
    if (barRadius <= 0f || fabRadius <= 0f || reach <= 0f) return null
    val barCap = Offset(fab.center.x.coerceIn(bar.left + barRadius, bar.right - barRadius), bar.center.y)
    val fabAxis = (fab.width - fab.height).coerceAtLeast(0f) / 2f
    val fabVerticalAxis = (fab.height - fab.width).coerceAtLeast(0f) / 2f
    val fabCap = Offset(
        barCap.x.coerceIn(fab.center.x - fabAxis, fab.center.x + fabAxis),
        barCap.y.coerceIn(fab.center.y - fabVerticalAxis, fab.center.y + fabVerticalAxis)
    )
    val vector = fabCap - barCap
    val distance = vector.getDistance()
    if (distance <= 0f || abs(vector.x) < abs(vector.y) || vector.x * fabTranslationX >= 0f) return null
    val gap = distance - barRadius - fabRadius
    if (gap >= reach || gap < -reach) return null
    val unit = vector / distance
    val closeness = 1f - gap.coerceAtLeast(0f) / reach
    val eased = closeness * closeness * (3f - 2f * closeness)
    val width = min(barRadius, fabRadius) * 0.46f * eased
    if (width < 0.45f) return null
    val overlap = width * 0.55f + 0.5f
    val start = barCap + unit * (barRadius - overlap)
    val end = fabCap - unit * (fabRadius - overlap)
    if ((end.x - start.x) * unit.x + (end.y - start.y) * unit.y <= 0f) return null
    val padding = width * 1.2f
    val bounds = Rect(
        minOf(start.x, end.x) - padding, minOf(start.y, end.y) - padding,
        maxOf(start.x, end.x) + padding, maxOf(start.y, end.y) + padding
    )
    return GlassJoin(bounds, start, end, width)
}

@Composable
fun BoxScope.ExperimentalGlassJoin(
    backdrop: BackdropState,
    compactProgress: Float,
    hasFab: Boolean,
    content: @Composable BoxScope.() -> Unit
) {
    if (!LocalGlassExperiments.current.connection) {
        content()
        return
    }
    val tracking = hasFab && !LocalMotion.current.reduced && compactProgress >= 0.94f
    val contacts = remember(tracking) { if (tracking) GlassContacts() else null }
    Box(Modifier.matchParentSize()) {
        if (contacts != null) JoinBehindControls(backdrop, contacts)
        CompositionLocalProvider(LocalGlassContacts provides contacts) {
            content()
        }
    }
}

@Composable
private fun BoxScope.JoinBehindControls(state: BackdropState, contacts: GlassContacts) {
    val density = LocalDensity.current
    var root by remember { mutableStateOf<Offset?>(null) }
    val origin = root
    val bar = contacts.bar
    val fab = contacts.fab
    val join = if (bar != null && fab != null) {
        glassJoin(bar, fab, with(density) { 4.dp.toPx() }, contacts.fabTranslationX)
    } else null
    Box(Modifier.matchParentSize().onGloballyPositioned { root = it.positionInRoot() })
    if (origin == null || join == null) return

    val bounds = join.bounds
    val direction = (join.end - join.start).let { it / it.getDistance() }
    val side = Offset(-direction.y, direction.x) * join.width
    val a = join.start - bounds.topLeft
    val b = join.end - bounds.topLeft
    val waist = side * 0.38f
    val span = b - a
    val first = a + span * 0.28f
    val middle = a + span * 0.5f
    val last = b - span * 0.28f
    val tip = direction * (join.width * 0.65f)
    val shape = GenericShape { _, _ ->
        moveTo(a.x + side.x, a.y + side.y)
        cubicTo(first.x + side.x, first.y + side.y, first.x + waist.x, first.y + waist.y,
            middle.x + waist.x, middle.y + waist.y)
        cubicTo(last.x + waist.x, last.y + waist.y, last.x + side.x, last.y + side.y,
            b.x + side.x, b.y + side.y)
        cubicTo(b.x + side.x + tip.x, b.y + side.y + tip.y,
            b.x - side.x + tip.x, b.y - side.y + tip.y, b.x - side.x, b.y - side.y)
        cubicTo(last.x - side.x, last.y - side.y, last.x - waist.x, last.y - waist.y,
            middle.x - waist.x, middle.y - waist.y)
        cubicTo(first.x - waist.x, first.y - waist.y, first.x - side.x, first.y - side.y,
            a.x - side.x, a.y - side.y)
        cubicTo(a.x - side.x - tip.x, a.y - side.y - tip.y,
            a.x + side.x - tip.x, a.y + side.y - tip.y, a.x + side.x, a.y + side.y)
        close()
    }
    val color = MaterialTheme.colorScheme.surface.copy(alpha = 0.23f)
    val backdrop = rememberRecordedBackdrop(state)
    with(density) {
        Box(
            Modifier.absoluteOffset((bounds.left - origin.x).toDp(), (bounds.top - origin.y).toDp())
                .size(bounds.width.toDp(), bounds.height.toDp())
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = { blur(4.dp.toPx()) },
                    highlight = null,
                    shadow = null,
                    onDrawSurface = { drawRect(color) }
                )
        )
    }
}
