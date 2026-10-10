package com.timetrace.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * How far the theme peel's circle has to travel.
 *
 * The peel is otherwise verified by eye — mid-reveal screenshots on a device are the only honest
 * evidence for "the circle reveals the real interface" — but this one property is arithmetic,
 * and it has a failure mode that is easy to ship and hard to notice: a circle that ends just
 * short of a corner leaves a wedge of the *old* theme sitting in it forever, because the sheet
 * is removed on the same frame the animation ends. So the assertion is not "the radius looks
 * about right" but "every corner is inside the circle at the end, from any origin".
 */
class ThemePeelTest {

    private val screen = Size(1080f, 2400f)

    private fun cornersCovered(origin: Offset) {
        val reach = peelReach(screen, origin)
        val corners = listOf(
            Offset(0f, 0f),
            Offset(screen.width, 0f),
            Offset(0f, screen.height),
            Offset(screen.width, screen.height)
        )
        for (corner in corners) {
            val distance = (corner - origin).getDistance()
            assertTrue(
                "corner $corner is $distance away but the circle only reaches $reach from $origin",
                distance <= reach + 0.01f
            )
        }
    }

    @Test
    fun reach_coversEveryCornerFromTheCentre() = cornersCovered(Offset(540f, 1200f))

    @Test
    fun reach_coversEveryCornerFromACorner() = cornersCovered(Offset.Zero)

    /** The real case: a chip near the top of the screen. */
    @Test
    fun reach_coversEveryCornerFromAThemeChip() = cornersCovered(Offset(551f, 465f))

    @Test
    fun reach_coversEveryCornerFromBelowTheFold() = cornersCovered(Offset(1000f, 2300f))

    @Test
    fun reach_isThePerAxisMaximumNotTheDistanceToTheOrigin() {
        // From the centre the answer is the half-extent diagonal. A reach built from
        // `hypot(origin.x, origin.y)` — the distance to the top-left corner, which is the
        // shape a "grow a circle" implementation tends to reach for — would give the same
        // answer here by accident, which is why the chip and off-centre cases above exist.
        val expected = kotlin.math.hypot(540f, 1200f)
        assertTrue(kotlin.math.abs(peelReach(screen, Offset(540f, 1200f)) - expected) < 0.01f)
    }
}
