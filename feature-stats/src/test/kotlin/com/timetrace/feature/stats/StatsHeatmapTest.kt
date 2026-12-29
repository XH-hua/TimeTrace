package com.timetrace.feature.stats

import com.timetrace.core.data.local.dao.DailyFocusRow
import com.timetrace.core.data.local.dao.DailyTodoStatRow
import com.timetrace.core.data.util.TimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StatsHeatmapTest {

    @Test
    fun zeroActivityHasLevelZeroEvenWhenTheWholePeriodIsEmpty() {
        assertEquals(0, heatmapLevelOf(0, 0))
        assertEquals(0, heatmapLevelOf(0, 20))
        val grid = grid(HeatmapRange.MONTH, "2024-02-15")
        assertEquals(0, grid.maxValue)
        assertTrue(grid.monthRows.flatten().all { it?.level == 0 })
    }

    @Test
    fun zeroMaximumAlwaysGivesLevelZero() {
        assertEquals(0, heatmapLevelOf(1, 0))
        assertEquals(0, heatmapLevelOf(5, -1))
    }

    @Test
    fun exactQuarterThresholdsStayInTheLowerBucket() {
        assertEquals(
            listOf(1, 1, 2, 2, 3, 3, 4, 4),
            listOf(1, 5, 6, 10, 11, 15, 16, 20).map { heatmapLevelOf(it, 20) }
        )
        assertEquals(listOf(1, 2, 2, 3, 4, 4), (1..6).map { heatmapLevelOf(it, 6) })
        assertEquals(4, heatmapLevelOf(1, 1))
    }

    @Test
    fun leapFebruaryUsesWholeWeeksAndCombinesBothMetricsByDay() {
        val leapDay = day("2024-02-29")
        val grid = grid(
            HeatmapRange.MONTH, "2024-02-15", HeatmapMetric.SCORE,
            listOf(DailyFocusRow(leapDay, 20, 2), DailyFocusRow(day("2024-02-28"), 10, 1)),
            listOf(DailyTodoStatRow(leapDay, total = 3, completed = 2))
        )
        assertTrue(grid.yearColumns.isEmpty())
        assertWeeks(grid.monthRows, 5, "2024-01-29", "2024-03-03")
        assertEquals(40, grid.maxValue)
        assertEquals(HeatmapDay(leapDay, 40, 4, 2, 3, 20, 2), grid.monthRows[4][3])
        assertEquals(1, grid.monthRows[4][2]?.level)
    }

    @Test
    fun leapYearStartingOnSundayIncludesBothPartialWeeks() {
        val grid = grid(HeatmapRange.YEAR, "2012-07-01")
        assertTrue(grid.monthRows.isEmpty())
        assertWeeks(grid.yearColumns, 54, "2011-12-26", "2013-01-06")
    }

    @Test
    fun durationClampsNegativeMinutesAndOmitsZeroUnits() {
        assertEquals("0 分钟", formatStatsDuration(-1))
        assertEquals("0 分钟", formatStatsDuration(0))
        assertEquals("59 分钟", formatStatsDuration(59))
        assertEquals("1 小时", formatStatsDuration(60))
        assertEquals("2 小时 1 分钟", formatStatsDuration(121))
    }

    private fun day(date: String) = TimeUtils.startOfDay(LocalDate.parse(date))

    private fun assertWeeks(weeks: List<List<HeatmapDay?>>, count: Int, first: String, last: String) {
        assertEquals(count, weeks.size)
        assertTrue(weeks.all { it.size == 7 })
        val dates = weeks.flatten().map { TimeUtils.toLocalDate(requireNotNull(it).date) }
        assertEquals(LocalDate.parse(last), dates.last())
        assertEquals(dates.indices.map { LocalDate.parse(first).plusDays(it.toLong()) }, dates)
    }

    private fun grid(
        range: HeatmapRange,
        date: String,
        metric: HeatmapMetric = HeatmapMetric.FOCUS_MINUTES,
        focus: List<DailyFocusRow> = emptyList(),
        todos: List<DailyTodoStatRow> = emptyList()
    ): HeatmapState {
        val anchor = day(date)
        val (from, to) = heatmapBoundsFor(range, anchor)
        return buildHeatmapState(range, metric, anchor, from, to, focus, todos)
    }
}
