package com.timetrace.feature.note

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteReadingChromeTest {
    @Test
    fun shortContentAndReachingTopKeepControlsVisible() {
        val chrome = NoteReadingChrome(56f, 16f)
        chrome.onScroll(50f, 50, 50)
        assertFalse(chrome.hidden)
        chrome.onScroll(70f, 70, 300)
        assertTrue(chrome.hidden)
        chrome.onScroll(-1f, 0, 300)
        assertFalse(chrome.hidden)
    }

    @Test
    fun directionalThresholdsIgnoreSmallReversals() {
        val chrome = NoteReadingChrome(56f, 16f)
        chrome.onScroll(32f, 32, 300)
        assertFalse(chrome.hidden)
        chrome.onScroll(25f, 57, 300)
        assertTrue(chrome.hidden)
        chrome.onScroll(-8f, 49, 300)
        chrome.onScroll(2f, 51, 300)
        chrome.onScroll(-9f, 42, 300)
        assertTrue(chrome.hidden)
        chrome.onScroll(-7f, 35, 300)
        assertFalse(chrome.hidden)
    }
}
