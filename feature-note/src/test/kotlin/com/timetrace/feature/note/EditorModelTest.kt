package com.timetrace.feature.note

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.model.Note
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditorModelTest {
    @Test
    fun todoUsesOnlyTheDisplayedTitle() {
        assertEquals("标题", todoTitle("标题", "首行", true))
        assertEquals("首行", todoTitle("", " 首行\r\n正文", true))
        assertEquals("无标题", todoTitle("", "首行", false))
        assertEquals("无标题", todoTitle("", "\n正文", true))
    }

    @Test
    fun finishingCompositionKeepsLatestTextAsOneUndoStep() {
        val history = NoteEditHistory("", "早")
        history.updateBody(TextFieldValue("早s", TextRange(2), TextRange(1, 2)))
        history.updateBody(TextFieldValue("早上", TextRange(2), TextRange(1, 2)))
        history.finishComposition()
        history.finishComposition()
        assertEquals(TextFieldValue("早上", TextRange(2)), history.fields.body)
        history.undo()
        assertEquals("早", history.fields.body.text)
        assertFalse(history.canUndo)
        history.redo()
        assertEquals("早上", history.fields.body.text)
    }

    @Test
    fun finishingTitleCompositionPreservesText() {
        val history = NoteEditHistory("", "正文")
        history.updateTitle(TextFieldValue("标题", TextRange(2), TextRange(0, 2)))
        history.finishComposition()
        assertEquals(TextFieldValue("标题", TextRange(2)), history.fields.title)
        history.undo()
        assertEquals("", history.fields.title.text)
    }

    @Test
    fun lockDuringLoadDiscardsLatePlaintext() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val unlocked = MutableStateFlow(true)
        val load = CompletableDeferred<Note>()
        val model = PrivateEditorViewModel(
            unlocked, flowOf(emptyList()), { load.await() },
            { error("unexpected save") }, { error("unexpected delete") }, { error("unexpected publish") }
        )
        try {
            model.load("private")
            unlocked.value = false
            load.complete(Note("private", title = "标题", content = "正文", createdAt = 1L, updatedAt = 1L))
            assertTrue(model.locked.value)
            assertEquals(PrivateEditorViewModel.LoadState.UNAVAILABLE, model.loadState.value)
            assertEquals("", model.title.value)
            assertEquals("", model.content.value)
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun stopSealsBeforeLockAndBackWaitsForQueuedWrite() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val unlocked = MutableStateFlow(true)
        val gate = CompletableDeferred<Unit>()
        val writes = mutableListOf<String>()
        val model = PrivateEditorViewModel(
            unlocked, flowOf(emptyList()),
            { Note(it, createdAt = 1L, updatedAt = 1L) },
            { snapshot ->
                check(unlocked.value)
                suspend { gate.await(); writes.add(snapshot.content); Unit }
            },
            { error("unexpected delete") }, { error("unexpected publish") }
        )
        try {
            model.load("private")
            assertNull(model.preferenceId)
            model.onContentChange("旧")
            model.flush()
            model.onContentChange("最后输入")
            var returned = false
            model.flush { returned = true }
            assertFalse(returned)
            unlocked.value = false
            assertTrue(model.locked.value)
            model.onContentChange("锁后输入")
            assertEquals("", model.content.value)
            gate.complete(Unit)
            assertEquals(listOf("旧", "最后输入"), writes)
            assertEquals("", model.content.value)
            assertTrue(returned)
            model.flush { fail("locked") }
            assertEquals(2, writes.size)
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun fastSaveStaysIdleAndLockClearsDraftsAfterQueuedWrite() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val unlocked = MutableStateFlow(true)
        val gate = CompletableDeferred<Unit>()
        val writes = mutableListOf<String>()
        val states = mutableListOf<SaveState>()
        val model = PrivateEditorViewModel(
            unlocked, flowOf(emptyList()),
            { Note(it, title = "原标题", content = "原正文", createdAt = 1L, updatedAt = 1L) },
            { snapshot ->
                check(unlocked.value)
                suspend {
                    if (snapshot.content == "慢写") gate.await()
                    writes.add(snapshot.content)
                    Unit
                }
            },
            { error("unexpected delete") }, { error("unexpected publish") }
        )
        try {
            val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
                model.saveState.collect { states.add(it) }
            }
            model.load("private")
            assertEquals(PrivateEditorViewModel.LoadState.READY, model.loadState.value)
            model.onTitleChange("新标题")
            model.onContentChange("快写")
            model.flush()
            assertEquals(listOf("快写"), writes)
            assertTrue(states.isNotEmpty())
            assertTrue(states.all { it == SaveState.IDLE })
            assertEquals("新标题", model.title.value)
            assertEquals("快写", model.content.value)

            model.onTitleChange("待锁标题")
            model.onContentChange("慢写")
            model.flush()
            unlocked.value = false
            assertTrue(model.locked.value)
            assertEquals("", model.title.value)
            assertEquals("", model.content.value)
            gate.complete(Unit)
            assertEquals(listOf("快写", "慢写"), writes)
            assertEquals("", model.title.value)
            assertEquals("", model.content.value)
            assertTrue(states.all { it == SaveState.IDLE })
            collector.cancel()
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }
}
