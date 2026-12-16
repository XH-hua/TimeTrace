package com.timetrace.app

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.timetrace.core.data.di.AppContainer
import com.timetrace.core.data.settings.AppSettings
import com.timetrace.core.data.settings.BarTuning
import com.timetrace.core.data.settings.FabStyle
import com.timetrace.core.data.settings.ThemeMode
import com.timetrace.core.data.settings.VisualStyle as SettingsVisualStyle
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.LocalLiquidGlassFab
import com.timetrace.core.ui.components.LiquidGlassBottomBar
import com.timetrace.core.ui.components.LiquidGlassBottomBarItem
import com.timetrace.core.ui.components.LIQUID_GLASS_BOTTOM_BAR_GAP_DP
import com.timetrace.core.ui.components.LIQUID_GLASS_BOTTOM_BAR_HEIGHT_DP
import com.timetrace.core.ui.theme.ChromeEdge
import com.timetrace.core.ui.theme.FrostedFill
import com.timetrace.core.ui.theme.LocalBottomBarInset
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.LocalVisualTuning
import com.timetrace.core.ui.theme.LocalVisualSpec
import com.timetrace.core.ui.theme.MotionDurations
import com.timetrace.core.ui.theme.MotionEasing
import com.timetrace.core.ui.theme.TimeTraceTheme
import com.timetrace.core.ui.theme.VisualTuningState
import com.timetrace.core.ui.theme.backdropSource
import com.timetrace.core.ui.theme.bottomBarBlurRadius
import com.timetrace.core.ui.theme.bottomBarBlurRamp
import com.timetrace.core.ui.theme.bottomBarHeavyBlurRadius
import com.timetrace.core.ui.theme.capture
import com.timetrace.core.ui.theme.chromeFill
import com.timetrace.core.ui.theme.chromeHairlineOrNull
import com.timetrace.core.ui.theme.chromeHighlight
import com.timetrace.core.ui.theme.glassLip
import com.timetrace.core.ui.theme.rememberBackdropState
import com.timetrace.core.ui.theme.rememberMotion
import com.timetrace.core.ui.theme.rememberSnapshotState
import com.timetrace.core.ui.theme.rememberVisualTuningState
import com.timetrace.core.ui.theme.scrimColor
import com.timetrace.core.ui.theme.snapshotSource
import com.timetrace.core.ui.theme.tierPaper
import com.timetrace.core.ui.theme.VisualStyle as ThemeVisualStyle
import com.timetrace.feature.focus.FocusScreen
import com.timetrace.feature.note.ArchiveScreen
import com.timetrace.feature.note.NoteEditorScreen
import com.timetrace.feature.note.NoteListScreen
import com.timetrace.feature.note.FolderManagerScreen
import com.timetrace.feature.note.NoteTrashScreen
import com.timetrace.feature.note.PrivacyScreen
import com.timetrace.feature.note.PrivateEditorScreen
import com.timetrace.feature.note.SearchScreen
import com.timetrace.feature.stats.StatsScreen
import com.timetrace.feature.sync.SyncRepository
import com.timetrace.feature.todo.TodoDayScreen
import com.timetrace.feature.todo.TodoEditorScreen
import com.timetrace.feature.todo.TodoTrashScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as TimeTraceApp
        val container = app.container
        val syncRepository = app.sync
        setContent {
            val settings by container.settings.settings
                .collectAsStateWithLifecycle(initialValue = AppSettings())
            // 隐私备忘录: leaving the app records the moment, coming back locks the vault if it
            // has been in the background longer than the window. See VaultRepository.
            VaultAutoLock(container.vault)
            // One tuning snapshot for the whole app: the bars and the FAB read it, the
            // developer page writes through the repository. It is rebuilt from the persisted
            // numbers, so a value survives a restart, and a slider drag travels the same path
            // as 恢复默认值.
            //
            // 实验模式 (调试选项) swaps in a second record rather than editing this one: the
            // sliders keep editing the default set, so turning the switch off returns the
            // bars to exactly the numbers the user had.
            val effectiveBarTuning =
                if (settings.experimentalGlass) BarTuning.EXPERIMENTAL else settings.barTuning
            val visualTuning = rememberVisualTuningState(effectiveBarTuning.toThemeTuning())
            // Motion, from the in-app switch OR the system's 移除动画 setting. Provided above
            // the whole shell so every screen — including the ones that do not exist yet —
            // reads the same answer.
            val motion = rememberMotion(settings.reduceMotion)

            val wantedDark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // ---- The theme change, drawn as the old screen being peeled away --------------
            //
            // `shownDark` is the theme that is actually composed. It flips in the frame the
            // sheet of the *previous* screen goes up, so the change itself is never on screen:
            // what is watched is the circle eating the old picture, with the real new
            // interface underneath it. The previous version drew a circle of the *incoming
            // paper* instead, which is why the interface seemed to switch only once the circle
            // had finished — a flat colour is not an interface, so the top bar's own surface
            // did not exist until the real tree came back.
            //
            // Alternatives that were tried or considered and why they lost:
            // - animating all 35 colour roles: cost ~14 frames of full-tree recomposition, and
            //   it still changed the status-bar strip at a different moment from the content
            //   (measured), which is exactly the "the page changed, then the top bar did"
            //   report this replaces;
            // - `Crossfade` between two themes: two app shells, so a second NavHost and a
            //   thrown-away back stack.
            var shownDark by remember { mutableStateOf(wantedDark) }
            val peelSnapshot = rememberSnapshotState()
            val peelProgress = remember { Animatable(0f) }
            var peelSheet by remember { mutableStateOf<ImageBitmap?>(null) }
            var peelOrigin by remember { mutableStateOf(Offset.Zero) }
            var windowSize by remember { mutableStateOf(IntSize.Zero) }
            // Null until a control has reported one, so a change nobody touched (跟随系统
            // switching on its own) grows from the middle of the screen instead of from
            // wherever a finger last happened to be.
            var reportedAnchor by remember { mutableStateOf<Offset?>(null) }
            // Remembered without keys: a fresh lambda on every recomposition would change a
            // static CompositionLocal's value, and a static local that changes invalidates the
            // whole subtree below it.
            val reportAnchor: (Offset) -> Unit = remember { { reportedAnchor = it } }

            LaunchedEffect(wantedDark) {
                if (wantedDark == shownDark) return@LaunchedEffect
                // A few frames of an unchanged screen, spent before anything is drawn from
                // the picture, so the cost of taking it is invisible.
                val sheet = if (motion.reduced) null else peelSnapshot.capture()
                val anchor = reportedAnchor
                reportedAnchor = null
                // One frame, two writes: the palette changes under the sheet and the sheet goes
                // up in the same recomposition, so the switch itself is never visible.
                shownDark = wantedDark
                if (sheet == null) return@LaunchedEffect
                peelOrigin = anchor ?: Offset(windowSize.width / 2f, windowSize.height / 2f)
                peelSheet = sheet
                peelProgress.snapTo(0f)
                try {
                    peelProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = motion.tween(MotionDurations.REVEAL, MotionEasing.Standard)
                    )
                } finally {
                    // Identity-checked: toggling again cancels this effect and starts its own
                    // peel, and the cancelled one must not take the new sheet down with it.
                    if (peelSheet === sheet) peelSheet = null
                }
            }

            CompositionLocalProvider(
                LocalMotion provides motion,
                LocalThemePeelAnchor provides reportAnchor
            ) {
                // The window's own theme is fixed (Theme.Material.Light), and since Android 15
                // draws the app edge to edge it is the app that owns the system bars' icon
                // colour. Nobody was setting it, so the icons kept the window theme's light
                // colour: measured, the top 140 rows of every light-mode capture since 0.6.9
                // have a darkest pixel of 255 — a white clock on a white bar. Driving it from
                // `shownDark` rather than from the requested theme also puts the icons in the
                // same frame as the reveal, instead of arriving on their own schedule.
                val view = LocalView.current
                if (!view.isInEditMode) {
                    SideEffect {
                        val window = (view.context as? Activity)?.window ?: return@SideEffect
                        WindowInsetsControllerCompat(window, view).apply {
                            isAppearanceLightStatusBars = !shownDark
                            isAppearanceLightNavigationBars = !shownDark
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // Only for the fallback origin of a change nobody touched.
                        .onSizeChanged { windowSize = it }
                ) {
                    // The recording that the peel's circle eats. It wraps the theme, so the
                    // picture is of the whole window — bars and paper included — and it
                    // records only while a peel is being prepared.
                    Box(modifier = Modifier.fillMaxSize().snapshotSource(peelSnapshot)) {
                        TimeTraceTheme(
                            darkTheme = shownDark,
                            dynamicColor = settings.dynamicColor,
                            visualStyle = settings.visualStyle.toThemeStyle()
                        ) {
                            CompositionLocalProvider(
                                LocalVisualTuning provides visualTuning,
                                // 设置 · 样式 → 悬浮按钮样式. The FAB still falls back on its
                                // own when the tier or the device cannot supply a backdrop.
                                LocalLiquidGlassFab provides (settings.fabStyle == FabStyle.LIQUID_GLASS)
                            ) {
                                Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
                                    NotificationPermissionRequest()
                                    AppShell(container = container, syncRepository = syncRepository)
                                }
                            }
                        }
                    }

                    ThemePeelOverlay(
                        sheet = peelSheet,
                        origin = peelOrigin,
                        revealed = { peelProgress.value }
                    )
                }
            }
        }
    }
}

