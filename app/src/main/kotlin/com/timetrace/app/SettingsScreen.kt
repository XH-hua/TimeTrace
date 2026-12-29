package com.timetrace.app

import com.timetrace.core.ui.components.FloatingTopBar
import com.timetrace.core.ui.components.FloatingScaffold
import com.timetrace.core.ui.components.appTopBarColors

import android.app.AlarmManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import com.timetrace.core.data.settings.accentKey
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.timetrace.core.data.settings.BottomGlassClarity
import com.timetrace.core.data.settings.FloatingBarMode
import com.timetrace.core.ui.components.AccentFilterChip as FilterChip
import com.timetrace.core.ui.components.AccentSlider as Slider
import com.timetrace.core.ui.components.AccentSwitch as Switch
import com.timetrace.core.ui.components.AccentTextButton as TextButton
import com.timetrace.core.ui.components.AppMessage
import com.timetrace.core.ui.components.AppSnackbarHost
import com.timetrace.core.ui.components.SectionHeader
import com.timetrace.core.ui.components.SettingsCard
import com.timetrace.core.ui.components.SettingsCardDivider
import com.timetrace.core.ui.components.SettingsChoiceHeader
import com.timetrace.core.ui.components.SettingsRow
import com.timetrace.core.ui.theme.LocalThemeAccent
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.backup.BackupExporter
import com.timetrace.core.data.backup.BackupImporter
import com.timetrace.core.data.backup.dataOperations
import com.timetrace.core.data.model.NoteSort
import com.timetrace.core.data.settings.AppSettings
import com.timetrace.core.data.settings.BarTuning
import com.timetrace.core.data.settings.FabStyle
import com.timetrace.core.data.settings.FocusFlow
import com.timetrace.core.data.settings.NoteDateDisplay
import com.timetrace.core.data.settings.NoteLayout
import com.timetrace.core.data.settings.NoteBodyLayout
import com.timetrace.core.data.settings.NoteListTime
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.settings.ThemeMode
import com.timetrace.core.data.settings.VisualStyle
import com.timetrace.core.ui.theme.LocalVisualSpec
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.LocalVisualCapabilities
import com.timetrace.core.ui.theme.VisualCapabilities
import com.timetrace.core.ui.components.AppAlertDialog
import com.timetrace.core.ui.theme.isDegradedOn
import com.timetrace.core.ui.theme.isHeavy
import com.timetrace.feature.focus.FocusNotifications
import com.timetrace.feature.sync.SyncRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The settings screens.
 *
 * One route each rather than one long scroll: the single screen had grown to five sections
 * and needed two or three swipes to reach 坚果云同步. ROOT is the index; everything else is
 * a leaf that returns to it.
 */
enum class SettingsSection(val route: String, val title: String) {
    ROOT("settings", "设置"),
    APPEARANCE("settings_appearance", "外观"),
    STYLE("settings_style", "备忘录"),
    FOCUS("settings_focus", "专注"),
    DATA("settings_data", "数据与备份"),
    SYNC("settings_sync", "坚果云同步"),
    DEBUG("settings_developer", "调试选项")
}

