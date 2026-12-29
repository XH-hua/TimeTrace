package com.timetrace.feature.note

import com.timetrace.core.data.model.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoteCardPreviewTest {

    private fun note(title: String = "", content: String = "") = Note(
        id = "n1",
        title = title,
        content = content,
        createdAt = 1L,
        updatedAt = 1L
    )

    @Test
    fun formatPreviewLine_rendersChecklistBulletAndSkipsDivider() {
        assertEquals("☐ 买牛奶", formatPreviewLine("- [ ] 买牛奶"))
        assertEquals("☑ 拿快递", formatPreviewLine("- [x] 拿快递"))
        assertEquals("☑ 完成", formatPreviewLine("- [X] 完成"))
        assertEquals("• 清单一项", formatPreviewLine("- 清单一项"))
        assertEquals("• 星号一项", formatPreviewLine("* 星号一项"))
        assertNull(formatPreviewLine("---"))
        assertNull(formatPreviewLine("   "))
    }

    @Test
    fun previewTitleAndSummary_skipDividersAndCleanChecklistSyntax() {
        val item = note(content = "---\n- [ ] 买牛奶\n- [x] 拿快递")
        assertEquals("☐ 买牛奶", notePreviewTitle(item))
        assertEquals("☐ 买牛奶", notePreviewSummary(item, firstLineAsTitle = false))
        assertEquals("☑ 拿快递", notePreviewSummary(item, firstLineAsTitle = true))
    }

    @Test
    fun previewTitle_keepsExplicitTitleAndSkipsDuplicateBodyLine() {
        val item = note(title = "购物清单", content = "购物清单\n- [ ] 苹果")
        assertEquals("购物清单", notePreviewTitle(item))
        assertEquals("☐ 苹果", notePreviewSummary(item, firstLineAsTitle = false))
    }
}
