package com.timetrace.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onNodeWithTag
import com.timetrace.core.ui.theme.tierPaper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertTrue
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

    private fun show(
        graph: TestGraph, section: SettingsSection, large: Boolean = false,
        onOpen: (SettingsSection) -> Unit = {}
    ) {
        compose.setContent {
            val density = LocalDensity.current
            val style = if (large) com.timetrace.core.ui.theme.VisualStyle.LIQUID_GLASS
                else com.timetrace.core.ui.theme.VisualStyle.MINIMAL
            CompositionLocalProvider(LocalDensity provides if (large) Density(density.density, 1.6f) else density) {
                TimeTraceTheme(dynamicColor = false, visualStyle = style) {
                    SettingsScreen(
                        section = section,
                        settingsRepository = graph.settings,
                        backupExporter = graph.backup,
                        backupImporter = graph.restore,
                        syncRepository = graph.sync,
                        appVersion = "test",
                        onBack = {},
                        onOpenSection = onOpen,
                        onOpenTrash = {},
                        onOpenTodoTrash = {},
                        onOpenArchive = {},
                        onOpenPrivacy = {}
                    )
                }
            }
        }
    }

    @Test
    fun paperRetainsUpstreamModifiersUsedByTheRecordedBackdrop() {
        compose.setContent {
            TimeTraceTheme(dynamicColor = false, visualStyle = com.timetrace.core.ui.theme.VisualStyle.LIQUID_GLASS) {
                androidx.compose.material3.Text("测试", modifier = Modifier.testTag("source").tierPaper())
            }
        }
        compose.onNodeWithTag("source").assertIsDisplayed()
    }

    @Test
    fun largeLiquidBarKeepsNavigationAndConnectionActionsAccessible() {
        val graph = TestGraph()
        try {
            show(graph, SettingsSection.SYNC, large = true)
            val title = compose.onNodeWithText("坚果云同步").assertIsDisplayed()
            val back = compose.onNodeWithContentDescription("返回").assertIsDisplayed()
            assertTrue(back.fetchSemanticsNode().boundsInRoot.right <= title.fetchSemanticsNode().boundsInRoot.left)
            compose.onNodeWithText("备份到 WebDAV").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("测试未保存连接").performScrollTo().assertIsDisplayed()
            title.assertIsDisplayed()
            back.assertIsDisplayed()
            val guard = graph.context.getSystemService(android.app.KeyguardManager::class.java)
            if (guard?.isDeviceSecure == false) {
                compose.onNodeWithText("保存").performScrollTo().performClick()
                compose.onNodeWithText("请先设置系统锁屏密码").assertIsDisplayed()
                assertTrue(!runBlocking { graph.settings.settings.first().syncPasswordSet })
            }
        } finally { graph.close() }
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
    fun theMemoPageOffersTheDateChoice() {
        val graph = TestGraph()
        show(graph, SettingsSection.STYLE)

        compose.onNodeWithText("编辑页显示日期").assertExists()
        compose.onNodeWithText("创建 + 修改").assertExists()
        compose.onNodeWithText("仅创建").assertExists()
        compose.onNodeWithText("仅修改").assertExists()
        compose.onNodeWithText("不显示").assertExists()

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

        compose.onNodeWithText("编辑页显示日期").assertDoesNotExist()
        compose.onNodeWithText("列表显示时间").assertDoesNotExist()
        compose.onNodeWithText("编辑页显示颜色标记").assertDoesNotExist()
        compose.onNodeWithText("Material 3").assertExists()
        compose.onNodeWithText("简约").assertExists()
        compose.onNodeWithText("毛玻璃").assertExists()
        compose.onNodeWithText("液态玻璃").assertExists()

        // A flat tier applies on the spot — there is nothing to warn about.
        compose.onNodeWithText("Material 3").performClick()
        compose.waitUntil(timeoutMillis = 5_000) {
            runBlocking { graph.settings.settings.first() }.visualStyle == VisualStyle.MATERIAL3
        }

        // Leave the device on the default instead of whatever this test picked.
        runBlocking { graph.settings.setVisualStyle(VisualStyle.MINIMAL) }
        graph.close()
    }

    /**
     * A tier that blurs every frame asks first. Backing out of that question must leave
     * the previous tier alone — silently switching anyway would make the warning a lie.
     */
    @Test
    fun aHeavyTierAsksBeforeItIsApplied() {
        val graph = TestGraph()
        runBlocking { graph.settings.setVisualStyle(VisualStyle.MINIMAL) }
        show(graph, SettingsSection.APPEARANCE)

        compose.onNodeWithText("毛玻璃").performClick()
        compose.onNodeWithText("毛玻璃：更耗电").assertExists()
        compose.onNodeWithText("仍然使用").assertExists()
        assertEquals(
            VisualStyle.MINIMAL,
            runBlocking { graph.settings.settings.first() }.visualStyle
        )

        compose.onNodeWithText("取消").performClick()
        compose.onNodeWithText("毛玻璃：更耗电").assertDoesNotExist()
        assertEquals(
            VisualStyle.MINIMAL,
            runBlocking { graph.settings.settings.first() }.visualStyle
        )

        compose.onNodeWithText("毛玻璃").performClick()
        compose.onNodeWithText("仍然使用").performClick()
        compose.waitUntil(timeoutMillis = 5_000) {
            runBlocking { graph.settings.settings.first() }.visualStyle == VisualStyle.GLASS
        }

        runBlocking { graph.settings.setVisualStyle(VisualStyle.MINIMAL) }
        graph.close()
    }
}