private val focusPresets = listOf(15, 25, 30, 45, 60, 90)
private val breakPresets = listOf(3, 5, 10, 15, 20, 30)
private val goalPresets = listOf(30, 60, 90, 120, 180, 240, 300)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    section: SettingsSection,
    settingsRepository: SettingsRepository,
    backupExporter: BackupExporter,
    backupImporter: BackupImporter,
    syncRepository: SyncRepository,
    appVersion: String,
    onBack: () -> Unit,
    onOpenSection: (SettingsSection) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenTodoTrash: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    val settings by settingsRepository.settings
        .collectAsStateWithLifecycle(initialValue = AppSettings())

    // Setters are suspending because they write to DataStore, so every control hops
    // onto a coroutine instead of blocking the frame.
    val scope = rememberCoroutineScope()
    var presetDialog by remember { mutableStateOf<PresetDialog?>(null) }
    var preview by remember { mutableStateOf<Pair<ByteArray, com.timetrace.core.data.backup.ImportSummary>?>(null) }
    var snapshotSize by remember { mutableStateOf(backupImporter.snapshotSize) }
    var rollback by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // SAF picker: no storage permission needed and the user decides where the file goes.
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val message = runCatching {
                withContext(Dispatchers.IO) {
                    try {
                        val zip = dataOperations.withLock { backupExporter.exportZip(appVersion) }
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(zip)
                        } ?: error("无法写入所选位置")
                    } catch (failure: Exception) {
                        runCatching { android.provider.DocumentsContract.deleteDocument(context.contentResolver, uri) }
                        throw failure
                    }
                }
                settingsRepository.setLastBackupExportAt(System.currentTimeMillis())
                AppMessage("备份已导出")
            }.getOrElse { failureMessage("导出失败", it) }
            snackbarHostState.showSnackbar(message)
        }
    }

    // "*/*" on purpose: a backup the user moved or downloaded may be reported as
    // application/octet-stream, and greying it out would be worse than validating it.
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                preview = withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use {
                        com.timetrace.core.data.backup.BackupArchive.read(it)
                    } ?: error("无法读取文件")
                    bytes to backupImporter.preview(bytes)
                }
            }.onFailure { snackbarHostState.showSnackbar(failureMessage("预览失败", it)) }
        }
    }

    FloatingScaffold(
        topBar = {
            FloatingTopBar(
                title = { Text(section.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = appTopBarColors()
            )
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
        ) {
            when (section) {
                SettingsSection.ROOT -> RootSection(settings, appVersion, onOpenSection) { message ->
                    scope.launch { snackbarHostState.showSnackbar(message) }
                }

                SettingsSection.APPEARANCE ->
                    AppearanceSection(settings, settingsRepository, scope)

                SettingsSection.STYLE ->
                    StyleSection(settings, settingsRepository, scope)

                SettingsSection.DEBUG ->
                    DebugSection(settings, settingsRepository, scope)

                SettingsSection.FOCUS ->
                    FocusSection(settings, settingsRepository, scope) { presetDialog = it }

                SettingsSection.DATA -> {
                    DataSection(
                        settings = settings,
                        settingsRepository = settingsRepository,
                        scope = scope,
                        onPreset = { presetDialog = it },
                        onOpenTrash = onOpenTrash,
                        onOpenTodoTrash = onOpenTodoTrash,
                        onOpenArchive = onOpenArchive,
                        onOpenPrivacy = onOpenPrivacy,
                        onExport = { exportLauncher.launch("timetrace-backup-${java.time.LocalDate.now()}.zip") },
                        onImport = { importLauncher.launch(arrayOf("*/*")) }
                    )
                    Spacer(Modifier.height(12.dp))
                    BackupTimes(settings)
                    Spacer(Modifier.height(12.dp))
                    SectionHeader("本机存储")
                    var primarySize by remember { mutableStateOf<Long?>(null) }
                    LaunchedEffect(snapshotSize, busy) {
                        primarySize = withContext(Dispatchers.IO) {
                            val name = com.timetrace.core.data.local.TimeTraceDatabase.NAME
                            listOf("", "-wal", "-shm", "-journal").sumOf { context.getDatabasePath(name + it).length() }
                        }
                    }
                    SettingsCard {
                        SettingsRow("主数据", subtitle = primarySize?.let { android.text.format.Formatter.formatFileSize(context, it) } ?: "计算中…")
                        SettingsCardDivider()
                        SettingsRow("恢复前留底快照", subtitle = android.text.format.Formatter.formatFileSize(context, snapshotSize))
                        if (snapshotSize > 0) {
                            SettingsCardDivider()
                            SettingsRow("回滚到上次恢复前", onClick = { rollback = true }, trailing = { SettingsChevron() })
                            SettingsCardDivider()
                            SettingsRow("清理快照", onClick = { clearing = true }, trailing = { SettingsChevron() })
                        }
                    }
                }
                SettingsSection.SYNC -> {
                    SyncSection(settings, syncRepository, scope, snackbarHostState)
                    Spacer(Modifier.height(12.dp))
                    CloudBackupSection(settings, syncRepository, backupExporter, backupImporter, appVersion, snackbarHostState) {
                        preview = it
                    }
                    Spacer(Modifier.height(12.dp))
                    BackupTimes(settings)
                    Spacer(Modifier.height(12.dp))
                    SectionHeader("连接设置")
                    ConnectionDraft(settings, syncRepository, snackbarHostState)
                }
            }
            Spacer(Modifier.height(48.dp))
        }
    }

    if (preview != null || rollback || clearing) {
        val selected = preview
        val summary = selected?.second
        var password by remember(selected) { mutableStateOf("") }
        var error by remember(selected) { mutableStateOf<String?>(null) }
        val needsPassword = (summary?.hasVault == true) || ((summary?.privateNotes ?: 0) > 0)
        fun dismiss() {
            if (busy) return
            password = ""
            preview = null
            rollback = false
            clearing = false
        }
        AppAlertDialog(
            secure = true,
            properties = androidx.compose.ui.window.DialogProperties(securePolicy = androidx.compose.ui.window.SecureFlagPolicy.SecureOn),
            onDismissRequest = { dismiss() },
            title = { Text(if (clearing) "清理快照" else if (rollback) "回滚到上次恢复前" else "恢复预览") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (summary != null) {
                        Text("导出于 " + com.timetrace.core.data.util.TimeUtils.formatDateTime(summary.exportedAt))
                        Text("备忘 ${summary.notes}（私密 ${summary.privateNotes}） · 待办 ${summary.todos} · 专注 ${summary.focusSessions} · 标签 ${summary.tags} · 文件夹 ${summary.folders}")
                    }
                    Text(if (clearing) "删除后无法回滚。" else "替换全部数据及隐私密钥，包括回收站。当前数据将成为新的留底快照。")
                    if (!clearing) {
                        Text(
                            "若已配置坚果云，恢复后再次同步会与云端公开数据合并。",
                            modifier = Modifier.padding(top = 6.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (needsPassword && !busy) SecretField(password, "备份口令或恢复码") { password = it }
                    if (busy) Text("正在处理…")
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(enabled = !busy && (!needsPassword || password.isNotEmpty()), onClick = {
                    busy = true
                    error = null
                    val secret = password
                    password = ""
                    scope.launch {
                        val result = runCatching {
                            val imported = withContext(Dispatchers.IO) {
                                when {
                                    clearing -> {
                                        backupImporter.clearSnapshot()
                                        null
                                    }
                                    rollback -> backupImporter.rollback()
                                    else -> backupImporter.restore(requireNotNull(selected).first, secret)
                                }
                            }
                            when {
                                imported == null -> AppMessage("已清理")
                                imported.reminderWarning -> AppMessage("已恢复，部分待办提醒未能重建", isError = true)
                                else -> AppMessage("已恢复 ${imported.total} 条记录")
                            }
                        }
                        snapshotSize = backupImporter.snapshotSize
                        busy = false
                        result.onSuccess {
                            dismiss()
                            snackbarHostState.showSnackbar(it)
                        }.onFailure { error = failureMessage("操作失败", it).message }
                    }
                }) { Text(if (clearing) "删除" else "确认替换") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { dismiss() }) { Text("取消") } }
        )
    }

    presetDialog?.let { dialog ->
        AppAlertDialog(
            onDismissRequest = { presetDialog = null },
            title = { Text(dialog.title) },
            text = {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    dialog.presets.forEach { value ->
                        FilterChip(
                            selected = value == dialog.current,
                            onClick = { dialog.onPick(value); presetDialog = null },
                            label = { Text(value.toString()) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { presetDialog = null }) { Text("关闭") }
            }
        )
    }
}

// ---- sections ---------------------------------------------------------------------

@Composable
private fun ColumnScope.RootSection(
    settings: AppSettings,
    appVersion: String,
    onOpenSection: (SettingsSection) -> Unit,
    onFeedbackMessage: (String) -> Unit
) {
    var showFeedback by remember { mutableStateOf(false) }
    SettingsCard {
        SettingsRow(
            title = "外观",
            subtitle = "主题、动态取色、视觉风格、减少动效",
            onClick = { onOpenSection(SettingsSection.APPEARANCE) },
            trailing = { SettingsChevron() }
        )
        SettingsCardDivider()
        // 样式 is the "how do memos look and in what order" page: the list layout, the sort and
        // the memo-display switches used to be split between the editor's settings page and a
        // dropdown on the list itself. One page, one place to look.
        SettingsRow(
            title = "备忘录",
            subtitle = "列表、排序与编辑器",
            onClick = { onOpenSection(SettingsSection.STYLE) },
            trailing = { SettingsChevron() }
        )
        SettingsCardDivider()
        SettingsRow(
            title = "专注",
            subtitle = "时长、休息、每日目标、阶段流转",
            onClick = { onOpenSection(SettingsSection.FOCUS) },
            trailing = { SettingsChevron() }
        )
        SettingsCardDivider()
        SettingsRow(
            title = "数据与备份",
            subtitle = "回收站、归档、隐私 · ${backupRecencySummary(settings)}",
            onClick = { onOpenSection(SettingsSection.DATA) },
            trailing = { SettingsChevron() }
        )
        SettingsCardDivider()
        SettingsRow(
            title = "坚果云同步",
            subtitle = "公开同步、整库备份与连接设置",
            onClick = { onOpenSection(SettingsSection.SYNC) },
            trailing = { SettingsChevron() }
        )
        SettingsCardDivider()
        SettingsRow(
            title = "调试选项",
            subtitle = "模糊实现、渐变带与实验模式，可能随时变化",
            onClick = { onOpenSection(SettingsSection.DEBUG) },
            trailing = { SettingsChevron() }
        )
    }

    Spacer(Modifier.height(12.dp))

    SectionHeader(title = "关于")
    SettingsCard {
        SettingsRow(
            title = "时迹 TimeTrace",
            subtitle = "版本 " + appVersion + " · 记录每一刻，看见每一天"
        )
        Text(
            text = "已实现：备忘录与文件夹、待办、提醒、专注番茄钟与联动、统计热力图、ZIP 整库备份与恢复、坚果云手动同步。\n" +
                "后续版本：桌面小组件、贴纸与平板适配。",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
        )
        SettingsCardDivider()
        SettingsRow(
            title = "问题反馈与建议",
            subtitle = FEEDBACK_EMAIL,
            onClick = { showFeedback = true },
            trailing = { SettingsChevron() }
        )
    }
    if (showFeedback) {
        FeedbackDialog(appVersion, onDismiss = { showFeedback = false }, onMessage = onFeedbackMessage)
    }
}

private const val FEEDBACK_EMAIL = "xietao898022@outlook.com"

@Composable
private fun FeedbackDialog(appVersion: String, onDismiss: () -> Unit, onMessage: (String) -> Unit) {
    val context = LocalContext.current
    val template = remember(appVersion) {
        """
        【反馈类型】问题反馈 / 功能建议
        【应用版本】TimeTrace $appVersion
        【设备系统】${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}
        【所在页面】例如：备忘录 / 隐私 / 待办 / 专注 / 统计
        【问题描述】
        （简要描述发生了什么）
        【复现步骤】
        1.${' '}
        2.${' '}
        【期望效果】
        """.trimIndent()
    }

    fun copyTemplate(message: String) {
        val text = "收件人：$FEEDBACK_EMAIL\n\n$template"
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        val copied = runCatching {
            checkNotNull(clipboard).setPrimaryClip(ClipData.newPlainText("TimeTrace反馈模板", text))
        }.isSuccess
        onDismiss()
        onMessage(if (copied) message else "复制失败，请重试")
    }

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("问题反馈与建议") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("欢迎通过邮件反馈遇到的问题、异常或功能建议，填写下方参考信息能帮我更快定位：")
                SelectionContainer {
                    Text(FEEDBACK_EMAIL, color = LocalThemeAccent.current)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                ) {
                    Text(
                        template,
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                TextButton(
                    modifier = Modifier.align(Alignment.End),
                    onClick = { copyTemplate("已复制邮箱与反馈模板") }
                ) { Text("复制模板") }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val intent = Intent(Intent.ACTION_SENDTO, "mailto:$FEEDBACK_EMAIL".toUri()).apply {
                    putExtra(Intent.EXTRA_SUBJECT, "[TimeTrace $appVersion] 问题反馈")
                    putExtra(Intent.EXTRA_TEXT, template)
                }
                runCatching { context.startActivity(intent) }
                    .onSuccess { onDismiss() }
                    .onFailure { copyTemplate("未检测到邮件应用，已复制邮箱与反馈模板") }
            }) { Text("发邮件") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("关闭") } }
    )
}

// ---- 调试选项 -----------------------------------------------------------------------

/**
 * 调试选项: visible at all times, editable only while the switch above is on.
 *
 * Two things are deliberately different from the old 开发者模式 page:
 * - the values are not hidden when the switch is off; a mask covers them so the user can see
 *   what exists without enabling anything;
 * - only two knobs remain: the blur implementation (now on by default, since the platform
 *   Gaussian is what flickered on the reporting device) and the 渐变带宽度 of each bar. The
 *   other radii/alphas were an investigation aid and are settled.
 */
@Composable
private fun ColumnScope.DebugSection(
    settings: AppSettings,
    settingsRepository: SettingsRepository,
    scope: CoroutineScope
) {
    var showDisclaimer by remember { mutableStateOf(false) }
    if (LocalVisualSpec.current.style != VisualStyle.GLASS.toThemeStyle() || !LocalVisualCapabilities.current.realBlur) {
        SettingsCard {
            SettingsRow(title = "毛玻璃调试", subtitle = "在支持实时模糊的设备上切换到毛玻璃风格后可调。")
        }
        return
    }
    val tuning = settings.barTuning
    val editable = settings.developerMode

    SectionHeader(title = "开关")
    SettingsCard {
        SettingsRow(
            title = "启用调试选项",
            subtitle = if (editable) {
                "已启用：下面的选项可以修改，改动立即生效"
            } else {
                "未启用：下面的选项只读，打开开关后才能修改"
            },
            trailing = {
                Switch(
                    checked = editable,
                    onCheckedChange = { enabled ->
                        // Turning it on always asks first; turning it off needs no ceremony.
                        if (enabled) showDisclaimer = true
                        else scope.launch { settingsRepository.setDeveloperMode(false) }
                    }
                )
            }
        )
    }

    SettingsHint(
        "调试选项是试验性的，可能随时被修改或删除。关闭时下面的内容仍然可见，但被蒙版盖住、不能操作。"
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.height(8.dp))
            SectionHeader(title = "模糊实现")
            SettingsCard {
                SettingsRow(
                    title = "用降采样代替系统高斯",
                    subtitle = "把取样层逐级缩小再放回来，模糊来自这一路缩放，不向系统要大高斯。" +
                        "在会闪的机型上这条路径不闪。关掉即回到系统高斯。",
                    trailing = {
                        Switch(
                            checked = tuning.downsampleBlur,
                            enabled = editable,
                            onCheckedChange = { on ->
                                scope.launch {
                                    settingsRepository.setBarTuning(tuning.copy(downsampleBlur = on))
                                }
                            }
                        )
                    }
                )
            }

            Spacer(Modifier.height(12.dp))
            SectionHeader(title = "实验模式")
            SettingsCard {
                SettingsRow(
                    title = "无渐变带的玻璃栏",
                    subtitle = if (settings.experimentalGlass) {
                        "已开启：顶栏和底栏换成同一套样式——只有 10% 的窄过渡，" +
                            "10 → 25 dp，整条栏是一块均匀的霜。关闭实验模式后可调渐变带宽度。"
                    } else {
                        "关闭：正常样式，两条栏是宽渐变带（顶 80% / 底 70%），" +
                            "10 → 45 dp。打开换成另一种排法。"
                    },
                    trailing = {
                        Switch(
                            checked = settings.experimentalGlass,
                            enabled = editable,
                            onCheckedChange = { on ->
                                scope.launch { settingsRepository.setExperimentalGlass(on) }
                            }
                        )
                    }
                )
            }
            if (settings.experimentalGlass) {
                SettingsHint("实验模式只是换一套渲染数值，不改你调过的渐变带；关掉它就回到原来那组。")
            }

            if (!settings.experimentalGlass) {
                Spacer(Modifier.height(12.dp))
                SectionHeader(title = "渐变带宽度")
                SettingsCard {
                    TuningSlider(
                        label = "顶栏",
                        unit = "%",
                        hint = "从栏下沿往上，占栏高多少比例用来从薄模糊渐变到重端模糊；这段之上" +
                            "就是恒定的重端模糊。",
                        value = tuning.topRampFromEdge * 100f,
                        range = 5f..100f,
                        steps = 18,
                        enabled = editable
                    ) { scope.launch { settingsRepository.setBarTuning(tuning.copy(topRampFromEdge = it / 100f)) } }
                    SettingsCardDivider()
                    TuningSlider(
                        label = "底栏",
                        unit = "%",
                        hint = "从栏上沿往下，占栏高多少比例用来从薄模糊渐变到重端模糊。",
                        value = tuning.bottomRampFromEdge * 100f,
                        range = 5f..100f,
                        steps = 18,
                        enabled = editable
                    ) { scope.launch { settingsRepository.setBarTuning(tuning.copy(bottomRampFromEdge = it / 100f)) } }
                }
            }
            Spacer(Modifier.height(12.dp))
            SectionHeader(title = "全部")
            SettingsCard {
                TextButton(
                    onClick = { scope.launch { settingsRepository.setBarTuning(BarTuning.DEFAULTS) } },
                    enabled = editable,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Outlined.RestartAlt, contentDescription = null)
                    Text(text = "恢复默认值", modifier = Modifier.padding(start = 8.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (!editable) {
            // A scrim rather than an early return: the whole point of this page is that the
            // user can look at what is inside before deciding to unlock it.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.78f))
                    // Consume taps so the mask cannot be clicked through. Individual controls
                    // are also disabled, but this is the guarantee for anything added later.
                    .pointerInput(Unit) { detectTapGestures { } },
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = "调试选项未开启\n打开上面的开关后才能修改",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(top = 24.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }
    }

    if (showDisclaimer) {
        DebugDisclaimer(
            onConfirm = {
                showDisclaimer = false
                scope.launch { settingsRepository.setDeveloperMode(true) }
            },
            onDismiss = { showDisclaimer = false }
        )
    }
}

/**
 * The warning shown every time 调试选项 is switched on. Both actions stay disabled for three
 * seconds: the disclaimer is short enough to be read in that time, and a confirmation that
 * can be dismissed instantly is a confirmation nobody reads.
 */
@Composable
private fun DebugDisclaimer(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    var secondsLeft by remember { mutableStateOf(3) }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1_000)
            secondsLeft -= 1
        }
    }
    val ready = secondsLeft == 0
    AppAlertDialog(
        onDismissRequest = { if (ready) onDismiss() },
        title = { Text("启用调试选项？") },
        text = {
            Text(
                "这里面的选项是试验性的，不稳定：可能随时被修改、重命名或删除，" +
                    "也可能在后续版本里表现不同。\n\n" +
                    "改动会立即作用于界面渲染（实时模糊等），可能带来掉帧、发热或耗电" +
                    "增加，也可能出现显示异常。\n\n" +
                    "请只把它当作试验开关，不要依赖它的稳定性。"
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = ready) {
                Text(if (ready) "我已了解，启用" else "请阅读（" + secondsLeft + "s）")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = ready) {
                Text(if (ready) "取消" else "取消（" + secondsLeft + "s）")
            }
        }
    )
}

/** One labelled slider; [enabled] follows the 调试选项 switch. */
@Composable
private fun TuningSlider(
    label: String,
    unit: String,
    hint: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    enabled: Boolean,
    onValue: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = value.toInt().toString() + if (unit == "%") "%" else " " + unit,
                style = MaterialTheme.typography.bodyMedium,
                color = LocalThemeAccent.current
            )
        }
        Slider(
            value = value,
            onValueChange = onValue,
            valueRange = range,
            steps = steps,
            enabled = enabled
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.AppearanceSection(
    settings: AppSettings,
    settingsRepository: SettingsRepository,
    scope: CoroutineScope
) {
    val capabilities = LocalVisualCapabilities.current
    var pendingStyle by remember { mutableStateOf<VisualStyle?>(null) }

    SectionHeader(title = "主题与配色")
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val accentKey = settings.accentKey(supportsDynamic)
    val notMinimal = LocalVisualSpec.current.style != VisualStyle.MINIMAL.toThemeStyle()
    SettingsCard {
        SettingsChoiceHeader(title = "主题")
        SettingsChipGroup {
            ThemeMode.entries.forEach { mode ->
                // The circle that reveals the new theme grows out of the chip that was tapped.
                // Measured rather than taken from the touch point: a finger reports where it
                // landed on the chip, and the chip is the thing that changed.
                var center by remember { mutableStateOf(Offset.Zero) }
                val reportAnchor = LocalThemePeelAnchor.current
                FilterChip(
                    modifier = Modifier.onGloballyPositioned { center = it.boundsInRoot().center },
                    selected = settings.themeMode == mode,
                    onClick = {
                        reportAnchor(center)
                        scope.launch { settingsRepository.setThemeMode(mode) }
                    },
                    label = { Text(themeLabel(mode)) }
                )
            }
        }
        // The minimal tier is monochrome by definition, so offering wallpaper tinting next
        // to it would be a switch that visibly does nothing.
        if (notMinimal) {
            if (supportsDynamic) {
                SettingsCardDivider()
                SettingsRow(
                    title = "动态取色",
                    subtitle = if (settings.dynamicColor) "主题色跟随壁纸" else "使用壁纸配色",
                    trailing = {
                        Switch(settings.dynamicColor, { scope.launch { settingsRepository.setDynamicColor(it) } })
                    }
                )
            }
            if (accentKey != "WALLPAPER") {
                SettingsCardDivider()
                ColorChoice(
                    "主题色", settings.brandPalette,
                    listOf("LAVENDER" to "薰衣草", "TEAL" to "雾青", "SAKURA" to "绯樱", "AMBER" to "香槟金")
                ) { scope.launch { settingsRepository.setBrandPalette(it) } }
            }
            SettingsCardDivider()
            ColorChoice(
                "强调色", settings.themeAccents[accentKey] ?: "AUTO",
                listOf("AUTO" to "主题默认", "CORAL" to "珊瑚", "ROSE" to "玫瑰", "INDIGO" to "靛蓝", "CYAN" to "青蓝", "AMBER" to "琥珀")
            ) { scope.launch { settingsRepository.setThemeAccent(accentKey, it) } }
        }
    }

    Spacer(Modifier.height(12.dp))

    SectionHeader(title = "视觉风格")
    SettingsCard {
        SettingsChoiceHeader(title = "风格", subtitle = visualStyleSubtitle(settings.visualStyle, capabilities))
        // FlowRow, not Row: three chips do not fit one line on a narrow phone, and a
        // FilterChip that runs out of width wraps its label one character per line — which
        // is how 「自定义」 once ended up rendered as a vertical strip on the focus page.
        SettingsChipGroup {
            listOf(
                VisualStyle.LIQUID_GLASS,
                VisualStyle.GLASS,
                VisualStyle.MATERIAL3,
                VisualStyle.MINIMAL
            ).forEach { style ->
                FilterChip(
                    selected = settings.visualStyle == style,
                    onClick = {
                        // A tier that pays for a blur every frame asks first. Switching to one
                        // silently and letting the user discover the battery cost later is the
                        // kind of thing that gets an app uninstalled.
                        if (style.toThemeStyle().isHeavy && style != settings.visualStyle) {
                            pendingStyle = style
                        } else {
                            scope.launch { settingsRepository.setVisualStyle(style) }
                        }
                    },
                    label = { Text(visualStyleChipLabel(style)) }
                )
            }
        }
        if (settings.visualStyle.toThemeStyle().isDegradedOn(capabilities)) {
            Text(
                text = visualStyleDegradeNote(settings.visualStyle),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            )
        } else if (settings.visualStyle.toThemeStyle().isHeavy && capabilities.lowRam) {
            // The memory label is reported, never obeyed (see VisualCapabilities.detect): the
            // tier keeps its blur, and whoever chose it is told what that may cost.
            Text(
                text = "本机被系统标记为低内存设备，实时模糊可能掉帧；觉得卡可以随时换回简约。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            )
        }
    }

    pendingStyle?.let { style ->
        AppAlertDialog(
            onDismissRequest = { pendingStyle = null },
            title = {
                Text(visualStyleLabel(style) + "：更耗电")
            },
            text = { Text(visualStyleWarning(style, capabilities)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingStyle = null
                    scope.launch { settingsRepository.setVisualStyle(style) }
                }) { Text("仍然使用") }
            },
            dismissButton = {
                TextButton(onClick = { pendingStyle = null }) { Text("取消") }
            }
        )
    }

    // Refraction and the SDF rim need API 33; below that the FAB falls back on its own.
    val liquidFabAvailable = capabilities.liquidGlass
    if (LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS.toThemeStyle()) {
        Spacer(Modifier.height(12.dp))
        SectionHeader(title = "悬浮栏与玻璃")
        SettingsCard {
            SettingsChoiceHeader(
                title = "悬浮底栏",
                subtitle = when (settings.floatingBarMode) {
                    FloatingBarMode.SMART -> "向下浏览时收起，回滚时展开"
                    FloatingBarMode.IMMERSIVE -> "向下浏览时收起，回到顶部时展开"
                }
            )
            SettingsChipGroup {
                FloatingBarMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.floatingBarMode == mode,
                        onClick = { scope.launch { settingsRepository.setFloatingBarMode(mode) } },
                        label = { Text(floatingBarModeLabel(mode)) }
                    )
                }
            }
            SettingsCardDivider()
            SettingsRow(
                title = "文件夹栏自动收起",
                subtitle = when {
                    !settings.folderBarAutoCollapse -> "关闭后备忘录文件夹栏始终展开，不随列表滑动收起"
                    settings.floatingBarMode == FloatingBarMode.SMART ->
                        "跟随悬浮底栏：下滑收起、回滚展开；收起时点顶栏胶囊可随时展开"
                    else -> "跟随悬浮底栏：下滑收起、回顶展开；收起时点顶栏胶囊可随时展开"
                },
                trailing = {
                    Switch(checked = settings.folderBarAutoCollapse, onCheckedChange = { enabled ->
                        scope.launch { settingsRepository.setFolderBarAutoCollapse(enabled) }
                    })
                }
            )
            SettingsCardDivider()
            SettingsChoiceHeader(
                title = "玻璃通透度",
                subtitle = when (settings.bottomGlassClarity) {
                    BottomGlassClarity.CLEAR -> "更清透，更容易看见底栏与悬浮胶囊背后的内容"
                    BottomGlassClarity.BALANCED -> "通透度与可读性均衡，适用于底栏、胶囊与按钮"
                    BottomGlassClarity.SOFT -> "模糊更强，让玻璃上的文字与图标更易辨认"
                }
            )
            SettingsChipGroup {
                BottomGlassClarity.entries.forEach { clarity ->
                    FilterChip(
                        selected = settings.bottomGlassClarity == clarity,
                        onClick = { scope.launch { settingsRepository.setBottomGlassClarity(clarity) } },
                        label = { Text(bottomGlassClarityLabel(clarity)) }
                    )
                }
            }
        }
    } else if (liquidFabAvailable) {
        // 悬浮按钮 = the FAB in the bottom-right corner (新建笔记 / 新建待办). It is not the
        // bottom navigation bar — that row keeps the visual tier's own treatment.
        Spacer(Modifier.height(12.dp))
        SectionHeader(title = "悬浮按钮")
        SettingsCard {
            SettingsChoiceHeader(
                title = "悬浮按钮样式",
                subtitle = fabStyleSubtitle(settings.fabStyle)
            )
            SettingsChipGroup {
                FabStyle.entries.forEach { style ->
                    FilterChip(
                        selected = settings.fabStyle == style,
                        onClick = { scope.launch { settingsRepository.setFabStyle(style) } },
                        label = { Text(fabStyleLabel(style)) }
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    SectionHeader(title = "界面与动效")
    SettingsCard {
        SettingsRow(
            title = "背景装饰",
            subtitle = if (settings.sakuraBackground) {
                "已开启樱花线稿，适用于所有风格和深浅模式并随强调色变化"
            } else {
                "开启后在背景绘制樱花线稿，随强调色变化"
            },
            trailing = {
                Switch(settings.sakuraBackground, { scope.launch { settingsRepository.setSakuraBackground(it) } })
            }
        )
        SettingsCardDivider()
        // Not under 视觉风格: motion is not a tier, and someone who wants the frosted bars but
        // no page transitions is asking for something coherent.
        SettingsRow(
            title = "减少动效",
            subtitle = if (LocalMotion.current.systemDisabled) {
                "系统已移除动画，恢复后沿用应用内偏好"
            } else if (settings.reduceMotion) {
                "页面切换、列表增删、空态过渡都直接切换，不做过渡"
            } else {
                "打开后所有动画都直接切换；系统的「移除动画」设置同样生效"
            },
            trailing = {
                Switch(
                    checked = settings.reduceMotion,
                    enabled = !LocalMotion.current.systemDisabled,
                    onCheckedChange = { enabled ->
                        scope.launch { settingsRepository.setReduceMotion(enabled) }
                    }
                )
            }
        )
    }

}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.StyleSection(
    settings: AppSettings,
    settingsRepository: SettingsRepository,
    scope: CoroutineScope
) {
    SectionHeader(title = "列表")
    SettingsCard {
        SettingsChoiceHeader(
            title = "列表样式",
            subtitle = when (settings.noteLayout) {
                NoteLayout.WATERFALL -> "双列错落排布，适合同时浏览多条备忘"
                NoteLayout.LIST -> "单列完整卡片，阅读正文摘要更从容"
                NoteLayout.COMPACT -> "紧凑单行摘要，一屏展示更多条目"
            }
        )
        SettingsChipGroup {
            NoteLayout.entries.forEach { option ->
                FilterChip(
                    selected = settings.noteLayout == option,
                    onClick = { scope.launch { settingsRepository.setNoteLayout(option) } },
                    label = { Text(noteLayoutLabel(option)) }
                )
            }
        }
        SettingsCardDivider()
        SettingsChoiceHeader(
            title = "排序",
            subtitle = when (settings.noteSort) {
                NoteSort.UPDATED_DESC -> "最近修改的备忘排在最前面"
                NoteSort.CREATED_DESC -> "按创建时间倒序，编辑旧备忘不改变位置"
                NoteSort.TITLE_ASC -> "按标题顺序排列"
            }
        )
        SettingsChipGroup {
            NoteSort.entries.forEach { option ->
                FilterChip(
                    selected = settings.noteSort == option,
                    onClick = { scope.launch { settingsRepository.setNoteSort(option) } },
                    label = { Text(noteSortLabel(option)) }
                )
            }
        }
        SettingsCardDivider()
        SettingsChoiceHeader(
            title = "列表显示时间",
            subtitle = when (settings.noteListTime) {
                NoteListTime.UPDATED -> "卡片显示最后一次修改的时间"
                NoteListTime.CREATED -> "卡片显示创建时间，写东西时列表顺序不会跟着变"
            }
        )
        SettingsChipGroup {
            NoteListTime.entries.forEach { option ->
                FilterChip(
                    selected = settings.noteListTime == option,
                    onClick = { scope.launch { settingsRepository.setNoteListTime(option) } },
                    label = { Text(listTimeLabel(option)) }
                )
            }
        }
    }

    Spacer(Modifier.height(12.dp))

    SectionHeader(title = "编辑器")
    SettingsCard {
        SettingsChoiceHeader(
            title = "正文排版",
            subtitle = when (settings.noteBodyLayout) {
                NoteBodyLayout.COMPACT -> "较小页边距与行距，同屏容纳更多内容"
                NoteBodyLayout.BALANCED -> "平衡边距与行距，日常记录更顺眼"
                NoteBodyLayout.ROOMY -> "更宽留白与舒展行距，适合长文阅读"
            }
        )
        SettingsChipGroup {
            NoteBodyLayout.entries.forEach { layout ->
                FilterChip(
                    selected = settings.noteBodyLayout == layout,
                    onClick = { scope.launch { settingsRepository.setNoteBodyLayout(layout) } },
                    label = { Text(when (layout) {
                        NoteBodyLayout.COMPACT -> "紧凑"
                        NoteBodyLayout.BALANCED -> "适中"
                        NoteBodyLayout.ROOMY -> "宽松"
                    }) }
                )
            }
        }
        SettingsCardDivider()
        SettingsRow(
            title = "打字机模式",
            subtitle = "输入时让光标尽量保持在正文可见区域中部",
            trailing = {
                Switch(checked = settings.noteTypewriter, onCheckedChange = { enabled ->
                    scope.launch { settingsRepository.setNoteTypewriter(enabled) }
                })
            }
        )
        SettingsCardDivider()
        SettingsRow(
            title = "首行作为标题",
            subtitle = "无独立标题的普通备忘用标题字号显示正文首行",
            trailing = {
                Switch(checked = settings.firstLineAsTitle, onCheckedChange = { enabled ->
                    scope.launch { settingsRepository.setFirstLineAsTitle(enabled) }
                })
            }
        )
        SettingsCardDivider()
        SettingsRow(
            title = "编辑页显示颜色标记",
            subtitle = if (settings.showNoteColorInEditor) {
                "在便签正文顶部显示一条当前颜色"
            } else {
                "编辑页不显示颜色，只在列表卡片上标记"
            },
            trailing = {
                Switch(
                    checked = settings.showNoteColorInEditor,
                    onCheckedChange = { enabled ->
                        scope.launch { settingsRepository.setShowNoteColorInEditor(enabled) }
                    }
                )
            }
        )
        SettingsCardDivider()
        SettingsChoiceHeader(
            title = "编辑页显示日期",
            subtitle = when (settings.noteDateDisplay) {
                NoteDateDisplay.BOTH -> "同时显示创建时间与修改时间"
                NoteDateDisplay.CREATED -> "只显示创建时间"
                NoteDateDisplay.MODIFIED -> "只显示修改时间"
                NoteDateDisplay.NONE -> "隐藏创建和修改时间"
            }
        )
        SettingsChipGroup {
            NoteDateDisplay.entries.forEach { option ->
                FilterChip(
                    selected = settings.noteDateDisplay == option,
                    onClick = { scope.launch { settingsRepository.setNoteDateDisplay(option) } },
                    label = { Text(dateDisplayLabel(option)) }
                )
            }
        }
    }
}

private fun noteLayoutLabel(layout: NoteLayout): String = when (layout) {
    NoteLayout.WATERFALL -> "瀑布流"
    NoteLayout.LIST -> "列表"
    NoteLayout.COMPACT -> "紧凑列表"
}

private fun noteSortLabel(sort: NoteSort): String = when (sort) {
    NoteSort.UPDATED_DESC -> "按更新时间"
    NoteSort.CREATED_DESC -> "按创建时间"
    NoteSort.TITLE_ASC -> "按标题"
}

private fun bottomGlassClarityLabel(clarity: BottomGlassClarity): String = when (clarity) {
    BottomGlassClarity.CLEAR -> "清透"
    BottomGlassClarity.BALANCED -> "均衡"
    BottomGlassClarity.SOFT -> "柔和"
}

private fun floatingBarModeLabel(mode: FloatingBarMode): String = when (mode) {
    FloatingBarMode.SMART -> "智能收缩"
    FloatingBarMode.IMMERSIVE -> "沉浸模式"
}

private fun fabStyleLabel(style: FabStyle): String = when (style) {
    FabStyle.DEFAULT -> "默认"
    FabStyle.LIQUID_GLASS -> "液态玻璃按钮"
}

private fun fabStyleSubtitle(style: FabStyle): String = when (style) {
    FabStyle.DEFAULT -> "与当前视觉风格一致：模糊面 + 1 dp 描边"
    FabStyle.LIQUID_GLASS -> "折射液态玻璃样式；右下角按钮会呈现悬浮玻璃质感"
}

@Composable
private fun ColumnScope.FocusSection(
    settings: AppSettings,
    settingsRepository: SettingsRepository,
    scope: CoroutineScope,
    onPreset: (PresetDialog) -> Unit
) {
    SectionHeader(title = "时长与目标")
    SettingsCard {
        SettingsRow(
            title = "专注时长",
            subtitle = settings.focusMinutes.toString() + " 分钟",
            onClick = {
                onPreset(
                    PresetDialog("专注时长", focusPresets, settings.focusMinutes) { value ->
                        scope.launch { settingsRepository.setFocusMinutes(value) }
                    }
                )
            },
            trailing = { SettingsChevron() }
        )
        SettingsCardDivider()
        SettingsRow(
            title = "短休息",
            subtitle = settings.shortBreakMinutes.toString() + " 分钟",
            onClick = {
                onPreset(
                    PresetDialog("短休息", breakPresets, settings.shortBreakMinutes) { value ->
                        scope.launch { settingsRepository.setShortBreakMinutes(value) }
                    }
                )
            },
            trailing = { SettingsChevron() }
        )
        SettingsCardDivider()
        SettingsRow(
            title = "长休息",
            subtitle = settings.longBreakMinutes.toString() + " 分钟",
            onClick = {
                onPreset(
                    PresetDialog("长休息", breakPresets, settings.longBreakMinutes) { value ->
                        scope.launch { settingsRepository.setLongBreakMinutes(value) }
                    }
                )
            },
            trailing = { SettingsChevron() }
        )
        SettingsCardDivider()
        SettingsRow(
            title = "长休息间隔",
            subtitle = "每完成 " + settings.longBreakInterval + " 轮进入长休息",
            onClick = {
                onPreset(
                    PresetDialog(
                        "长休息间隔",
                        listOf(2, 3, 4, 5, 6, 8),
                        settings.longBreakInterval
                    ) { value ->
                        scope.launch { settingsRepository.setLongBreakInterval(value) }
                    }
                )
            },
            trailing = { SettingsChevron() }
        )
        SettingsCardDivider()
        SettingsRow(
            title = "每日专注目标",
            subtitle = settings.dailyFocusGoalMinutes.toString() + " 分钟",
            onClick = {
                onPreset(
                    PresetDialog(
                        "每日专注目标",
                        goalPresets,
                        settings.dailyFocusGoalMinutes
                    ) { value ->
                        scope.launch { settingsRepository.setDailyFocusGoalMinutes(value) }
                    }
                )
            },
            trailing = { SettingsChevron() }
        )
    }

    Spacer(Modifier.height(12.dp))

    NotificationSection()

    Spacer(Modifier.height(12.dp))

    SectionHeader(title = "阶段流转")
    SettingsCard {
        SettingsChoiceHeader(
            title = "休息怎么进入",
            subtitle = when (settings.focusFlow) {
                FocusFlow.AUTO_BREAK -> "专注结束自动开始休息；下一轮专注需要你手动开始"
                FocusFlow.MANUAL -> "每个阶段都要手动开始"
                FocusFlow.AUTO_ALL -> "全程自动循环，直到手动停止"
            }
        )
        SettingsChipGroup {
            FilterChip(
                selected = settings.focusFlow == FocusFlow.AUTO_BREAK,
                onClick = { scope.launch { settingsRepository.setFocusFlow(FocusFlow.AUTO_BREAK) } },
                label = { Text("自动休息") }
            )
            FilterChip(
                selected = settings.focusFlow == FocusFlow.MANUAL,
                onClick = { scope.launch { settingsRepository.setFocusFlow(FocusFlow.MANUAL) } },
                label = { Text("全部手动") }
            )
            FilterChip(
                selected = settings.focusFlow == FocusFlow.AUTO_ALL,
                onClick = { scope.launch { settingsRepository.setFocusFlow(FocusFlow.AUTO_ALL) } },
                label = { Text("全程自动") }
            )
        }
    }
}

/**
 * Whether a finished timer can actually reach the user, and the screen that can fix it.
 *
 * The bug this exists for: the countdown notification has to be silent — it updates every
 * second — and while the "time is up" alert shared its channel, the alert inherited that
 * silence. The timer ended, the shade quietly gained a line, and nothing happened on screen or
 * in the speaker. The alert now owns [FocusNotifications.CHANNEL_ALERT], created at HIGH
 * importance; that part is fixed and cannot be made configurable from here.
 *
 * What remains outside the app's control is reported rather than repaired: the runtime
 * permission (Android 13+), the per-app notification switch, the channel being muted, and — on
 * MIUI / HyperOS — the battery policy that can kill the process mid-countdown, which no
 * notification setting can survive. `startActivity` may find no handler on a stripped build, so
 * it is wrapped: a settings page that crashes on a missing intent is worse than one that does
 * nothing.
 */
@Composable
private fun ColumnScope.NotificationSection() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var blocked by remember { mutableStateOf(FocusNotifications.notificationsBlocked(context)) }
    var muted by remember { mutableStateOf(FocusNotifications.alertChannelMuted(context)) }
    var exactOk by remember { mutableStateOf(canScheduleExactAlarms(context)) }

    // Both switches live outside the app. Re-read on resume, otherwise the row goes on showing
    // whatever it read when the page first composed and a user who just fixed it sees no change.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                blocked = FocusNotifications.notificationsBlocked(context)
                muted = FocusNotifications.alertChannelMuted(context)
                exactOk = canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SectionHeader(title = "提醒与通知")
    SettingsCard {
        SettingsRow(
            title = "计时结束的提醒",
            subtitle = when {
                blocked -> "系统通知是关着的 —— 计时结束时不会响，也不会有横幅。点这里去打开。"
                muted -> "「计时结束提醒」被调成了静音。点这里去恢复它的声音和横幅。"
                else -> "正常：一轮结束会响铃、震动并弹出横幅。"
            },
            onClick = {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }
            },
            trailing = { SettingsChevron() }
        )
        // Todo reminders go through AlarmManager, and on Android 12+ the platform quietly
        // downgrades an exact alarm to an inexact one unless the app is allowed to schedule
        // them. Nothing in the UI used to say so: a 08:00 reminder could land at 08:20 with no
        // explanation anywhere. The switch is not a runtime permission — this intent is the
        // only way the user can grant it, so the row is a door rather than a status line.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SettingsCardDivider()
            SettingsRow(
                title = "待办准时提醒",
                subtitle = if (exactOk) {
                    "正常：待办会在你设定的时间准点响。"
                } else {
                    "系统没允许「闹钟和提醒」—— 提醒可能晚几分钟到几十分钟。点这里去允许。"
                },
                onClick = {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                        .setData(("package:" + context.packageName).toUri())
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    // A stripped build may have no handler for the exact-alarm page; falling
                    // back to the app's own system page beats a tap that does nothing.
                    runCatching { context.startActivity(intent) }.onFailure {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                    .setData(("package:" + context.packageName).toUri())
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                },
                trailing = { SettingsChevron() }
            )
        }
    }
    if (isMiui()) {
        SettingsHint(
            "小米 / Redmi / POCO 上还有一层：系统的「省电策略」可能把应用限制成智能省电，" +
                "后台一被清掉，计时就整个停了，到点自然什么都不发生。把时迹的省电策略改成" +
                "「无限制」，顺手允许「自启动」，这一项才靠得住。"
        )
    }
}

/** Whether the platform will honour an exact alarm. Pre-12 it always will. */
private fun canScheduleExactAlarms(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

/** MIUI / HyperOS: Xiaomi, Redmi and POCO all report these brands. */
private fun isMiui(): Boolean {
    val brand = Build.BRAND.lowercase()
    val manufacturer = Build.MANUFACTURER.lowercase()
    return manufacturer == "xiaomi" || brand == "xiaomi" || brand == "redmi" || brand == "poco"
}

@Composable
private fun ColumnScope.DataSection(
    settings: AppSettings,
    settingsRepository: SettingsRepository,
    scope: CoroutineScope,
    onPreset: (PresetDialog) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenTodoTrash: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit
) {
    SectionHeader(title = "隐私")
    SettingsCard {
        SettingsRow(
            "转私密后自动从云端移除公开副本",
            subtitle = "仅处理已同步过且已配置 WebDAV 的备忘",
            trailing = { Switch(settings.removePublicCopy, { scope.launch { settingsRepository.setRemovePublic(it) } }) }
        )
        SettingsCardDivider()
        SettingsRow(
            title = "隐私备忘录",
            subtitle = "口令加密的私密备忘；锁定后连有多少条都不显示",
            onClick = onOpenPrivacy,
            trailing = { SettingsChevron() }
        )
    }

    Spacer(Modifier.height(12.dp))

    SectionHeader(title = "回收站与归档")
    SettingsCard {
        SettingsRow(
            title = "备忘回收站",
            subtitle = "查看和恢复已删除的备忘",
            onClick = onOpenTrash,
            trailing = { SettingsChevron() }
        )
        SettingsCardDivider()
        // A swiped todo used to disappear for good: the rows were soft deleted but nothing
        // listed them again. Same retention window as the memo bin — the cleanup in
        // MaintenanceWorker now covers both tables.
        SettingsRow(
            title = "待办回收站",
            subtitle = "查看和恢复已删除的待办",
            onClick = onOpenTodoTrash,
            trailing = { SettingsChevron() }
        )
        SettingsCardDivider()
        SettingsRow(
            title = "自动清理",
            subtitle = if (settings.trashRetentionDays == 0) {
                "不自动清理"
            } else {
                settings.trashRetentionDays.toString() + " 天后自动清理"
            },
            onClick = {
                onPreset(
                    PresetDialog(
                        "回收站保留",
                        listOf(0, 7, 14, 30, 90),
                        settings.trashRetentionDays
                    ) { value ->
                        scope.launch { settingsRepository.setTrashRetentionDays(value) }
                    }
                )
            },
            trailing = { SettingsChevron() }
        )
        SettingsCardDivider()
        SettingsRow(
            title = "查看归档",
            subtitle = "已归档的备忘不显示在列表里，可以在这里找回来",
            onClick = onOpenArchive,
            trailing = { SettingsChevron() }
        )
    }

    Spacer(Modifier.height(12.dp))

    SectionHeader(title = "备份与恢复")
    SettingsCard {
        SettingsRow(
            title = "导出备份",
            subtitle = "导出 ZIP 整库备份。私密内容保留加密，公开内容未加密。",
            onClick = onExport,
            trailing = { SettingsChevron() }
        )
        SettingsCardDivider()
        SettingsRow(
            title = "导入备份",
            subtitle = "从 ZIP 或 JSON 备份恢复。会替换当前全部数据",
            onClick = onImport,
            trailing = { SettingsChevron() }
        )
    }
}

@Composable
private fun ColumnScope.SyncSection(
    settings: AppSettings,
    syncRepository: SyncRepository,
    scope: CoroutineScope,
    snackbarHostState: SnackbarHostState,
) {
    var syncing by remember { mutableStateOf(false) }
    var review by remember { mutableStateOf(false) }
    if (settings.conflicts.isNotEmpty()) {
        SettingsCard {
            SettingsRow(
                "有 ${settings.conflicts.size} 条冲突待处理",
                subtitle = "对比本机与云端版本",
                onClick = { review = true },
                trailing = { SettingsChevron() }
            )
        }
        Spacer(Modifier.height(12.dp))
        if (review) ConflictReview(syncRepository, settings.conflicts) { review = false }
    }
    SectionHeader(title = "公开双向同步")
    SettingsCard {
        SettingsRow(
            title = "立即同步",
            subtitle = when {
                syncing -> "正在同步…"
                settings.syncAccount.isBlank() || !settings.syncPasswordSet ->
                    "请先填写账号与应用密码"
                else -> "上传本地改动并合并云端改动（手动，不会后台自动跑）"
            },
            onClick = {
                if (!syncing && settings.syncAccount.isNotBlank() && settings.syncPasswordSet) {
                    syncing = true
                    scope.launch {
                        val message = runCatching { AppMessage(syncRepository.syncNow().describe()) }
                            .getOrElse { failureMessage("同步失败", it) }
                        syncing = false
                        snackbarHostState.showSnackbar(message)
                    }
                }
            },
            trailing = { SettingsChevron() }
        )
    }
    SettingsHint("仅同步公开数据，使用已保存的连接。转私密后可自动移除旧公开副本。")
    // No Wi-Fi gate on purpose: sync only runs when the user taps it. Saying what it
    // costs is more useful than refusing to run on mobile data.
    SettingsHint("流量提示：同步会消耗网络流量，移动数据同样可以同步；首次同步或改动较多时流量更大，建议在 Wi-Fi 下进行。")
}

// ---- helpers ----------------------------------------------------------------------

private data class PresetDialog(
    val title: String,
    val presets: List<Int>,
    val current: Int,
    val onPick: (Int) -> Unit
)

private fun visualStyleLabel(style: VisualStyle): String = when (style) {
    VisualStyle.MINIMAL -> "简约"
    VisualStyle.MATERIAL3 -> "Material 3"
    VisualStyle.GLASS -> "毛玻璃"
    VisualStyle.LIQUID_GLASS -> "液态玻璃"
}

private fun visualStyleChipLabel(style: VisualStyle): String = visualStyleLabel(style)

private fun visualStyleSubtitle(style: VisualStyle, capabilities: VisualCapabilities): String =
    when (style) {
        VisualStyle.MINIMAL -> "白底黑字，无阴影、无渐变，标题更紧凑"
        VisualStyle.MATERIAL3 -> "标准面板，跟随品牌配色与动态取色"
        VisualStyle.GLASS -> if (capabilities.realBlur) {
            "顶栏和底栏实时模糊背后的内容，比纯色面板更耗电"
        } else {
            "半透明面板（本机系统低于 Android 12，没有实时模糊接口）"
        }

        VisualStyle.LIQUID_GLASS -> if (capabilities.liquidGlass) {
            "悬浮胶囊边缘实时折射背景，玻璃层次更自然"
        } else {
            "本机不支持，会自动退化为毛玻璃"
        }
    }

/** Why a heavy tier costs more, and what this particular device will really do. */
private fun visualStyleWarning(style: VisualStyle, capabilities: VisualCapabilities): String {
    val cost = if (style == VisualStyle.LIQUID_GLASS) {
        "液态玻璃会录制顶栏和底栏背后的内容，再做形状模糊与边缘折射，每帧开销高于毛玻璃。"
    } else {
        "毛玻璃会把顶栏和底栏背后的内容实时模糊，每帧都要多做一次离屏绘制和几次模糊，比纯色面板更耗电。"
    }
    val availability = when {
        style == VisualStyle.LIQUID_GLASS && capabilities.liquidGlass -> "本机支持液态玻璃。"
        style == VisualStyle.LIQUID_GLASS ->
            "液态玻璃需要 Android 13 及以上并支持实时模糊，本机不满足，会退化为毛玻璃。"

        capabilities.realBlur && capabilities.lowRam ->
            "本机支持实时模糊，但被系统标记为低内存设备，可能会掉帧。"

        capabilities.realBlur -> "本机支持实时模糊。"
        else -> "本机是 Android 11 或更低版本，系统没有实时模糊接口，会退化为半透明面板。"
    }
    return cost + "\n\n" + availability + "\n\n长时间使用可能掉帧，觉得卡可以随时换回简约。"
}

private fun visualStyleDegradeNote(style: VisualStyle): String = when (style) {
    VisualStyle.LIQUID_GLASS -> "本机不支持液态玻璃，当前已自动退化为毛玻璃。"
    else -> "本机系统低于 Android 12，没有实时模糊接口，毛玻璃当前已简化为半透明面板。"
}

private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "跟随系统"
    ThemeMode.LIGHT -> "浅色"
    ThemeMode.DARK -> "深色"
}

private fun listTimeLabel(value: NoteListTime): String = when (value) {
    NoteListTime.UPDATED -> "修改时间"
    NoteListTime.CREATED -> "创建时间"
}

private fun dateDisplayLabel(display: NoteDateDisplay): String = when (display) {
    NoteDateDisplay.BOTH -> "创建 + 修改"
    NoteDateDisplay.CREATED -> "仅创建"
    NoteDateDisplay.MODIFIED -> "仅修改"
    NoteDateDisplay.NONE -> "不显示"
}

@Composable
private fun SettingsChevron() {
    Icon(
        Icons.Outlined.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SettingsHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
    )
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun SettingsChipGroup(content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = content
    )
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun ColorChoice(title: String, current: String, options: List<Pair<String, String>>, select: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val label = options.firstOrNull { it.first == current }?.second ?: options.first().second
    SettingsRow(
        title = title,
        subtitle = label,
        onClick = { expanded = !expanded },
        trailing = {
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "收起" else "展开",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
    if (expanded) SettingsChipGroup {
        options.forEach { (key, name) ->
            FilterChip(selected = current == key, onClick = { select(key) }, label = { Text(name) })
        }
    }
}

internal fun failureMessage(label: String, cause: Throwable): AppMessage {
    if (cause is CancellationException) throw cause
    val text = cause.message?.takeIf { it.isNotBlank() }?.let { "${label}：${it}" } ?: label
    return AppMessage(text, isError = true)
}
