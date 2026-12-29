package com.timetrace.feature.note

import org.junit.Assert.*
import org.junit.Test

class NoteLinksTest {
    @Test fun urlsKeepOriginalSpellingAndDropSentencePunctuation() {
        val text = "访问“https://example.com/a?x=1&y=2”，再看WWW.Example-site.COM/path。http://example.org!"
        val links = detectLinks(text)
        assertEquals(listOf("https://example.com/a?x=1&y=2", "WWW.Example-site.COM/path", "http://example.org"),
            links.map { it.raw })
        assertEquals("https://WWW.Example-site.COM/path", links[1].uri)
        assertEquals(links.first().raw, links.first().uri)
        assertEquals("https://www.example.com", detectLinks("www.example.com").single().uri)
        assertTrue(detectLinks("www.local https://").isEmpty())
        for (link in links) {
            assertEquals(LinkKind.URL, link.kind)
            assertEquals(link.raw, text.substring(link.start, link.end))
        }
    }

    @Test fun balancedParenthesesStayInsideUrl() {
        val url = "https://en.wikipedia.org/wiki/Function_(mathematics)"
        for (suffix in listOf(").", ")]}", ".,;:!?", "，。！？；：、）》】”’")) {
            assertEquals(url, detectLinks("(" + url + suffix).single().raw)
        }
    }

    @Test fun phoneUrisStripOnlySeparators() {
        for ((raw, number) in listOf(
            "13812345678" to "13812345678",
            "138-1234-5678" to "13812345678",
            "138 1234 5678" to "13812345678",
            "+86 138 1234 5678" to "+8613812345678",
            "8613812345678" to "8613812345678",
            "010-88886666" to "01088886666",
            "0755-12345678" to "075512345678",
            "021-1234567" to "0211234567",
            "400-123-4567" to "4001234567",
            "800-123-4567" to "8001234567"
        )) {
            val link = detectLinks("电话：" + raw + "。").single()
            assertEquals(DetectedLink(LinkKind.PHONE, 3, 3 + raw.length, raw, "tel:$number"), link)
        }
    }

    @Test fun datesTimesAmountsAndEmbeddedNumbersAreNotPhones() {
        val text = "2026-12-30 12:30 12345678901234567890 913812345678 138123456789 " +
            "￥123,456.78 9988.00 ￥13812345678 13812345678.00 0.13812345678 " +
            "A13812345678 13812345678Z 11010519491231002X 12345678901"
        assertTrue(detectLinks(text).isEmpty())
    }

    @Test fun urlsTakePriorityAndLinksStayInSourceOrder() {
        val text = "13812345678 https://example.com/13812345678，010-88886666 www.test.com/400-123-4567"
        val links = detectLinks(text)
        assertEquals(listOf(LinkKind.PHONE, LinkKind.URL, LinkKind.PHONE, LinkKind.URL), links.map { it.kind })
        assertTrue(links.zipWithNext().all { (left, right) -> left.end <= right.start })
        for (link in links) assertEquals(link.raw, text.substring(link.start, link.end))
    }

    @Test fun linkAtUsesHalfOpenTextOffsets() {
        val links = detectLinks("📞 13812345678，www.example.com。")
        assertEquals(3, links.first().start)
        for (link in links) {
            assertNull(linkAt(links, link.start - 1))
            assertSame(link, linkAt(links, link.start))
            assertSame(link, linkAt(links, link.end - 1))
            assertNull(linkAt(links, link.end))
        }
        assertNull(linkAt(emptyList(), 0))
    }
}
