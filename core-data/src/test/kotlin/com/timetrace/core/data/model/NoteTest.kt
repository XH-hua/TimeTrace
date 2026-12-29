package com.timetrace.core.data.model

import com.timetrace.core.data.local.entity.toDomain
import com.timetrace.core.data.local.entity.toEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun presetColors_keepLegacyIndices() {
        val colors = listOf(NoteColor.NONE, NoteColor.RED, NoteColor.ORANGE, NoteColor.YELLOW,
            NoteColor.GREEN, NoteColor.BLUE, NoteColor.PURPLE)
        assertEquals(colors, NoteColor.entries)
        colors.forEachIndexed { index, color ->
            assertTrue(NoteColor.isValidRaw(index))
            assertEquals(color, NoteColor.fromRaw(index))
            assertEquals(index, color.ordinal)
            assertEquals(index == 0, color.isNone)
            assertEquals(index != 0, color.isPreset)
            assertNull(color.customArgb)
        }
    }

    @Test
    fun customColors_forceOpaqueAlphaAndRejectInvalidRawValues() {
        val color = NoteColor.custom(0x123456)
        assertEquals(0xFF123456.toInt(), color.raw)
        assertEquals(color.raw, color.customArgb)
        assertTrue(color.isCustom)
        assertFalse(color.isPreset)
        assertNull(color.presetIndex)
        assertEquals(-1, color.ordinal)
        for (raw in listOf(0xFF000000.toInt(), color.raw, -1)) {
            assertTrue(NoteColor.isValidRaw(raw))
            assertEquals(raw, NoteColor.fromRaw(raw).raw)
        }
        for (raw in listOf(7, 999, -0x02000000, 0xFEFFFFFF.toInt(), Int.MIN_VALUE)) {
            assertFalse(NoteColor.isValidRaw(raw))
            assertEquals(NoteColor.NONE, NoteColor.fromRaw(raw))
        }
    }

    @Test
    fun entityRoundTrip_preservesPresetAndCustomColors() {
        for (color in NoteColor.entries + NoteColor.custom(0x7A8B9C)) {
            val original = note("title", "body").copy(color = color)
            val entity = original.toEntity()
            assertEquals(color.raw, entity.color)
            assertEquals(original, entity.toDomain())
        }
    }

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
