package com.timetrace.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.timetrace.core.ui.theme.TimeTraceTheme
import com.timetrace.feature.note.NoteEditorScreen
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicBoolean

/** Exercise the real editor and repository through the separate floating controls. */
@RunWith(AndroidJUnit4::class)
class NoteFloatingTopTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun readingControlsStaySeparateAndKeepTheExistingMenuAndReturnActions() {
        val graph = TestGraph()
        val id = runBlocking {
            graph.notes.create(title = "悬浮顶栏", content = (1..80).joinToString("\n") { "阅读第 $it 行" })
        }
        val returned = AtomicBoolean()
        try {
            compose.setContent {
                TimeTraceTheme(dynamicColor = false) {
                    NoteEditorScreen(
                        noteRepository = graph.notes,
                        todoRepository = graph.todos,
                        tagRepository = graph.tags,
                        folderRepository = graph.folders,
                        settingsRepository = graph.settings,
                        noteId = id,
                        onBack = { returned.set(true) },
                        onTodoCreated = {}
                    )
                }
            }
            compose.waitUntil(5_000) {
                compose.onAllNodesWithContentDescription("回到开头").fetchSemanticsNodes().isNotEmpty()
            }
            val back = compose.onNodeWithContentDescription("返回")
            val up = compose.onNodeWithContentDescription("回到开头")
            val pin = compose.onNodeWithContentDescription("置顶")
            val palette = compose.onNodeWithContentDescription("颜色标记")
            val more = compose.onNodeWithContentDescription("更多")
            back.assertIsDisplayed()
            up.assertIsDisplayed()
            pin.assertIsDisplayed()
            more.assertIsDisplayed()
            assertTrue(back.fetchSemanticsNode().boundsInRoot.right < up.fetchSemanticsNode().boundsInRoot.left)
            assertTrue(palette.fetchSemanticsNode().boundsInRoot.right < more.fetchSemanticsNode().boundsInRoot.left)
            up.performClick()
            more.performClick()
            compose.onNodeWithText("锁定为只读").assertIsDisplayed().performClick()
            more.performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText("解除只读").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("解除只读").assertIsDisplayed().performClick()
            pin.performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithContentDescription("取消置顶").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithContentDescription("取消置顶").assertIsDisplayed()
            back.performClick()
            compose.waitUntil(5_000) { returned.get() }
        } finally {
            graph.close()
        }
    }
}
