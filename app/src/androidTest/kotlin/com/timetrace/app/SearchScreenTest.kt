package com.timetrace.app

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.timetrace.core.ui.theme.TimeTraceTheme
import com.timetrace.feature.note.SearchScreen
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pins down the search bug that shipped twice: with an empty query the repository answered
 * "everything", and a debounce let that stale list sit under the first typed character, so
 * one keystroke flashed the whole library before the real hits replaced it.
 */
@RunWith(AndroidJUnit4::class)
class SearchScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun pinyinInitialsFindAChineseTitle() {
        val graph = TestGraph()
        runBlocking {
            graph.notes.create(title = "会议记录", content = "讨论排期")
            graph.notes.create(title = "购物清单", content = "西红柿")
        }

        compose.setContent {
            TimeTraceTheme(dynamicColor = false) {
                SearchScreen(
                    noteRepository = graph.notes,
                    todoRepository = graph.todos,
                    tagRepository = graph.tags,
                    settingsRepository = graph.settings,
                    onOpenNote = { _, _ -> },
                    onOpenTodo = {},
                    onBack = {}
                )
            }
        }

        compose.onNode(hasSetTextAction()).performTextInput("hyjl")
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("会议记录", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("购物清单", substring = true).assertDoesNotExist()

        graph.close()
    }

    @Test
    fun pinyinAndChineseTermsAreAnded() {
        val graph = TestGraph()
        runBlocking {
            graph.notes.create(title = "会议记录", content = "讨论排期与预算")
            graph.notes.create(title = "会议纪要", content = "参会人名单")
        }

        compose.setContent {
            TimeTraceTheme(dynamicColor = false) {
                SearchScreen(
                    noteRepository = graph.notes,
                    todoRepository = graph.todos,
                    tagRepository = graph.tags,
                    settingsRepository = graph.settings,
                    onOpenNote = { _, _ -> },
                    onOpenTodo = {},
                    onBack = {}
                )
            }
        }

        // One word is answered by pinyin, the other literally: both must still narrow the
        // result to the memo that has 预算 in it.
        compose.onNode(hasSetTextAction()).performTextInput("hy 预算")
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("会议记录", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("会议纪要", substring = true).assertDoesNotExist()

        graph.close()
    }

    @Test
    fun narrowingSearchShowsOnlyMatchesAndNeverTheWholeLibrary() {
        val graph = TestGraph()
        runBlocking {
            graph.notes.create(title = "会议记录", content = "讨论排期")
            graph.notes.create(title = "购物清单", content = "西红柿")
        }

        compose.setContent {
            TimeTraceTheme(dynamicColor = false) {
                SearchScreen(
                    noteRepository = graph.notes,
                    todoRepository = graph.todos,
                    tagRepository = graph.tags,
                    settingsRepository = graph.settings,
                    onOpenNote = { _, _ -> },
                    onOpenTodo = {},
                    onBack = {}
                )
            }
        }

        compose.onNode(hasSetTextAction()).performTextInput("会议")
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("会议记录", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("购物清单", substring = true).assertDoesNotExist()

        compose.onNode(hasSetTextAction()).performTextClearance()
        compose.onNode(hasSetTextAction()).performTextInput("zzz")
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("没有找到", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("会议记录", substring = true).assertDoesNotExist()

        graph.close()
    }
}
