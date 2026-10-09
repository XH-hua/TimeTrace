package com.timetrace.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
import com.timetrace.core.data.settings.ThemeMode
import com.timetrace.core.data.settings.VisualStyle as SettingsVisualStyle
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.theme.ChromeEdge
import com.timetrace.core.ui.theme.FrostedFill
import com.timetrace.core.ui.theme.LocalBottomBarInset
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.LocalVisualTuning
import com.timetrace.core.ui.theme.MotionDurations
import com.timetrace.core.ui.theme.MotionEasing
import com.timetrace.core.ui.theme.TimeTraceTheme
import com.timetrace.core.ui.theme.VisualTuningState
import com.timetrace.core.ui.theme.backdropSource
import com.timetrace.core.ui.theme.bottomBarBlurRadius
import com.timetrace.core.ui.theme.bottomBarBlurRamp
import com.timetrace.core.ui.theme.bottomBarHeavyBlurRadius
import com.timetrace.core.ui.theme.chromeFill
import com.timetrace.core.ui.theme.chromeHairlineOrNull
import com.timetrace.core.ui.theme.chromeHighlight
import com.timetrace.core.ui.theme.glassLip
import com.timetrace.core.ui.theme.rememberBackdropState
import com.timetrace.core.ui.theme.rememberMotion
import com.timetrace.core.ui.theme.rememberVisualTuningState
import com.timetrace.core.ui.theme.scrimColor
import com.timetrace.core.ui.theme.themePaperBrush
import com.timetrace.core.ui.theme.tierPaper
import com.timetrace.core.ui.theme.VisualStyle as ThemeVisualStyle
import com.timetrace.feature.focus.FocusScreen
import com.timetrace.feature.note.NoteEditorScreen
import com.timetrace.feature.note.NoteListScreen
import com.timetrace.feature.note.NoteTrashScreen
import com.timetrace.feature.note.SearchScreen
import com.timetrace.feature.stats.StatsScreen
import com.timetrace.feature.sync.SyncRepository
import com.timetrace.feature.todo.TodoDayScreen
import com.timetrace.feature.todo.TodoEditorScreen
import kotlin.math.hypot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as TimeTraceApp
        val container = app.container
        val syncRepository = app.sync
        setContent {
            val settings by container.settings.settings
                .collectAsStateWithLifecycle(initialValue = AppSettings())
            // One tuning snapshot for the whole app: the bars and the FAB read it, the
            // developer page writes through the repository. It is rebuilt from the persisted
            // numbers, so a value survives a restart, and a slider drag travels the same path
            // as 恢复默认值.
            val visualTuning = rememberVisualTuningState(settings.barTuning.toThemeTuning())
            // Motion, from the in-app switch OR the system's 移除动画 setting. Provided above
            // the whole shell so every screen — including the ones that do not exist yet —
            // reads the same answer.
            val motion = rememberMotion(settings.reduceMotion)

            val wantedDark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // ---- The theme change, drawn as ink spreading from the finger ----------------
            //
            // `shownDark` is the theme that is actually composed, and it trails the requested
            // one by exactly one reveal: the circle covers the screen first, then the palette
            // flips underneath it and the cover comes off in the same frame. Switching the
            // theme and *then* animating it can only ever be a fade — and a fade of two theme
            // trees is not available to us anyway (it would compose the app shell twice and the
            // second shell would own a second NavHost).
            //
            // Alternatives that were tried or considered and why they lost:
            // - animating all 35 colour roles: cost ~14 frames of full-tree recomposition, and
            //   it still changed the status-bar strip at a different moment from the content
            //   (measured), which is exactly the "the page changed, then the top bar did"
            //   report this replaces;
            // - `Crossfade` between two themes: two app shells, see above.
            var shownDark by remember { mutableStateOf(wantedDark) }
            var revealing by remember { mutableStateOf(false) }
            // Null until a finger has actually gone down: a theme that differs at startup (a
            // persisted 深色 on a light system, say) then switches without pretending someone
            // dropped ink in the top-left corner.
            var revealOrigin by remember { mutableStateOf<Offset?>(null) }
            val reveal = remember { Animatable(0f) }

            LaunchedEffect(wantedDark) {
                if (wantedDark == shownDark) return@LaunchedEffect
                if (revealOrigin == null) {
                    shownDark = wantedDark
                    return@LaunchedEffect
                }
                revealing = true
                reveal.snapTo(0f)
                reveal.animateTo(
                    targetValue = 1f,
                    animationSpec = motion.tween(MotionDurations.REVEAL, MotionEasing.Standard)
                )
                // One frame, two writes: the palette changes under the cover and the cover is
                // removed in the same recomposition, so the switch itself is never on screen.
                shownDark = wantedDark
                revealing = false
            }

            CompositionLocalProvider(LocalMotion provides motion) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // Where the ink starts. Observed on the Initial pass and never
                        // consumed, so it cannot swallow the tap it is reporting.
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.type == PointerEventType.Press) {
                                        event.changes.firstOrNull()?.let { revealOrigin = it.position }
                                    }
                                }
                            }
                        }
                ) {
                    TimeTraceTheme(
                        darkTheme = shownDark,
                        dynamicColor = settings.dynamicColor,
                        visualStyle = settings.visualStyle.toThemeStyle()
                    ) {
                        CompositionLocalProvider(LocalVisualTuning provides visualTuning) {
                            Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
                                NotificationPermissionRequest()
                                AppShell(container = container, syncRepository = syncRepository)
                            }
                        }
                    }

                    if (revealing) {
                        // The incoming tier's paper, which is why this asks for it by name
                        // instead of reading the theme that is still on screen.
                        val ink = themePaperBrush(
                            darkTheme = wantedDark,
                            dynamicColor = settings.dynamicColor,
                            visualStyle = settings.visualStyle.toThemeStyle()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val origin = revealOrigin ?: Offset.Zero
                            val dx = maxOf(origin.x, size.width - origin.x)
                            val dy = maxOf(origin.y, size.height - origin.y)
                            // `reveal.value` is read here, in the draw phase, so a frame of the
                            // reveal invalidates drawing only — no recomposition of the app.
                            drawCircle(
                                brush = ink,
                                radius = hypot(dx, dy) * reveal.value,
                                center = origin
                            )
                        }
                    }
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
    fabTintAlpha = fabTintAlpha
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

    // A todo can hand a task over to the pomodoro through this one-shot signal.
    var pendingFocusTodoId by remember { mutableStateOf<String?>(null) }

    val tabs = listOf(
        TabSpec(Routes.NOTES, "备忘录", Icons.Filled.Edit),
        TabSpec(Routes.TODOS, "待办", Icons.Filled.CheckCircle),
        TabSpec(Routes.FOCUS, "专注", Icons.Filled.PlayArrow),
        TabSpec(Routes.STATS, "统计", Icons.Filled.BarChart)
    )

    // The bar floats over the content instead of pushing it up, so list rows slide
    // under its fade — that is the whole point of the translucent bar. Rows therefore
    // have to reserve the space themselves, which is what LocalBottomBarInset is for.
    // 80.dp mirrors NavigationBarDefaults.ContainerHeight; the system navigation inset
    // is added because the bar draws that padding inside its own height.
    val bottomBarInset = if (showBottomBar) {
        80.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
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
                Box(
                    modifier = Modifier
                        .onGloballyPositioned { barOriginInRoot = it.positionInRoot() }
                        .glassLip(if (frosted) chromeHairlineOrNull() else null)
                ) {
                if (frosted && blurRadius != null) {
                    FrostedFill(
                        state = backdrop,
                        panelOriginInRoot = barOriginInRoot,
                        blurRadius = blurRadius,
                        // 底栏同款两段式渐变：上沿 35dp → 50dp 后恒定。内容从这条边爬上
                        // 来，所以渐变从 top 边算起；遮罩仍走渐变（15%，远端实、近端淡）。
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
    ) { padding ->
        CompositionLocalProvider(LocalBottomBarInset provides bottomBarInset) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                // Wrapped only when something above actually blurs. The recording is a
                // full-size offscreen pass, and paying for it to nobody's benefit would
                // show up as jank on exactly the screens that scroll the most.
                .then(if (frosted) Modifier.backdropSource(backdrop) else Modifier)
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
                        onOpenNote = { id -> navController.navigate(Routes.noteEditor(id)) },
                        onCreateNote = { navController.navigate(Routes.noteEditor(null)) },
                        onOpenSearch = { navController.navigate(Routes.NOTE_SEARCH) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                    )
                }

                composable(
                    // Navigation needs the placeholder in braces: {arg}. Writing the bare
                    // constant declares a literal value instead of an argument slot.
                    route = "${Routes.NOTE_EDITOR}?${Routes.ARG_NOTE_ID}={${Routes.ARG_NOTE_ID}}",
                    arguments = listOf(
                        navArgument(Routes.ARG_NOTE_ID) {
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
                            onOpenTrash = { navController.navigate(Routes.NOTE_TRASH) }
                        )
                    }
                }
            }
        }
        }
    }
}
