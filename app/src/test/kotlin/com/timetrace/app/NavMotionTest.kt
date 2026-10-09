package com.timetrace.app

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The direction of a page move.
 *
 * This is the one piece of the transitions that is arithmetic rather than taste, and it is
 * worth a test because both ways of getting it wrong look like nothing at all in a
 * screenshot: a strip that slides the wrong way when you move right, or a tab switch that
 * is treated as "opening a page" and slides further than it should.
 *
 * The detail pages are the important negative case: their routes carry arguments
 * (`todo_editor?todoId={todoId}&date={date}`), so they are never in [Routes.tabs] and must
 * come back as 0 however they are spelled.
 */
class NavMotionTest {

    @Test
    fun tabStep_pointsForwardWhenTheTargetComesLaterInTheBar() {
        assertEquals(1, tabStep(Routes.NOTES, Routes.TODOS))
        assertEquals(1, tabStep(Routes.TODOS, Routes.FOCUS))
        assertEquals(1, tabStep(Routes.NOTES, Routes.STATS))
    }

    @Test
    fun tabStep_pointsBackwardsWhenTheTargetComesEarlier() {
        assertEquals(-1, tabStep(Routes.TODOS, Routes.NOTES))
        assertEquals(-1, tabStep(Routes.STATS, Routes.TODOS))
        assertEquals(-1, tabStep(Routes.FOCUS, Routes.NOTES))
    }

    @Test
    fun tabStep_isZeroForEverythingThatIsNotATabMove() {
        assertEquals(0, tabStep(Routes.NOTES, Routes.NOTES))
        assertEquals(0, tabStep(Routes.NOTES, Routes.SETTINGS))
        assertEquals(0, tabStep(Routes.NOTES, "${Routes.TODO_EDITOR}?${Routes.ARG_TODO_ID}={${Routes.ARG_TODO_ID}}"))
        assertEquals(0, tabStep(Routes.NOTES, Routes.NOTE_SEARCH))
    }

    @Test
    fun tabStep_survivesARouteItDoesNotKnow() {
        assertEquals(0, tabStep(null, Routes.NOTES))
        assertEquals(0, tabStep(Routes.NOTES, null))
        assertEquals(0, tabStep("something_else", Routes.NOTES))
    }
}