/**
 * The tier as stored (core-data, what DataStore keeps) against the tier as rendered
 * (core-ui, what the theme knows how to draw). Two enums exist because core-ui must not
 * depend on core-data, and the settings page needs the same translation the theme gets.
 *
 * Exhaustive on purpose — there is no else branch, so adding a tier without deciding how
 * it renders breaks the build instead of silently drawing Material 3.
 */
internal fun SettingsVisualStyle.toThemeStyle(): ThemeVisualStyle = when (this) {
    SettingsVisualStyle.MINIMAL -> ThemeVisualStyle.MINIMAL
    SettingsVisualStyle.MATERIAL3 -> ThemeVisualStyle.MATERIAL3
    SettingsVisualStyle.GLASS -> ThemeVisualStyle.GLASS
    SettingsVisualStyle.LIQUID_GLASS -> ThemeVisualStyle.LIQUID_GLASS
}

/**
 * The persisted bar numbers against the theme's view of them. Same reason as the tier
 * mapping above: core-ui cannot see core-data's settings types.
 */
internal fun BarTuning.toThemeTuning(): VisualTuningState = VisualTuningState(
    topBlur = topBlur,
    topHeavyBlur = topHeavyBlur,
    topTintAlpha = topTintAlpha,
    topRampFromEdge = topRampFromEdge,
    bottomBlur = bottomBlur,
    bottomHeavyBlur = bottomHeavyBlur,
    bottomTintAlpha = bottomTintAlpha,
    bottomRampFromEdge = bottomRampFromEdge,
    fabBlur = fabBlur,
    fabTintAlpha = fabTintAlpha,
    downsampleBlur = downsampleBlur
)

