package com.timetrace.feature.note

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PrivacyListSwitchTest {

    @Test
    fun switchingFromTrashToNotesClearsDeletedRowsBeforeTheNewQueryEmits() = runTest {
        val filter = MutableStateFlow(PrivacyFilter.TRASH)
        val trash = MutableStateFlow(listOf("deleted private memo"))
        val notes = MutableStateFlow<List<String>>(emptyList())

        val visible = mutableListOf<List<String>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            filter.flatMapLatest { selected ->
            when (selected) {
                PrivacyFilter.TRASH -> trash.clearOnSubscription()
                PrivacyFilter.NOTES -> notes.clearOnSubscription()
            }
            }.collect { visible += it }
        }

        assertEquals(listOf("deleted private memo"), visible.last())

        filter.value = PrivacyFilter.NOTES

        assertTrue(visible.last().isEmpty())

        notes.value = listOf("live private memo")
        assertEquals(listOf("live private memo"), visible.last())
    }
}
