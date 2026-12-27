package com.timetrace.app

import com.timetrace.core.ui.components.appTopBarColors

import android.app.AlarmManager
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import com.timetrace.core.ui.components.AppActionSheet
import com.timetrace.core.ui.components.AppMessage
import kotlinx.coroutines.CancellationException
import com.timetrace.core.ui.components.AppActionSheetItem
import com.timetrace.core.data.settings.BottomGlassClarity
import com.timetrace.core.data.settings.FloatingBarMode
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import com.timetrace.core.ui.components.AccentFilterChip as FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import com.timetrace.core.ui.components.AppSnackbarHost
import com.timetrace.core.ui.components.AccentSwitch as Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.backup.BackupExporter
import com.timetrace.core.data.backup.BackupImporter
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
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.SectionHeader
import com.timetrace.core.ui.components.SettingsRow
import com.timetrace.core.ui.theme.LocalVisualSpec
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.LocalVisualCapabilities
import com.timetrace.core.ui.theme.VisualCapabilities
import com.timetrace.core.ui.theme.isDegradedOn
import com.timetrace.core.ui.theme.isHeavy
import com.timetrace.feature.focus.FocusNotifications
import com.timetrace.feature.sync.SyncRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    STYLE("settings_style", "样式"),
    FOCUS("settings_focus", "专注"),
    DATA("settings_data", "数据与备份"),
    SYNC("settings_sync", "坚果云同步"),
    DEBUG("settings_developer", "调试选项")
}

private val focusPresets = listOf(15, 25, 30, 45, 60, 90)
private val breakPresets = listOf(3, 5, 10, 15, 20, 30)
private val goalPresets = listOf(30, 60, 90, 120, 180, 240, 300)

