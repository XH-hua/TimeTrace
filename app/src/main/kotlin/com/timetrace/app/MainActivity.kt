package com.timetrace.app

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import com.timetrace.core.ui.components.AppMessageOverlay
import com.timetrace.core.ui.components.FrostedFab
import com.timetrace.core.ui.components.LocalShellFab
import com.timetrace.core.ui.components.LocalShellFabClearance
import com.timetrace.core.ui.components.LocalTabChrome
import com.timetrace.core.ui.components.TabChrome
import com.timetrace.core.data.settings.BottomGlassClarity
import com.timetrace.core.data.settings.FloatingBarMode
import com.timetrace.feature.focus.FocusTimer
import com.timetrace.feature.focus.prefersCompactNavigation
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.derivedStateOf
import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import com.timetrace.core.data.settings.accentKey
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.unit.Dp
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
import com.timetrace.core.ui.components.LIQUID_GLASS_BOTTOM_BAR_COMPACT_DP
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
import com.timetrace.core.ui.theme.GlassExperiments
import com.timetrace.core.ui.theme.LocalGlassExperiments
import com.timetrace.core.ui.theme.BottomGlassMaterial
import com.timetrace.core.ui.theme.LocalBottomGlassMaterial
import com.timetrace.core.ui.theme.ExperimentalGlassJoin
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
import com.timetrace.feature.focus.FocusHistoryScreen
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
        val glassExperiments = GlassExperiments(
            if (BuildConfig.GLASS_LAB) {
                intent.getIntExtra("glass_experiments", 3) and 7
            } else 0
        )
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
                            visualStyle = settings.visualStyle.toThemeStyle(),
                            brandPalette = settings.brandPalette,
                            brandAccent = settings.themeAccents[settings.accentKey(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)] ?: "AUTO",
                            sakuraBackground = settings.sakuraBackground
                        ) {
                            val glassMaterial = when (settings.bottomGlassClarity) {
                                BottomGlassClarity.CLEAR -> BottomGlassMaterial.Clear
                                BottomGlassClarity.BALANCED -> BottomGlassMaterial.Balanced
                                BottomGlassClarity.SOFT -> BottomGlassMaterial.Soft
                            }
                            CompositionLocalProvider(
                                LocalVisualTuning provides visualTuning,
                                LocalGlassExperiments provides glassExperiments,
                                LocalBottomGlassMaterial provides glassMaterial,
                                // 设置 · 外观 → 悬浮按钮样式. The FAB still falls back on its
                                // own when the tier or the device cannot supply a backdrop.
                                LocalLiquidGlassFab provides (settings.fabStyle == FabStyle.LIQUID_GLASS)
                            ) {
                                Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
                                    NotificationPermissionRequest()
                                    AppShell(container, syncRepository, settings.floatingBarMode, settings.conflicts)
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

private class LiquidNavigationGeometry(val progress: Float, safeBottom: Dp, bottomGap: Dp) {
    private val barHeight = (LIQUID_GLASS_BOTTOM_BAR_HEIGHT_DP -
        (LIQUID_GLASS_BOTTOM_BAR_HEIGHT_DP - LIQUID_GLASS_BOTTOM_BAR_COMPACT_DP) * progress).dp
    val barTop = safeBottom + bottomGap + barHeight
    val fabDiameter = (56f - 4f * progress).dp
    val fabBottom = safeBottom + bottomGap + (barHeight + 16.dp) * (1f - progress)
    val fabTop = fabBottom + fabDiameter
}

@Composable
private fun TabMessageOverlay(
    host: SnackbarHostState,
    modifier: Modifier,
    barInset: Dp,
    safeBottom: Dp,
    liquid: Boolean,
    hasFab: Boolean,
    geometry: () -> LiquidNavigationGeometry
) {
    val live = if (liquid) geometry() else null
    val inset = live?.barTop ?: maxOf(barInset, safeBottom)
    AppMessageOverlay(
        hostState = host,
        bottomInset = inset,
        fabTop = if (hasFab) live?.fabTop ?: (inset + 72.dp) else 0.dp,
        fabEndSpan = if (hasFab) 16.dp + (live?.fabDiameter ?: 56.dp) else 0.dp,
        modifier = modifier
    )
}

@Composable
private fun AppShell(
    container: AppContainer,
    syncRepository: SyncRepository,
    barMode: FloatingBarMode,
    conflicts: Set<String>
) {
    val navController = rememberNavController()
    val shellScope = rememberCoroutineScope()
    var conversion by remember { mutableStateOf<ConversionRequest?>(null) }
    var promptConflicts by remember { mutableStateOf(false) }
    var reviewing by remember { mutableStateOf(false) }
    LaunchedEffect(syncRepository) {
        syncRepository.review.collect { promptConflicts = true }
    }
    if (promptConflicts && conflicts.isNotEmpty()) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { promptConflicts = false },
            title = { Text("有 ${conflicts.size} 条冲突待处理") },
            text = { Text("已保留双方内容。也可以稍后在坚果云同步设置中处理。") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { promptConflicts = false; reviewing = true }) { Text("对比处理") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { promptConflicts = false }) { Text("稍后") }
            }
        )
    }
    if (reviewing) ConflictReview(syncRepository, conflicts) { reviewing = false }
    val conversionHost = remember { SnackbarHostState() }
    conversion?.let { request ->
        ConvertDialog(container, syncRepository, request, shellScope, dismiss = { conversion = null }) { message ->
            conversionHost.currentSnackbarData?.dismiss()
            val result = conversionHost.showSnackbar(message, "去备份到云端", duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) {
                navController.navigate(SettingsSection.SYNC.route) { launchSingleTop = true }
            }
        }
    }
    val motion = LocalMotion.current
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var contextualSelection by remember { mutableStateOf(false) }
    LaunchedEffect(currentRoute) { contextualSelection = false }
    val liquidStyle = LocalVisualSpec.current.style == ThemeVisualStyle.LIQUID_GLASS
    val onTab = if (liquidStyle) currentRoute in Routes.tabs else Routes.tabs.any { currentRoute?.startsWith(it) == true }
    val showBottomBar = onTab && !contextualSelection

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

    val useLiquidBottomBar = showBottomBar && liquidStyle

    val tabChrome = remember { Routes.tabs.associateWith { TabChrome() } }
    val activeChrome = tabChrome[currentRoute]
    val focusTab = currentRoute == Routes.FOCUS
    val wantsCompact = if (focusTab) {
        val timer = FocusTimer.state.collectAsStateWithLifecycle()
        val compact by remember(timer) { derivedStateOf { timer.value.prefersCompactNavigation } }
        compact
    } else activeChrome?.compact == true
    SideEffect {
        tabChrome.forEach { (route, chrome) ->
            chrome.enabled = useLiquidBottomBar && currentRoute == route && route != Routes.FOCUS
            chrome.immersive = barMode == FloatingBarMode.IMMERSIVE
        }
    }
    var barTouched by remember { mutableStateOf(false) }
    var fabTouched by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    var settledProgress by remember { mutableStateOf(0f) }
    LaunchedEffect(wantsCompact, barTouched, fabTouched, useLiquidBottomBar, motion) {
        if (!barTouched && !fabTouched) {
            val target = if (useLiquidBottomBar && wantsCompact) 1f else 0f
            if (motion.reduced || !useLiquidBottomBar) progress.snapTo(target)
            else progress.animateTo(target, motion.glassLayout())
            settledProgress = target
        }
    }
    val safeBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomGap = LIQUID_GLASS_BOTTOM_BAR_GAP_DP.dp
    val fab = activeChrome?.fab
    fun liquidGeometry(value: Float): LiquidNavigationGeometry =
        LiquidNavigationGeometry(value.coerceIn(0f, 1f), safeBottom, bottomGap)
    // Keep the recorded list stable while the floating controls resize. Apply the
    // final padding once at rest, while the overlays follow the live geometry.
    val settled = liquidGeometry(settledProgress)
    val tabBottomBarInset = when {
        contextualSelection -> 0.dp
        liquidStyle -> settled.barTop
        else -> safeBottom + 80.dp
    }
    val bottomBarInset = if (showBottomBar) tabBottomBarInset else 0.dp
    fun selectTab(route: String, reselect: Boolean) {
        if (currentRoute == route) {
            if (reselect) activeChrome?.scrollToTop()
        } else {
            navController.navigate(route) {
                popUpTo(Routes.NOTES) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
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
                    val geometry = liquidGeometry(progress.value)
                    val layoutProgress = geometry.progress
                    BoxWithConstraints(
                        Modifier.fillMaxWidth().height(maxOf(geometry.barTop, if (fab != null) geometry.fabTop else 0.dp))
                            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                            .padding(start = 16.dp, end = 16.dp)
                    ) {
                        val reserve = 60.dp.coerceAtMost(maxWidth / 3)
                        val navWidth = maxWidth - reserve * layoutProgress
                        ExperimentalGlassJoin(backdrop, layoutProgress, fab != null) {
                            LiquidGlassBottomBar(
                                state = backdrop,
                                items = tabs.map { tab ->
                                    LiquidGlassBottomBarItem(tab.label, tab.icon, currentRoute == tab.route) {
                                        selectTab(tab.route, reselect = true)
                                    }
                                },
                                compactProgress = layoutProgress,
                                onTouch = { barTouched = it },
                                modifier = Modifier.align(if (fab != null) Alignment.BottomStart else Alignment.BottomCenter)
                                    .padding(bottom = safeBottom + bottomGap).width(navWidth)
                            )
                            if (fab != null) {
                                FrostedFab(
                                    state = backdrop,
                                    onClick = fab.action,
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = geometry.fabBottom),
                                    diameter = geometry.fabDiameter,
                                    onTouch = { fabTouched = it }
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = fab.label)
                                }
                            }
                        }
                    }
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
        CompositionLocalProvider(
            LocalBottomBarInset provides bottomBarInset,
            LocalShellFab provides liquidStyle,
            LocalShellFabClearance provides if (useLiquidBottomBar && fab != null)
                (settled.fabTop - settled.barTop).coerceAtLeast(0.dp) else 0.dp
        ) {
        Box(Modifier.fillMaxSize()) {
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
                    CompositionLocalProvider(
                        LocalTabChrome provides tabChrome.getValue(Routes.NOTES),
                        LocalBottomBarInset provides tabBottomBarInset
                    ) {
                        NoteListScreen(
                            noteRepository = container.notes,
                            settingsRepository = container.settings,
                            folderRepository = container.folders,
                            onConvert = { conversion = ConversionRequest(it) },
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
                            onOpenFolderManager = { navController.navigate(Routes.FOLDER_MANAGER) },
                            onSelectionModeChange = { contextualSelection = it }
                        )
                    }
                }

                composable(Routes.FOLDER_MANAGER) {
                    FolderManagerScreen(
                        repository = container.folders,
                        onBack = { navController.popBackStack() },
                        onSelectionModeChange = { contextualSelection = it }
                    )
                }

                composable(
                    // Navigation needs the placeholder in braces: {arg}. Writing the bare
                    // constant declares a literal value instead of an argument slot.
                    route = "${Routes.NOTE_EDITOR}?${Routes.ARG_NOTE_ID}={${Routes.ARG_NOTE_ID}}&${Routes.ARG_FOLDER_ID}={${Routes.ARG_FOLDER_ID}}&${Routes.ARG_BODY_OFFSET}={${Routes.ARG_BODY_OFFSET}}",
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
                        },
                        navArgument(Routes.ARG_BODY_OFFSET) {
                            type = NavType.IntType
                            defaultValue = -1
                        }
                    )
                ) { entry ->
                    val noteId = entry.arguments?.getString(Routes.ARG_NOTE_ID)
                    NoteEditorScreen(
                        onConvert = { id, clear ->
                            conversion = ConversionRequest(id) {
                                clear()
                                if (navController.currentBackStackEntry == entry) navController.popBackStack()
                            }
                        },
                        noteRepository = container.notes,
                        tagRepository = container.tags,
                        folderRepository = container.folders,
                        settingsRepository = container.settings,
                        noteId = noteId,
                        // Only a new memo takes this: the editor reads an existing memo's
                        // folder from its row.
                        initialFolderId = entry.arguments?.getString(Routes.ARG_FOLDER_ID),
                        searchBodyOffset = entry.arguments?.getInt(Routes.ARG_BODY_OFFSET)?.takeIf { it >= 0 },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.NOTE_SEARCH) {
                    SearchScreen(
                        noteRepository = container.notes,
                        todoRepository = container.todos,
                        tagRepository = container.tags,
                        settingsRepository = container.settings,
                        onOpenNote = { id, offset -> navController.navigate(Routes.noteEditor(id, bodyOffset = offset)) },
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
                        onCreateNote = { navController.navigate(Routes.privateEditor(null)) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    "${Routes.PRIVATE_EDITOR}?${Routes.ARG_NOTE_ID}={${Routes.ARG_NOTE_ID}}",
                    arguments = listOf(navArgument(Routes.ARG_NOTE_ID) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    })
                ) { entry ->
                    PrivateEditorScreen(
                        privateNotes = container.privateNotes,
                        folderRepository = container.folders,
                        settingsRepository = container.settings,
                        noteId = entry.arguments?.getString(Routes.ARG_NOTE_ID),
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
                    CompositionLocalProvider(
                        LocalTabChrome provides tabChrome.getValue(Routes.TODOS),
                        LocalBottomBarInset provides tabBottomBarInset
                    ) {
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
                    CompositionLocalProvider(
                        LocalTabChrome provides tabChrome.getValue(Routes.FOCUS),
                        LocalBottomBarInset provides tabBottomBarInset
                    ) {
                        FocusScreen(
                            todoRepository = container.todos,
                            focusRepository = container.focus,
                            settingsRepository = container.settings,
                            preselectedTodoId = pendingFocusTodoId,
                            onConsumePreselection = { pendingFocusTodoId = null },
                            onOpenHistory = { navController.navigate(Routes.FOCUS_HISTORY) }
                        )
                    }
                }

                composable(Routes.FOCUS_HISTORY) {
                    FocusHistoryScreen(container.focus, onBack = { navController.popBackStack() })
                }

                composable(Routes.STATS) {
                    CompositionLocalProvider(
                        LocalTabChrome provides tabChrome.getValue(Routes.STATS),
                        LocalBottomBarInset provides tabBottomBarInset
                    ) {
                        StatsScreen(
                            todoRepository = container.todos,
                            focusRepository = container.focus,
                            settingsRepository = container.settings
                        )
                    }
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
        val messages = if (conversionHost.currentSnackbarData != null) conversionHost else activeChrome?.messages
        messages?.let { host ->
            TabMessageOverlay(
                host, Modifier.align(Alignment.BottomCenter),
                bottomBarInset, safeBottom, useLiquidBottomBar, fab != null,
                geometry = { liquidGeometry(progress.value) }
            )
        }
        }
        }
    }
}
