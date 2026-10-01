package com.timetrace.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.timetrace.core.data.settings.VisualStyle
import com.timetrace.core.ui.theme.TimeTraceTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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

    /**
     * Every tier the theme can render must be reachable from here, and picking one has to
     * reach DataStore — the enum name is what survives a restart, so a chip that only
     * moved local state would look right until the app was reopened.
     */
    @Test
    fun theAppearancePageOffersEveryVisualTierAndPersistsTheChoice() {
        val graph = TestGraph()
        show(graph, SettingsSection.APPEARANCE)

        compose.onNodeWithText("Material 3").assertExists()
        compose.onNodeWithText("简约").assertExists()
        compose.onNodeWithText("毛玻璃").assertExists()

        compose.onNodeWithText("简约").performClick()
        compose.waitUntil(timeoutMillis = 5_000) {
            runBlocking { graph.settings.settings.first() }.visualStyle == VisualStyle.MINIMAL
        }

        // 简约 is monochrome, so the wallpaper switch has to be visibly inert there.
        compose.onNodeWithText("简约风固定黑白配色，不受壁纸影响").assertExists()

        // Leave the device on the default instead of whatever this test picked.
        runBlocking { graph.settings.setVisualStyle(VisualStyle.MATERIAL3) }
        graph.close()
    }
}
