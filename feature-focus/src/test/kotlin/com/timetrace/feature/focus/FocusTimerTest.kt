package com.timetrace.feature.focus

import com.timetrace.core.data.local.dao.FocusSessionDao
import com.timetrace.core.data.local.dao.TodoDao
import com.timetrace.core.data.local.entity.FocusSessionEntity
import com.timetrace.core.data.model.FocusKind
import com.timetrace.core.data.repository.FocusRepository
import com.timetrace.core.data.settings.AppSettings
import com.timetrace.core.data.settings.FocusFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class FocusTimerTest {
    // Keep clock and singleton access local to this fixture. Stop the live ticker
    // before changing a deadline so the next tick sees a consistent snapshot.
    private fun field(name: String) = FocusTimer::class.java.getDeclaredField(name).apply {
        isAccessible = true
    }

    private val saved = listOf(
        "cachedSettings", "roundsInCycle", "endAtMillis", "remainingMillis", "phaseStartAt",
        "appContext", "focusRepository", "tickJob"
    ).associateWith { field(it).get(null) }
    private val initialState = FocusTimer.state.value
    private val state get() = FocusTimer.state.value
    private val scope = field("scope").get(null) as CoroutineScope

    @After
    fun restoreTimer() {
        stopTicker()
        awaitWrites()
        saved.forEach { (name, value) -> field(name).set(null, value) }
        @Suppress("UNCHECKED_CAST")
        val mutable = field("_state").get(null) as MutableStateFlow<FocusTimerState>
        mutable.value = initialState
    }

    private fun stopTicker() {
        val job = field("tickJob").get(null) as Job?
        runBlocking { job?.cancelAndJoin() }
    }

    private fun awaitWrites() = runBlocking {
        withTimeout(5_000) { scope.coroutineContext[Job]!!.children.toList().joinAll() }
    }

    private fun start(kind: FocusKind = FocusKind.FOCUS) {
        FocusTimer.start("todo", "Read", kind)
        stopTicker()
    }

    private fun tickUntil(predicate: (FocusTimerState) -> Boolean) {
        FocusTimer::class.java.getDeclaredMethod("startTicking").apply { isAccessible = true }
            .invoke(FocusTimer)
        runBlocking { withTimeout(5_000) { FocusTimer.state.first(predicate) } }
        stopTicker()
    }

    private fun configure(flow: FocusFlow) {
        field("cachedSettings").set(null, AppSettings(
            focusMinutes = 12, shortBreakMinutes = 3, longBreakMinutes = 8,
            longBreakInterval = 2, focusFlow = flow
        ))
    }

    @Test
    fun startUsesOverrideAndTicksFromTheDeadline() {
        FocusTimer.start("todo", "Read", minutes = 7)
        stopTicker()
        assertEquals(FocusKind.FOCUS, state.phase)
        assertTrue(state.isRunning && state.hasSession)
        assertEquals(420, state.totalSeconds)
        assertEquals(420_000L, field("endAtMillis").getLong(null) - field("phaseStartAt").getLong(null))

        val deadline = System.currentTimeMillis() + 65_500L
        field("endAtMillis").setLong(null, deadline)
        val before = System.currentTimeMillis()
        tickUntil { it.remainingSeconds < 420 }
        val after = System.currentTimeMillis()
        val displayedMillis = state.remainingSeconds * 1000L
        assertTrue(displayedMillis >= deadline - after)
        assertTrue(displayedMillis < deadline - before + 1000L)
    }

    @Test
    fun pausePreservesMillisecondsAndResumeReanchorsTheDeadline() {
        start()
        val deadline = System.currentTimeMillis() + 83_456L
        field("endAtMillis").setLong(null, deadline)
        val beforePause = System.currentTimeMillis()
        FocusTimer.pause()
        val remaining = field("remainingMillis").getLong(null)
        assertTrue(remaining in (deadline - System.currentTimeMillis())..(deadline - beforePause))
        assertFalse(state.isRunning)
        assertTrue(state.hasSession)

        field("endAtMillis").setLong(null, 0L)
        tickUntil { it.remainingSeconds == ((remaining + 999) / 1000).toInt() }
        val beforeResume = System.currentTimeMillis()
        FocusTimer.resume()
        val afterResume = System.currentTimeMillis()
        stopTicker()
        assertTrue(state.isRunning)
        assertTrue(field("endAtMillis").getLong(null) in
            (beforeResume + remaining)..(afterResume + remaining))
    }

    @Test
    fun pauseAfterDeadlineClampsRemainingTimeToZero() {
        start()
        field("endAtMillis").setLong(null, System.currentTimeMillis() - 2_000)
        FocusTimer.pause()
        assertEquals(0L, field("remainingMillis").getLong(null))
        tickUntil { it.remainingSeconds == 0 }
        assertEquals(1f, state.progress, 0f)
    }

    @Test
    fun manualWaitsAtEachBoundaryAndEverySecondCompletionEarnsALongBreak() {
        configure(FocusFlow.MANUAL)
        start()
        expire()
        assertWaiting(FocusKind.SHORT_BREAK, 3, 1)
        start(state.phase)
        expire()
        assertWaiting(FocusKind.FOCUS, 12, 1)
        start(state.phase)
        expire()
        assertWaiting(FocusKind.LONG_BREAK, 8, 2)
    }

    private fun expire() {
        field("endAtMillis").setLong(null, System.currentTimeMillis() - 1)
        tickUntil { !it.hasSession }
    }

    private fun assertWaiting(phase: FocusKind, minutes: Int, rounds: Int) {
        assertEquals(phase, state.phase)
        assertEquals(minutes * 60, state.remainingSeconds)
        assertEquals(rounds, state.completedRounds)
        assertFalse(state.hasSession || state.isRunning)
        assertEquals("todo", state.todoId)
    }

    @Test
    fun autoBreakStartsOnlyTheBreakAndSkippingDoesNotEarnARound() {
        configure(FocusFlow.AUTO_BREAK)
        start()
        FocusTimer.skip()
        stopTicker()
        assertTrue(state.isRunning && state.hasSession)
        assertEquals(FocusKind.SHORT_BREAK, state.phase)
        assertEquals(0, state.completedRounds)
        FocusTimer.skip()
        assertWaiting(FocusKind.FOCUS, 12, 0)
    }

    @Test
    fun autoAllKeepsTheLinkedTodoAcrossBothTransitions() {
        configure(FocusFlow.AUTO_ALL)
        start()
        for (next in listOf(FocusKind.SHORT_BREAK, FocusKind.FOCUS)) {
            FocusTimer.skip()
            stopTicker()
            assertEquals(next, state.phase)
            assertTrue(state.isRunning && state.hasSession)
            assertEquals("todo", state.todoId)
            assertEquals("Read", state.todoTitle)
        }
    }

    @Test
    fun abandonRecordsOnlyWholeFocusMinutesAndIgnoresBreaks() {
        val rows = mutableListOf<FocusSessionEntity>()
        val focusDao = Proxy.newProxyInstance(
            javaClass.classLoader, arrayOf(FocusSessionDao::class.java)
        ) { _, method, args ->
            check(method.name == "upsert")
            rows.add(args[0] as FocusSessionEntity)
            Unit
        } as FocusSessionDao
        val todoDao = Proxy.newProxyInstance(
            javaClass.classLoader, arrayOf(TodoDao::class.java)
        ) { _, method, _ -> error(method.name) } as TodoDao
        field("focusRepository").set(null, FocusRepository(focusDao, todoDao))
        configure(FocusFlow.MANUAL)

        fun abandonAfter(kind: FocusKind, elapsed: Long): Long {
            start(kind)
            val startAt = System.currentTimeMillis() - elapsed
            field("phaseStartAt").setLong(null, startAt)
            FocusTimer.abandon()
            awaitWrites()
            assertFalse(state.hasSession || state.isRunning)
            return startAt
        }

        abandonAfter(FocusKind.FOCUS, 30_000)
        abandonAfter(FocusKind.SHORT_BREAK, 90_000)
        assertTrue(rows.isEmpty())
        val startAt = abandonAfter(FocusKind.FOCUS, 150_000)
        val row = rows.single()
        assertEquals(startAt, row.startAt)
        assertEquals("todo", row.todoId)
        assertEquals(12, row.plannedMinutes)
        assertEquals(2, row.actualMinutes)
        assertFalse(row.completed)
    }
}