/** Android 13+ needs an explicit grant before reminders can be posted. */
@Composable
private fun NotificationPermissionRequest() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {}
    )
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

private data class TabSpec(val route: String, val label: String, val icon: ImageVector)

@Composable
private fun AppShell(container: AppContainer, syncRepository: SyncRepository) {
    val navController = rememberNavController()
    val motion = LocalMotion.current
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = Routes.tabs.any { currentRoute?.startsWith(it) == true }

    // 隐私备忘录: one visit, one unlock. Leaving the privacy pages (back to the list, or the
    // bottom bar) locks the vault immediately, so the next visit needs the fingerprint or
    // passphrase again. The private editor is part of the section: opening a memo and coming
    // back must not throw the key away, which is why this watches the route prefix rather
    // than the individual screens.
    val inPrivacySection = currentRoute != null &&
        (currentRoute.startsWith(Routes.PRIVACY) || currentRoute.startsWith(Routes.PRIVATE_EDITOR))
    var wasInPrivacySection by remember { mutableStateOf(false) }
    LaunchedEffect(inPrivacySection) {
        if (wasInPrivacySection && !inPrivacySection) container.vault.lock()
        wasInPrivacySection = inPrivacySection
    }

    // A todo can hand a task over to the pomodoro through this one-shot signal.
    var pendingFocusTodoId by remember { mutableStateOf<String?>(null) }

    val tabs = listOf(
        TabSpec(Routes.NOTES, "备忘录", Icons.Outlined.Edit),
        TabSpec(Routes.TODOS, "待办", Icons.Outlined.CheckCircle),
        TabSpec(Routes.FOCUS, "专注", Icons.Outlined.PlayArrow),
        TabSpec(Routes.STATS, "统计", Icons.Outlined.BarChart)
    )

    val useLiquidBottomBar = showBottomBar &&
        LocalVisualSpec.current.style == ThemeVisualStyle.LIQUID_GLASS

    // Both bars float over the content instead of pushing it up, so list rows slide
    // under them. The ordinary Material bar is 80dp; the AndroidLiquidGlass capsule is
    // 64dp with an 8dp gap below it. The system navigation inset is added in both cases.
    val bottomBarInset = if (showBottomBar) {
        val barHeight = if (useLiquidBottomBar) {
            (LIQUID_GLASS_BOTTOM_BAR_HEIGHT_DP + LIQUID_GLASS_BOTTOM_BAR_GAP_DP).dp
        } else {
            80.dp
        }
        barHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    } else {
        0.dp
    }
    val scrim = scrimColor()
    val barBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to Color.Transparent,
            0.22f to scrim.copy(alpha = 0.80f),
            0.55f to scrim,
            1f to scrim
        )
    )

    // Frosted chrome. The bar is the only surface that gets a real blur: it is the one
    // piece that permanently sits over content, so one recorded backdrop and one blur
    // pass cover it, while a blur per list card would cost a pass per card.
    val backdrop = rememberBackdropState()
    val blurRadius = bottomBarBlurRadius()
    val heavyBlurRadius = bottomBarHeavyBlurRadius()
    val frosted = blurRadius != null && showBottomBar
    var barOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    Scaffold(
        // Only the top is reserved here. Each screen's own Scaffold/TopAppBar applies
        // the status-bar inset; letting both do it doubles the top padding.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                if (useLiquidBottomBar) {
                    LiquidGlassBottomBar(
                        state = backdrop,
                        items = tabs.map { tab ->
                            LiquidGlassBottomBarItem(
                                label = tab.label,
                                icon = tab.icon,
                                selected = currentRoute?.startsWith(tab.route) == true,
                                onClick = {
                                    if (currentRoute != tab.route) {
                                        navController.navigate(tab.route) {
                                            popUpTo(Routes.NOTES) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                            )
                        }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .onGloballyPositioned { barOriginInRoot = it.positionInRoot() }
                            .glassLip(if (frosted) chromeHairlineOrNull() else null)
                    ) {
                        if (frosted) {
                            FrostedFill(
                                state = backdrop,
                                panelOriginInRoot = barOriginInRoot,
                                blurRadius = blurRadius,
                                // 毛玻璃沿用两段式渐变：内容从这条边爬上来，所以渐变从
                                // top 边算起；AndroidLiquidGlass 档不走这条旧管线。
                                heavyBlurRadius = heavyBlurRadius,
                                ramp = bottomBarBlurRamp(ChromeEdge.TOP),
                                scrim = chromeFill(ChromeEdge.TOP),
                                highlight = chromeHighlight()
                            )
                        }
                        NavigationBar(
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp,
                            // Flat tiers keep the fade: content dissolving into the bar reads
                            // better than a hard edge with no blur to soften it.
                            modifier = if (frosted) Modifier else Modifier.background(barBrush)
                        ) {
                            tabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentRoute?.startsWith(tab.route) == true,
                                    onClick = {
                                        if (currentRoute != tab.route) {
                                            navController.navigate(tab.route) {
                                                popUpTo(Routes.NOTES) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        CompositionLocalProvider(LocalBottomBarInset provides bottomBarInset) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                // Wrapped only when something above actually blurs. The recording is a
                // full-size offscreen pass, and paying for it to nobody's benefit would
                // show up as jank on exactly the screens that scroll the most.
                .then(
                    if (frosted) {
                        Modifier.backdropSource(backdrop)
                    } else {
                        Modifier
                    }
                )
                // The paper has to come *after* the source in the chain, which puts it
                // inside the recorded node. Painted before, it stays outside the recording,
                // the sample is left half transparent, and the live pixels scrolling under
                // the bar win against the blur — which is exactly how the bar looked until
                // this was noticed.
                .then(Modifier.tierPaper())
                .padding(top = padding.calculateTopPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.NOTES,
                // Page transitions live in NavMotion, and every one of them is built from the
                // session's Motion — so 减少动效 turns navigation into an instant swap too.
                // This also replaces navigation-compose's own default, which is a 700ms
                // cross-fade: long enough that switching tabs feels like waiting.
                enterTransition = { transitionEnter(motion) },
                exitTransition = { transitionExit(motion) },
                popEnterTransition = { transitionPopEnter(motion) },
                popExitTransition = { transitionPopExit(motion) }
            ) {
                composable(Routes.NOTES) {
                    NoteListScreen(
                        noteRepository = container.notes,
                        todoRepository = container.todos,
                        settingsRepository = container.settings,
                        folderRepository = container.folders,
                        vault = container.vault,
                        privateNoteRepository = container.privateNotes,
                        syncStatusRepository = container.syncStatus,
                        // The sync line in the top chrome runs the same manual sync as
                        // 设置 · 坚果云同步 →「立即同步」. feature-note cannot see
                        // SyncRepository (it lives in feature-sync), so the app hands the
                        // call down as a suspend lambda and the screen only reports it.
                        onSyncNow = { syncRepository.syncNow().describe() },
                        onOpenNote = { id -> navController.navigate(Routes.noteEditor(id)) },
                        onCreateNote = { folderId -> navController.navigate(Routes.noteEditor(null, folderId)) },
                        onOpenSearch = { navController.navigate(Routes.NOTE_SEARCH) },
                        onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenFolderManager = { navController.navigate(Routes.FOLDER_MANAGER) }
                    )
                }

                composable(Routes.FOLDER_MANAGER) {
                    FolderManagerScreen(container.folders) { navController.popBackStack() }
                }

                composable(
                    // Navigation needs the placeholder in braces: {arg}. Writing the bare
                    // constant declares a literal value instead of an argument slot.
                    route = "${Routes.NOTE_EDITOR}?${Routes.ARG_NOTE_ID}={${Routes.ARG_NOTE_ID}}&${Routes.ARG_FOLDER_ID}={${Routes.ARG_FOLDER_ID}}",
                    arguments = listOf(
                        navArgument(Routes.ARG_NOTE_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument(Routes.ARG_FOLDER_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) { entry ->
                    val noteId = entry.arguments?.getString(Routes.ARG_NOTE_ID)
                    NoteEditorScreen(
                        noteRepository = container.notes,
                        todoRepository = container.todos,
                        tagRepository = container.tags,
                        folderRepository = container.folders,
                        settingsRepository = container.settings,
                        noteId = noteId,
                        // Only a new memo takes this: the editor reads an existing memo's
                        // folder from its row.
                        initialFolderId = entry.arguments?.getString(Routes.ARG_FOLDER_ID),
                        onBack = { navController.popBackStack() },
                        onTodoCreated = {
                            navController.navigate(Routes.TODOS) {
                                popUpTo(Routes.NOTES) { saveState = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Routes.NOTE_SEARCH) {
                    SearchScreen(
                        noteRepository = container.notes,
                        todoRepository = container.todos,
                        tagRepository = container.tags,
                        settingsRepository = container.settings,
                        onOpenNote = { id -> navController.navigate(Routes.noteEditor(id)) },
                        onOpenTodo = { id -> navController.navigate(Routes.todoEditor(id, TimeUtils.today())) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.NOTE_TRASH) {
                    NoteTrashScreen(
                        noteRepository = container.notes,
                        onBack = { navController.popBackStack() }
                    )
                }

                // Archiving used to be a one-way door: the flag was written and nothing ever
                // listed it again. This is the way back in.
                composable(Routes.NOTE_ARCHIVE) {
                    ArchiveScreen(
                        noteRepository = container.notes,
                        onOpenNote = { id -> navController.navigate(Routes.noteEditor(id)) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // 隐私备忘录: a locked vault only shows the unlock panel; the page owns
                // FLAG_SECURE and the auto-lock countdown.
                composable(Routes.PRIVACY) {
                    PrivacyScreen(
                        vault = container.vault,
                        privateNotes = container.privateNotes,
                        settingsRepository = container.settings,
                        folderRepository = container.folders,
                        onOpenNote = { id -> navController.navigate(Routes.privateEditor(id)) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("${Routes.PRIVATE_EDITOR}?${Routes.ARG_NOTE_ID}={${Routes.ARG_NOTE_ID}}") { entry ->
                    PrivateEditorScreen(
                        privateNotes = container.privateNotes,
                        folderRepository = container.folders,
                        settingsRepository = container.settings,
                        noteId = entry.arguments?.getString(Routes.ARG_NOTE_ID).orEmpty(),
                        onBack = { navController.popBackStack() }
                    )
                }

                // Same hole on the todo side: a swipe deleted the row with no way to see it
                // again. See TodoTrashScreen.
                composable(Routes.TODO_TRASH) {
                    TodoTrashScreen(
                        todoRepository = container.todos,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.TODOS) {
                    TodoDayScreen(
                        todoRepository = container.todos,
                        onAddTodo = { date -> navController.navigate(Routes.todoEditor(null, date)) },
                        onEditTodo = { id -> navController.navigate(Routes.todoEditor(id, TimeUtils.today())) },
                        onStartFocus = { todoId ->
                            pendingFocusTodoId = todoId
                            navController.navigate(Routes.FOCUS) {
                                popUpTo(Routes.NOTES) { saveState = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(
                    route = "${Routes.TODO_EDITOR}?${Routes.ARG_TODO_ID}={${Routes.ARG_TODO_ID}}&${Routes.ARG_DATE}={${Routes.ARG_DATE}}",
                    arguments = listOf(
                        navArgument(Routes.ARG_TODO_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument(Routes.ARG_DATE) {
                            type = NavType.LongType
                            defaultValue = TimeUtils.today()
                        }
                    )
                ) { entry ->
                    TodoEditorScreen(
                        todoRepository = container.todos,
                        todoId = entry.arguments?.getString(Routes.ARG_TODO_ID),
                        initialDate = entry.arguments?.getLong(Routes.ARG_DATE) ?: TimeUtils.today(),
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Routes.FOCUS) {
                    FocusScreen(
                        todoRepository = container.todos,
                        focusRepository = container.focus,
                        settingsRepository = container.settings,
                        preselectedTodoId = pendingFocusTodoId,
                        onConsumePreselection = { pendingFocusTodoId = null }
                    )
                }

                composable(Routes.STATS) {
                    StatsScreen(
                        todoRepository = container.todos,
                        focusRepository = container.focus,
                        settingsRepository = container.settings
                    )
                }

                // 设置分成一个索引页和四个叶子页，每个一条路由。
                SettingsSection.entries.forEach { settingsSection ->
                    composable(settingsSection.route) {
                        SettingsScreen(
                            section = settingsSection,
                            settingsRepository = container.settings,
                            backupExporter = container.backup,
                            backupImporter = container.restore,
                            syncRepository = syncRepository,
                            appVersion = BuildConfig.VERSION_NAME,
                            onBack = { navController.popBackStack() },
                            onOpenSection = { navController.navigate(it.route) },
                            onOpenTrash = { navController.navigate(Routes.NOTE_TRASH) },
                            onOpenTodoTrash = { navController.navigate(Routes.TODO_TRASH) },
                            onOpenArchive = { navController.navigate(Routes.NOTE_ARCHIVE) },
                            onOpenPrivacy = { navController.navigate(Routes.PRIVACY) }
                        )
                    }
                }
            }
        }
        }
    }
}
