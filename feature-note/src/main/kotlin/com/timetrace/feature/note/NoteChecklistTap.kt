package com.timetrace.feature.note

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.TextFieldValue

/** Nearest insertion offsets are not exact glyph hits; check the actual checkbox bounds. */
internal fun checkboxMarkerHit(
    text: String,
    nearestOffset: Int,
    position: Offset,
    bounds: (Int) -> Rect
): Int? {
    val marker = text.checklistMarkerAt(nearestOffset) ?: return null
    return marker.takeIf { bounds(marker).contains(position) }
}

internal fun checklistTapSampleIsShort(
    start: Offset,
    current: Offset,
    elapsedMs: Long,
    touchSlop: Float,
    longPressTimeoutMs: Long
): Boolean = elapsedMs in 0 until longPressTimeoutMs &&
    (current - start).getDistance() <= touchSlop

private fun checklistHit(
    value: TextFieldValue,
    layout: TextLayoutResult?,
    position: Offset
): Int? {
    if (layout == null || value.composition != null || !value.selection.collapsed ||
        layout.layoutInput.text.text != value.text ||
        position.x < 0 || position.y < 0 ||
        position.x >= layout.size.width || position.y >= layout.size.height
    ) return null
    return checkboxMarkerHit(value.text, layout.getOffsetForPosition(position), position, layout::getBoundingBox)
}

/**
 * Observe only while the normal body is already editing with the keyboard visible.
 * Do not consume *any* pointer event: BasicTextField keeps ownership of taps,
 * selection handles, long-press, scrolling and IME. A short touch on the actual
 * checkbox glyph is the only extra action, dispatched after the native tap.
 */
internal fun Modifier.noteChecklistTap(
    key: Any,
    isAllowed: () -> Boolean,
    value: () -> TextFieldValue,
    layout: () -> TextLayoutResult?,
    scrollPosition: () -> Int,
    onTap: (marker: Int, expectedText: String) -> Unit
): Modifier = pointerInput(key) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (down.type != PointerType.Touch || !isAllowed()) return@awaitEachGesture
        val before = value()
        val marker = checklistHit(before, layout(), down.position) ?: return@awaitEachGesture
        val scrollAtDown = scrollPosition()
        var valid = true
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Final)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            valid = valid && isAllowed() && scrollPosition() == scrollAtDown &&
                event.changes.none { it.id != down.id && (it.pressed || it.previousPressed) } &&
                checklistTapSampleIsShort(
                    down.position, change.position, change.uptimeMillis - down.uptimeMillis,
                    viewConfiguration.touchSlop, viewConfiguration.longPressTimeoutMillis
                )
            if (!change.pressed) {
                val after = value()
                if (valid && after.text == before.text &&
                    checklistHit(after, layout(), change.position) == marker
                ) onTap(marker, before.text)
                break
            }
        }
    }
}
