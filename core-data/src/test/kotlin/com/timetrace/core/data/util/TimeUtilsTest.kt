package com.timetrace.core.data.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class TimeUtilsTest {

    private fun millisOf(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0): Long =
        LocalDateTime.of(year, month, day, hour, minute)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    @Test
    fun startOfDay_landsOnLocalMidnight() {
        val noon = millisOf(2026, 5, 17, 12, 34)
        val start = TimeUtils.startOfDay(noon)
        assertEquals(0, TimeUtils.toLocalDateTime(start).hour)
        assertEquals(0, TimeUtils.toLocalDateTime(start).minute)
        assertEquals(LocalDate.of(2026, 5, 17), TimeUtils.toLocalDate(start))
    }

    @Test
    fun startOfDay_isIdempotent() {
        val once = TimeUtils.startOfDay(System.currentTimeMillis())
        assertEquals(once, TimeUtils.startOfDay(once))
    }

    @Test
    fun endOfDay_isTheLastMillisecondOfTheSameDay() {
        val day = millisOf(2026, 5, 17, 9, 0)
        val end = TimeUtils.endOfDay(day)
        assertEquals(LocalDate.of(2026, 5, 17), TimeUtils.toLocalDate(end))
        assertEquals(TimeUtils.startOfDay(day) + 86_400_000L - 1, end)
    }

    @Test
    fun shiftDays_usesCalendarDays() {
        val base = TimeUtils.startOfDay(millisOf(2026, 3, 14, 8, 30))
        assertEquals(LocalDate.of(2026, 3, 15), TimeUtils.toLocalDate(TimeUtils.shiftDays(base, 1)))
        assertEquals(LocalDate.of(2026, 3, 13), TimeUtils.toLocalDate(TimeUtils.shiftDays(base, -1)))
    }

    @Test
    fun shiftDays_crossesMonthAndYearBoundaries() {
        val newYear = TimeUtils.startOfDay(millisOf(2025, 12, 31, 23, 0))
        assertEquals(LocalDate.of(2026, 1, 1), TimeUtils.toLocalDate(TimeUtils.shiftDays(newYear, 1)))
    }

    @Test
    fun shiftMonths_clampsToTheShorterMonth() {
        val endOfJan = TimeUtils.startOfDay(millisOf(2026, 1, 31))
        assertEquals(LocalDate.of(2026, 2, 28), TimeUtils.toLocalDate(TimeUtils.shiftMonths(endOfJan, 1)))
    }

    @Test
    fun daysBetween_countsCalendarDays() {
        val from = TimeUtils.startOfDay(millisOf(2026, 5, 1))
        val to = TimeUtils.startOfDay(millisOf(2026, 5, 10))
        assertEquals(9L, TimeUtils.daysBetween(from, to))
        assertEquals(-9L, TimeUtils.daysBetween(to, from))
    }

    @Test
    fun describeDay_labelsTheThreeCommonOffsets() {
        val today = TimeUtils.today()
        assertEquals("今天", TimeUtils.describeDay(today))
        assertEquals("昨天", TimeUtils.describeDay(TimeUtils.shiftDays(today, -1)))
        assertEquals("明天", TimeUtils.describeDay(TimeUtils.shiftDays(today, 1)))
    }

    @Test
    fun describeDay_fallsBackToADateForDistantDays() {
        val far = TimeUtils.shiftDays(TimeUtils.today(), 30)
        val label = TimeUtils.describeDay(far)
        assertTrue("unexpected label: " + label, label.contains("月"))
    }

    @Test
    fun formatCountdown_rendersMinutesAndSeconds() {
        assertEquals("25:00", TimeUtils.formatCountdown(25 * 60_000L))
        assertEquals("00:09", TimeUtils.formatCountdown(9_400L))
        assertEquals("01:00", TimeUtils.formatCountdown(60_000L))
    }

    @Test
    fun formatCountdown_clampsNegativeInput() {
        assertEquals("00:00", TimeUtils.formatCountdown(-5_000L))
    }

    @Test
    fun formatRelative_reportsVeryRecentAsJustNow() {
        assertEquals("刚刚", TimeUtils.formatRelative(System.currentTimeMillis() - 5_000L))
    }

    @Test
    fun isToday_matchesTheCurrentDay() {
        assertTrue(TimeUtils.isToday(System.currentTimeMillis()))
        assertTrue(!TimeUtils.isToday(TimeUtils.shiftDays(TimeUtils.today(), -1)))
    }
}
