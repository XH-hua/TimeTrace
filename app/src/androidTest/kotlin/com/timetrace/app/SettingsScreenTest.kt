package com.timetrace.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.timetrace.core.ui.theme.TimeTraceTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(graph: TestGraph, section: SettingsSection, onOpen: (SettingsSection) -> Unit = {}) {
        compose.setContent {
            TimeTraceTheme(dynamicColor = false) {
                SettingsScreen(
                    section = section,
                    settingsRepository = graph.settings,
                    backupExporter = graph.backup,
                    backupImporter = graph.restore,
                    syncRepository = graph.sync,
                    appVersion = "test",
                    onBack = {},
                    onOpenSection = onOpen,
                    onOpenTrash = {}
                )
            }
        }
    }

    @Test
    fun indexListsEverySectionAndReportsTheOneTapped() {
        val graph = TestGraph()
        var opened: SettingsSection? = null
        show(graph, SettingsSection.ROOT) { opened = it }

        compose.onNodeWithText("外观").assertExists()
        compose.onNodeWithText("专注").assertExists()
        compose.onNodeWithText("数据与备份").assertExists()
        compose.onNodeWithText("坚果云同步").assertExists()

        compose.onNodeWithText("数据与备份").performClick()
        assertEquals(SettingsSection.DATA, opened)

        graph.close()
    }

    @Test
    fun theAppearancePageOffersTheDateChoice() {
        val graph = TestGraph()
        show(graph, SettingsSection.APPEARANCE)

        compose.onNodeWithText("编辑页显示日期").assertExists()
        compose.onNodeWithText("创建 + 修改").assertExists()
        compose.onNodeWithText("仅创建").assertExists()
        compose.onNodeWithText("仅修改").assertExists()

        graph.close()
    }
}
