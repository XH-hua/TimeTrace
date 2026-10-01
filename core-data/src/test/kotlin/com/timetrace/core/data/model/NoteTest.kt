package com.timetrace.core.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteTest {

    private fun note(title: String, content: String) = Note(
        id = "id",
        title = title,
        content = content,
        createdAt = 0L,
        updatedAt = 0L
    )

    @Test
    fun summary_skipsBlankLinesAndTheTitleItself() {
        val subject = note("购物清单", "\n购物清单\n牛奶\n鸡蛋")
        assertEquals("牛奶", subject.summary)
    }

    @Test
    fun displayTitle_fallsBackToTheSummaryWhenTheTitleIsBlank() {
        val subject = note("", "  一些想法  ")
        assertEquals("一些想法", subject.displayTitle)
    }

    @Test
    fun displayTitle_usesPlaceholderWhenThereIsNothingAtAll() {
        assertEquals("无标题", note("", "").displayTitle)
    }

    @Test
    fun dailyStats_score_weightsCompletedTodosAndFocusMinutes() {
        val stats = DailyStats(date = 0L, completedTodos = 3, focusMinutes = 50)
        assertEquals(80, stats.score)
    }

    @Test
    fun homeOverview_averageIsAWholeWeek() {
        assertEquals(30, HomeOverview(weekFocusMinutes = 210).averageFocusMinutesPerDay)
    }
}