/** A one-line text prompt, styled like the preset pickers. */
private data class TextPrompt(
    val title: String,
    val hint: String,
    val initial: String,
    val secret: Boolean = false,
    val onConfirm: (String) -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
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
    var confirmImport by remember { mutableStateOf(false) }
    var textPrompt by remember { mutableStateOf<TextPrompt?>(null) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // SAF picker: no storage permission needed and the user decides where the file goes.
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val message = runCatching {
                withContext(Dispatchers.IO) {
                    val json = backupExporter.exportJson(appVersion)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("无法写入所选位置")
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
            val message = runCatching {
                val summary = withContext(Dispatchers.IO) {
                    val text = context.contentResolver.openInputStream(uri)?.use { input ->
                        input.readBytes().toString(Charsets.UTF_8)
                    } ?: error("无法读取所选文件")
                    backupImporter.import(text)
                }
                AppMessage("已恢复 " + summary.notes + " 条备忘" +
                    (if (summary.privateNotes > 0) "（其中私密 " + summary.privateNotes + " 条）" else "") +
                    "、" + summary.todos + " 条待办、" +
                    summary.focusSessions + " 条专注记录、" + summary.tags + " 个标签")
            }.getOrElse { failureMessage("导入失败", it) }
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TopAppBar(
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
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            when (section) {
                SettingsSection.ROOT -> RootSection(appVersion, onOpenSection)

                SettingsSection.APPEARANCE ->
                    AppearanceSection(settings, settingsRepository, scope)

                SettingsSection.STYLE ->
                    StyleSection(settings, settingsRepository, scope)

                SettingsSection.DEBUG ->
                    DebugSection(settings, settingsRepository, scope)

                SettingsSection.FOCUS ->
                    FocusSection(settings, settingsRepository, scope) { presetDialog = it }

                SettingsSection.DATA -> DataSection(
                    settings = settings,
                    settingsRepository = settingsRepository,
                    scope = scope,
                    onPreset = { presetDialog = it },
                    onOpenTrash = onOpenTrash,
                    onOpenTodoTrash = onOpenTodoTrash,
                    onOpenArchive = onOpenArchive,
                    onOpenPrivacy = onOpenPrivacy,
                    onExport = {
                        exportLauncher.launch(
                            "timetrace-backup-" + java.time.LocalDate.now() + ".json"
                        )
                    },
                    onImport = { confirmImport = true }
                )

                SettingsSection.SYNC -> SyncSection(
                    settings = settings,
                    settingsRepository = settingsRepository,
                    syncRepository = syncRepository,
                    scope = scope,
                    snackbarHostState = snackbarHostState,
                    onPrompt = { textPrompt = it }
                )
            }
            Spacer(Modifier.height(48.dp))
        }
    }

    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text("导入备份") },
            text = {
                Text(
                    "导入会用文件内容替换当前的全部数据：备忘录、待办、标签和专注记录\n" +
                        "都会被覆盖，回收站里的内容也一起替换。\n\n" +
                        "隐私备忘录也会被文件里的内容替换，连同解锁用的口令参数——导入后要\n" +
                        "用导出那台设备的口令（或恢复码）解锁，本机原来的口令不再适用。\n\n" +
                        "这个操作无法撤销，建议先导出一份当前数据。"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmImport = false
                    importLauncher.launch(arrayOf("*/*"))
                }) { Text("选择文件") }
            },
            dismissButton = {
                TextButton(onClick = { confirmImport = false }) { Text("取消") }
            }
        )
    }

    textPrompt?.let { prompt ->
        var value by remember(prompt) { mutableStateOf(prompt.initial) }
        AlertDialog(
            onDismissRequest = { textPrompt = null },
            title = { Text(prompt.title) },
            text = {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(prompt.hint) },
                    singleLine = true,
                    visualTransformation = if (prompt.secret) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (prompt.secret) KeyboardType.Password else KeyboardType.Uri
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    prompt.onConfirm(value)
                    textPrompt = null
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { textPrompt = null }) { Text("取消") }
            }
        )
    }

    presetDialog?.let { dialog ->
        AlertDialog(
            onDismissRequest = { presetDialog = null },
            title = { Text(dialog.title) },
            text = {
                Column {
                    dialog.presets.chunked(4).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { value ->
                                FilterChip(
                                    selected = value == dialog.current,
                                    onClick = { dialog.onPick(value); presetDialog = null },
                                    label = { Text(value.toString()) }
                                )
                            }
                        }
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
    appVersion: String,
    onOpenSection: (SettingsSection) -> Unit
) {
    SettingsRow(
        title = "外观",
        subtitle = "主题、动态取色、视觉风格、减少动效",
        onClick = { onOpenSection(SettingsSection.APPEARANCE) },
        trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) }
    )
    // 样式 is the "how do memos look and in what order" page: the list layout, the sort and
    // the memo-display switches used to be split between the editor's settings page and a
    // dropdown on the list itself. One page, one place to look.
    SettingsRow(
        title = "样式",
        subtitle = "便签显示、列表样式与排序",
        onClick = { onOpenSection(SettingsSection.STYLE) },
        trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) }
    )
    SettingsRow(
        title = "专注",
        subtitle = "时长、休息、每日目标、阶段流转",
        onClick = { onOpenSection(SettingsSection.FOCUS) },
        trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) }
    )
    SettingsRow(
        title = "数据与备份",
        subtitle = "回收站、归档、导出与导入备份",
        onClick = { onOpenSection(SettingsSection.DATA) },
        trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) }
    )
    SettingsRow(
        title = "坚果云同步",
        subtitle = "账号、应用密码、手动同步",
        onClick = { onOpenSection(SettingsSection.SYNC) },
        trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) }
    )
    SettingsRow(
        title = "调试选项",
        subtitle = "模糊实现、渐变带与实验模式，可能随时变化",
        onClick = { onOpenSection(SettingsSection.DEBUG) },
        trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) }
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

    SectionHeader(title = "关于")
    SettingsRow(
        title = "时迹 TimeTrace",
        subtitle = "版本 " + appVersion + " · 记录每一刻，看见每一天"
    )
    Text(
        text = "已实现：备忘录与文件夹、待办、提醒、专注番茄钟与联动、统计热力图、JSON 备份导入导出、坚果云手动同步。\n" +
            "后续版本：桌面小组件、贴纸与平板适配。",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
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
        SettingsRow(title = "毛玻璃调试", subtitle = "在支持实时模糊的设备上切换到毛玻璃风格后可调。")
        return
    }
    val tuning = settings.barTuning
    val editable = settings.developerMode

    SectionHeader(title = "开关")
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

    Text(
        text = "调试选项是试验性的，可能随时被修改或删除。关闭时下面的内容仍然可见，" +
            "但被蒙版盖住、不能操作。",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SectionHeader(title = "模糊实现")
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

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SectionHeader(title = "实验模式")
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
            if (settings.experimentalGlass) {
                Text(
                    text = "实验模式只是换一套渲染数值，不改你调过的渐变带；关掉它就回到原来那组。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            if (!settings.experimentalGlass) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SectionHeader(title = "渐变带宽度")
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
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SectionHeader(title = "全部")
            TextButton(
                onClick = { scope.launch { settingsRepository.setBarTuning(BarTuning.DEFAULTS) } },
                enabled = editable,
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null)
                Text(text = "恢复默认值", modifier = Modifier.padding(start = 8.dp))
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
    AlertDialog(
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
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = value.toInt().toString() + if (unit == "%") "%" else " " + unit,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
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

    SectionHeader(title = "主题")
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val accentKey = settings.accentKey(supportsDynamic)
    if (LocalVisualSpec.current.style != VisualStyle.MINIMAL.toThemeStyle()) {
        if (supportsDynamic) SettingsRow(
            title = "动态取色",
            subtitle = if (settings.dynamicColor) "主题色跟随壁纸" else "使用壁纸配色",
            trailing = {
                Switch(settings.dynamicColor, { scope.launch { settingsRepository.setDynamicColor(it) } })
            }
        )
        if (accentKey != "WALLPAPER") ColorChoice(
            "主题色", settings.brandPalette,
            listOf("TEAL" to "雾青", "SAKURA" to "绯樱", "LAVENDER" to "薰衣草", "AMBER" to "香槟金")
        ) { scope.launch { settingsRepository.setBrandPalette(it) } }
        ColorChoice(
            "强调色", settings.themeAccents[accentKey] ?: "AUTO",
            listOf("AUTO" to "主题默认", "CORAL" to "珊瑚", "ROSE" to "玫瑰", "INDIGO" to "靛蓝", "CYAN" to "青蓝", "AMBER" to "琥珀")
        ) { scope.launch { settingsRepository.setThemeAccent(accentKey, it) } }
    }
    SettingsRow(
        title = "背景装饰 · " + if (settings.sakuraBackground) "樱花线稿" else "无",
        subtitle = "樱花线稿适用于所有风格和深浅模式，随强调色变化",
        trailing = {
            Switch(settings.sakuraBackground, { scope.launch { settingsRepository.setSakuraBackground(it) } })
        }
    )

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

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

    SectionHeader(title = "视觉风格")
    SettingsRow(title = "风格", subtitle = visualStyleSubtitle(settings.visualStyle, capabilities))
    // FlowRow, not Row: three chips do not fit one line on a narrow phone, and a
    // FilterChip that runs out of width wraps its label one character per line — which
    // is how 「自定义」 once ended up rendered as a vertical strip on the focus page.
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        VisualStyle.entries.forEach { style ->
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
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
    } else if (settings.visualStyle.toThemeStyle().isHeavy && capabilities.lowRam) {
        // The memory label is reported, never obeyed (see VisualCapabilities.detect): the
        // tier keeps its blur, and whoever chose it is told what that may cost.
        Text(
            text = "本机被系统标记为低内存设备，实时模糊可能掉帧；觉得卡可以随时换回简约。",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
    }

    pendingStyle?.let { style ->
        AlertDialog(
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

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

    SectionHeader(title = "便签")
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
    SettingsRow(
        title = "编辑页显示日期",
        subtitle = when (settings.noteDateDisplay) {
            NoteDateDisplay.BOTH -> "同时显示创建时间与修改时间"
            NoteDateDisplay.CREATED -> "只显示创建时间"
            NoteDateDisplay.MODIFIED -> "只显示修改时间"
        }
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NoteDateDisplay.entries.forEach { option ->
            FilterChip(
                selected = settings.noteDateDisplay == option,
                onClick = { scope.launch { settingsRepository.setNoteDateDisplay(option) } },
                label = { Text(dateDisplayLabel(option)) }
            )
        }
    }

    SettingsRow(
        title = "列表显示时间",
        subtitle = when (settings.noteListTime) {
            NoteListTime.UPDATED -> "卡片显示最后一次修改的时间"
            NoteListTime.CREATED -> "卡片显示创建时间，写东西时列表顺序不会跟着变"
        }
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NoteListTime.entries.forEach { option ->
            FilterChip(
                selected = settings.noteListTime == option,
                onClick = { scope.launch { settingsRepository.setNoteListTime(option) } },
                label = { Text(listTimeLabel(option)) }
            )
        }
    }
}

// ---- 样式 ---------------------------------------------------------------------------

/**
 * 样式: what a memo looks like, and in what order the list shows memos.
 *
 * These answers used to live in two unrelated places — the memo-display switches sat at the
 * bottom of 外观, and layout/sort were a dropdown in the list's own top bar. They are one
 * question ("what does my memo list look like"), so they now share a page, and the list's
 * dropdown is gone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.StyleSection(
    settings: AppSettings,
    settingsRepository: SettingsRepository,
    scope: CoroutineScope
) {
    val capabilities = LocalVisualCapabilities.current
    // Refraction and the SDF rim need API 33; below that the FAB falls back on its own.
    val liquidFabAvailable = capabilities.liquidGlass

    SectionHeader(title = "列表")
    SettingsRow(title = "列表样式", subtitle = noteLayoutLabel(settings.noteLayout))
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NoteLayout.entries.forEach { option ->
            FilterChip(
                selected = settings.noteLayout == option,
                onClick = { scope.launch { settingsRepository.setNoteLayout(option) } },
                label = { Text(noteLayoutLabel(option)) }
            )
        }
    }

    SettingsRow(title = "排序", subtitle = noteSortLabel(settings.noteSort))
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NoteSort.entries.forEach { option ->
            FilterChip(
                selected = settings.noteSort == option,
                onClick = { scope.launch { settingsRepository.setNoteSort(option) } },
                label = { Text(noteSortLabel(option)) }
            )
        }
    }

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

    if (LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS.toThemeStyle()) {
        var showBarMode by remember { mutableStateOf(false) }
        SettingsRow(
            title = "悬浮底栏",
            subtitle = floatingBarModeLabel(settings.floatingBarMode),
            onClick = { showBarMode = true },
            trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) }
        )
        if (showBarMode) {
            AppActionSheet(
                title = "悬浮底栏",
                onDismiss = { showBarMode = false },
                items = FloatingBarMode.entries.map { mode ->
                    AppActionSheetItem(
                        title = floatingBarModeLabel(mode),
                        icon = if (mode == settings.floatingBarMode) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        supportingText = when (mode) {
                            FloatingBarMode.SMART -> "向下浏览时收起，回滚时展开"
                            FloatingBarMode.IMMERSIVE -> "向下浏览时收起，回到顶部时展开"
                        },
                        onClick = {
                            showBarMode = false
                            scope.launch { settingsRepository.setFloatingBarMode(mode) }
                        }
                    )
                }
            )
        }
        var showGlassClarity by remember { mutableStateOf(false) }
        SettingsRow(
            title = "底部玻璃通透度",
            subtitle = bottomGlassClarityLabel(settings.bottomGlassClarity),
            onClick = { showGlassClarity = true },
            trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) }
        )
        if (showGlassClarity) {
            AppActionSheet(
                title = "底部玻璃通透度",
                onDismiss = { showGlassClarity = false },
                items = BottomGlassClarity.entries.map { clarity ->
                    AppActionSheetItem(
                        title = bottomGlassClarityLabel(clarity),
                        icon = if (clarity == settings.bottomGlassClarity) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        supportingText = when (clarity) {
                            BottomGlassClarity.CLEAR -> "更容易看见底栏与按钮背后的内容"
                            BottomGlassClarity.BALANCED -> null
                            BottomGlassClarity.SOFT -> "模糊更强，让底部图标更易辨认"
                        },
                        onClick = {
                            showGlassClarity = false
                            scope.launch { settingsRepository.setBottomGlassClarity(clarity) }
                        }
                    )
                }
            )
        }
    }

    // 悬浮按钮 = the FAB in the bottom-right corner (新建笔记 / 新建待办). It is not the
    // bottom navigation bar — that row keeps the visual tier's own treatment.
    if (liquidFabAvailable && LocalVisualSpec.current.style != VisualStyle.LIQUID_GLASS.toThemeStyle()) {
        SectionHeader(title = "悬浮按钮")
        SettingsRow(
            title = "样式",
            subtitle = fabStyleSubtitle(settings.fabStyle)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FabStyle.entries.forEach { style ->
                FilterChip(
                    selected = settings.fabStyle == style,
                    onClick = { scope.launch { settingsRepository.setFabStyle(style) } },
                    label = { Text(fabStyleLabel(style)) }
                )
            }
        }
    }
    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

    SectionHeader(title = "便签")
    SettingsRow(title = "正文排版")
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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
    SettingsRow(
        title = "打字机模式",
        subtitle = "输入时让光标尽量保持在正文可见区域中部",
        trailing = {
            Switch(checked = settings.noteTypewriter, onCheckedChange = { enabled ->
                scope.launch { settingsRepository.setNoteTypewriter(enabled) }
            })
        }
    )
    SettingsRow(
        title = "首行作为标题",
        subtitle = "无独立标题的普通备忘用标题字号显示正文首行",
        trailing = {
            Switch(checked = settings.firstLineAsTitle, onCheckedChange = { enabled ->
                scope.launch { settingsRepository.setFirstLineAsTitle(enabled) }
            })
        }
    )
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
    SettingsRow(
        title = "编辑页显示日期",
        subtitle = when (settings.noteDateDisplay) {
            NoteDateDisplay.BOTH -> "同时显示创建时间与修改时间"
            NoteDateDisplay.CREATED -> "只显示创建时间"
            NoteDateDisplay.MODIFIED -> "只显示修改时间"
        }
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NoteDateDisplay.entries.forEach { option ->
            FilterChip(
                selected = settings.noteDateDisplay == option,
                onClick = { scope.launch { settingsRepository.setNoteDateDisplay(option) } },
                label = { Text(dateDisplayLabel(option)) }
            )
        }
    }
    SettingsRow(
        title = "列表显示时间",
        subtitle = when (settings.noteListTime) {
            NoteListTime.UPDATED -> "卡片显示最后一次修改的时间"
            NoteListTime.CREATED -> "卡片显示创建时间，写东西时列表顺序不会跟着变"
        }
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NoteListTime.entries.forEach { option ->
            FilterChip(
                selected = settings.noteListTime == option,
                onClick = { scope.launch { settingsRepository.setNoteListTime(option) } },
                label = { Text(listTimeLabel(option)) }
            )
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
    FabStyle.LIQUID_GLASS -> "液态玻璃"
}

private fun fabStyleSubtitle(style: FabStyle): String = when (style) {
    FabStyle.DEFAULT -> "与当前视觉风格一致：模糊面 + 1 dp 描边"
    FabStyle.LIQUID_GLASS -> "AndroidLiquidGlass：折射、色散与高光环；右下角按钮会变成一块玻璃片"
}

@Composable
private fun ColumnScope.FocusSection(
    settings: AppSettings,
    settingsRepository: SettingsRepository,
    scope: CoroutineScope,
    onPreset: (PresetDialog) -> Unit
) {
    SectionHeader(title = "时长")
    SettingsRow(
        title = "专注时长",
        subtitle = settings.focusMinutes.toString() + " 分钟",
        onClick = {
            onPreset(
                PresetDialog("专注时长", focusPresets, settings.focusMinutes) { value ->
                    scope.launch { settingsRepository.setFocusMinutes(value) }
                }
            )
        }
    )
    SettingsRow(
        title = "短休息",
        subtitle = settings.shortBreakMinutes.toString() + " 分钟",
        onClick = {
            onPreset(
                PresetDialog("短休息", breakPresets, settings.shortBreakMinutes) { value ->
                    scope.launch { settingsRepository.setShortBreakMinutes(value) }
                }
            )
        }
    )
    SettingsRow(
        title = "长休息",
        subtitle = settings.longBreakMinutes.toString() + " 分钟",
        onClick = {
            onPreset(
                PresetDialog("长休息", breakPresets, settings.longBreakMinutes) { value ->
                    scope.launch { settingsRepository.setLongBreakMinutes(value) }
                }
            )
        }
    )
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
        }
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

    SectionHeader(title = "目标")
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
        }
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

    NotificationSection()

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

    SectionHeader(title = "阶段流转")
    SettingsRow(
        title = "休息怎么进入",
        subtitle = when (settings.focusFlow) {
            FocusFlow.AUTO_BREAK -> "专注结束自动开始休息；下一轮专注需要你手动开始"
            FocusFlow.MANUAL -> "每个阶段都要手动开始"
            FocusFlow.AUTO_ALL -> "全程自动循环，直到手动停止"
        }
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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

    SectionHeader(title = "通知")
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
        }
    )
    if (isMiui()) {
        Text(
            text = "小米 / Redmi / POCO 上还有一层：系统的「省电策略」可能把应用限制成智能省电，" +
                "后台一被清掉，计时就整个停了，到点自然什么都不发生。把时迹的省电策略改成" +
                "「无限制」，顺手允许「自启动」，这一项才靠得住。",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
    }

    // Todo reminders go through AlarmManager, and on Android 12+ the platform quietly
    // downgrades an exact alarm to an inexact one unless the app is allowed to schedule
    // them. Nothing in the UI used to say so: a 08:00 reminder could land at 08:20 with no
    // explanation anywhere. The switch is not a runtime permission — this intent is the
    // only way the user can grant it, so the row is a door rather than a status line.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        SectionHeader(title = "待办提醒")
        SettingsRow(
            title = "准时提醒",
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
            }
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
    SettingsRow(
        title = "隐私备忘录",
        subtitle = "口令加密的私密备忘；锁定后连有多少条都不显示",
        onClick = onOpenPrivacy,
        trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) }
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

    SectionHeader(title = "回收站")
    SettingsRow(
        title = "备忘回收站",
        subtitle = "查看和恢复已删除的备忘",
        onClick = onOpenTrash,
        trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) }
    )
    // A swiped todo used to disappear for good: the rows were soft deleted but nothing
    // listed them again. Same retention window as the memo bin — the cleanup in
    // MaintenanceWorker now covers both tables.
    SettingsRow(
        title = "待办回收站",
        subtitle = "查看和恢复已删除的待办",
        onClick = onOpenTodoTrash,
        trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) }
    )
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
        }
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

    SectionHeader(title = "归档")
    SettingsRow(
        title = "查看归档",
        subtitle = "已归档的备忘不显示在列表里，可以在这里找回来",
        onClick = onOpenArchive,
        trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) }
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

    SectionHeader(title = "备份")
    SettingsRow(
        title = "导出备份",
        subtitle = settings.lastBackupExportAt?.let { lastBackup ->
            val date = TimeUtils.formatDateTime(lastBackup)
            val overdue = System.currentTimeMillis() - lastBackup > java.time.Duration.ofDays(7).toMillis()
            if (overdue) "上次本地备份：$date，已超过 7 天" else "上次本地备份：$date"
        } ?: "暂无本地备份导出记录",
        onClick = onExport
    )
    SettingsRow(
        title = "导入备份",
        subtitle = "从 JSON 备份恢复。会替换当前全部数据",
        onClick = onImport
    )
}

@Composable
private fun ColumnScope.SyncSection(
    settings: AppSettings,
    settingsRepository: SettingsRepository,
    syncRepository: SyncRepository,
    scope: CoroutineScope,
    snackbarHostState: SnackbarHostState,
    onPrompt: (TextPrompt) -> Unit
) {
    var testingConnection by remember { mutableStateOf(false) }
    var syncing by remember { mutableStateOf(false) }

    SectionHeader(title = "账号")
    SettingsRow(
        title = "服务器地址",
        subtitle = settings.syncUrl,
        onClick = {
            onPrompt(
                TextPrompt(
                    title = "服务器地址",
                    hint = "https://dav.jianguoyun.com/dav/",
                    initial = settings.syncUrl
                ) { scope.launch { settingsRepository.setSyncUrl(it) } }
            )
        }
    )
    SettingsRow(
        title = "账号",
        subtitle = settings.syncAccount.ifBlank { "未设置" },
        onClick = {
            onPrompt(
                TextPrompt(
                    title = "坚果云账号",
                    hint = "登录邮箱",
                    initial = settings.syncAccount
                ) { scope.launch { settingsRepository.setSyncAccount(it) } }
            )
        }
    )
    SettingsRow(
        title = "应用密码",
        subtitle = if (settings.syncPasswordSet) {
            "已设置，点按可修改"
        } else {
            "未设置 · 坚果云 → 账户信息 → 安全选项 → 添加应用密码"
        },
        onClick = {
            onPrompt(
                TextPrompt(
                    title = "应用密码",
                    hint = "不要填登录密码",
                    initial = "",
                    secret = true
                ) { scope.launch { settingsRepository.setSyncPassword(it) } }
            )
        }
    )
    SettingsRow(
        title = "同步目录",
        subtitle = "/" + settings.syncFolder + "/",
        onClick = {
            onPrompt(
                TextPrompt(
                    title = "同步目录",
                    hint = "时迹",
                    initial = settings.syncFolder
                ) { scope.launch { settingsRepository.setSyncFolder(it) } }
            )
        }
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

    SectionHeader(title = "同步")
    SettingsRow(
        title = "测试连接",
        subtitle = if (testingConnection) "正在连接…" else "验证地址、账号与应用密码",
        onClick = {
            if (!testingConnection) {
                testingConnection = true
                scope.launch {
                    val message = runCatching { AppMessage(syncRepository.testConnection()) }
                        .getOrElse { failureMessage("连接失败", it) }
                    testingConnection = false
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    )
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
        }
    )
    SettingsRow(
        title = "上次同步",
        subtitle = settings.lastSyncAt?.let { TimeUtils.formatDateTime(it) } ?: "尚未同步"
    )
    Text(
        text = "同步是手动的，不会在后台自动运行；云端每个数据类型一个文件，一次同步通常不到 10 次请求。",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
    // No Wi-Fi gate on purpose: sync only runs when the user taps it. Saying what it
    // costs is more useful than refusing to run on mobile data.
    Text(
        text = "流量提示：同步会消耗网络流量，移动数据同样可以同步；首次同步或改动较多时流量更大，建议在 Wi-Fi 下进行。",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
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
            "AndroidLiquidGlass：胶囊、边缘折射、色散与高光环"
        } else {
            "本机不支持，会自动退化为毛玻璃"
        }
    }

/** Why a heavy tier costs more, and what this particular device will really do. */
private fun visualStyleWarning(style: VisualStyle, capabilities: VisualCapabilities): String {
    val cost = if (style == VisualStyle.LIQUID_GLASS) {
        "液态玻璃会录制顶栏和底栏背后的内容，再做形状模糊、边缘折射与高光，每帧开销高于毛玻璃。"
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
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun ColorChoice(title: String, current: String, options: List<Pair<String, String>>, select: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val label = options.firstOrNull { it.first == current }?.second ?: options.first().second
    SettingsRow(title = title, subtitle = label, onClick = { expanded = !expanded },
        trailing = { Text(if (expanded) "收起" else "选择") })
    if (expanded) FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (key, name) ->
            FilterChip(selected = current == key, onClick = { select(key) }, label = { Text(name) })
        }
    }
}

private fun failureMessage(label: String, cause: Throwable): AppMessage {
    if (cause is CancellationException) throw cause
    val text = cause.message?.takeIf { it.isNotBlank() }?.let { "${label}：${it}" } ?: label
    return AppMessage(text, isError = true)
}
