package com.timetrace.feature.todo

import com.timetrace.core.data.util.TimeUtils
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class TodoDateTimeLogicTest {
    private fun assertMonth(month: YearMonth, leadingBlanks: Int, days: Int) {
        val weeks = todoMonthWeeks(month)
        assertEquals(6, weeks.size)
        weeks.forEach { assertEquals(7, it.size) }
        val expected = List(leadingBlanks) { null } +
            (1..days).map { month.atDay(it) } +
            List(42 - leadingBlanks - days) { null }
        assertEquals(month.toString(), expected, weeks.flatten())
    }

    @Test fun mondayStartPlacesFirstDayInFirstColumn() {
        assertMonth(YearMonth.of(2024, 1), leadingBlanks = 0, days = 31)
    }

    @Test fun sundayStartKeepsLastTwoDaysInSixthWeek() {
        assertMonth(YearMonth.of(2024, 12), leadingBlanks = 6, days = 31)
    }

    @Test fun leapFebruaryStartsOnThursdayAndIncludesThe29th() {
        assertMonth(YearMonth.of(2024, 2), leadingBlanks = 3, days = 29)
    }

    @Test fun commonFebruaryStartsOnSaturdayAndEndsOnThe28th() {
        assertMonth(YearMonth.of(2025, 2), leadingBlanks = 5, days = 28)
    }

    @Test fun fourWeekFebruaryRetainsTwoEmptyRows() {
        assertMonth(YearMonth.of(2021, 2), leadingBlanks = 0, days = 28)
    }

    @Test fun decemberToJanuaryAndBackUsesTheCorrectYearAndWeekday() {
        val december = YearMonth.of(2024, 12)
        val january = december.plusMonths(1)
        val first = todoMonthWeeks(january).first()
        assertEquals(LocalDate.of(2025, 1, 1), first[2])
        val last = todoMonthWeeks(january.minusMonths(1)).last()
        assertEquals(LocalDate.of(2024, 12, 31), last[1])
    }

    @Test fun nextMondaySkipsTodayAndCanCrossTheYear() {
        val monday = LocalDate.of(2024, 12, 30)
        assertEquals(monday, todoNextMonday(LocalDate.of(2024, 12, 29)))
        assertEquals(LocalDate.of(2025, 1, 6), todoNextMonday(monday))
    }

    private fun LocalDate.millisAt(hour: Int, minute: Int): Long =
        atTime(hour, minute).atZone(TimeUtils.zone).toInstant().toEpochMilli()

    @Test fun confirmingAnEveningSelectionReturnsLocalMidnightOnLeapDay() {
        val date = LocalDate.of(2024, 2, 29)
        val initial = date.millisAt(23, 59)
        val selected = TimeUtils.toLocalDate(initial)
        assertEquals(date, selected)
        assertEquals(date.millisAt(0, 0), TimeUtils.startOfDay(selected))
        assertEquals(date.millisAt(0, 0), TimeUtils.startOfDay(initial))
    }

    @Test fun reminderTimesPreserve24HourValuesAndLeadingZeros() {
        val date = LocalDate.of(2025, 1, 15)
        for ((time, label) in listOf(
            LocalTime.MIDNIGHT to "00:00",
            LocalTime.of(9, 5) to "09:05",
            LocalTime.NOON to "12:00",
            LocalTime.of(23, 59) to "23:59"
        )) {
            val millis = date.millisAt(time.hour, time.minute)
            assertEquals(date.atTime(time), TimeUtils.toLocalDateTime(millis))
            assertEquals(label, TimeUtils.formatTime(millis))
        }
    }

    @Test fun dayNavigationAcrossNewYearNormalizesToLocalMidnightBothWays() {
        val december = LocalDate.of(2024, 12, 31)
        val january = LocalDate.of(2025, 1, 1)
        assertEquals(january.millisAt(0, 0), TimeUtils.shiftDays(december.millisAt(23, 59), 1))
        assertEquals(december.millisAt(0, 0), TimeUtils.shiftDays(january.millisAt(12, 30), -1))
    }
}
