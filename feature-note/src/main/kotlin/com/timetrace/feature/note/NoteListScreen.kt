package com.timetrace.feature.note

import androidx.activity.compose.BackHandler
import com.timetrace.core.ui.components.FloatingTopBar
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.text.style.TextOverflow
import com.timetrace.core.ui.components.FloatingCapsule
import com.timetrace.core.ui.components.rememberTopGlassBackdrop
import com.timetrace.core.ui.theme.KyantGlassRole
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import com.timetrace.core.ui.components.LocalShellFab
import com.timetrace.core.ui.components.LocalShellFabClearance
import com.timetrace.core.ui.components.RegisterTabFab
import com.timetrace.core.ui.components.tabScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import com.timetrace.core.ui.components.AccentAssistChip
import com.timetrace.core.ui.components.AccentTextButton
import com.timetrace.core.ui.components.accentTextFieldColors
import com.timetrace.core.ui.components.FloatingSelectedPill
import com.timetrace.core.ui.components.rememberAppHaptics
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.material3.ExperimentalMaterial3Api
import com.timetrace.core.ui.components.AccentFilterChip as FilterChip
import com.timetrace.core.ui.theme.LocalDynamicAccent
import com.timetrace.core.ui.theme.LocalThemeAccent
import com.timetrace.core.ui.theme.LocalVisualSpec
import com.timetrace.core.ui.theme.VisualStyle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import com.timetrace.core.ui.components.AppSnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.timetrace.core.data.sync.SyncStatusRepository
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.NoteSort
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.settings.NoteLayout
import com.timetrace.core.data.settings.NoteListTime
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.ui.components.AppAlertDialog
import com.timetrace.core.ui.components.ConfirmDialog
import com.timetrace.core.ui.components.EmptyState
import com.timetrace.core.ui.components.FrostedFab
import com.timetrace.core.ui.components.LocalLiquidGlassFab
import com.timetrace.core.ui.theme.FrostedTopChrome
import com.timetrace.core.ui.theme.LocalBottomBarInset
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.LocalVisualCapabilities
import com.timetrace.core.ui.theme.MotionDurations
import com.timetrace.core.ui.theme.barContainerColor
import com.timetrace.core.ui.theme.containerTopPadding
import com.timetrace.core.ui.theme.contentTopPadding
import com.timetrace.core.ui.theme.rememberBackdropState
import com.timetrace.core.ui.theme.rememberTopChrome
import com.timetrace.core.ui.util.rememberViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NoteListScreen(
    noteRepository: NoteRepository,
    settingsRepository: SettingsRepository,
    folderRepository: FolderRepository,
    onConvert: (String) -> Unit,
    /** 坚果云 backlog for the sync line in the top chrome; see SyncStatusRepository. */
    syncStatusRepository: SyncStatusRepository,
    /**
     * Manual sync, owned by the app shell because SyncRepository lives in feature-sync.
     * Returns the one-line report; the screen only has to put it in a snackbar.
     */
    onSyncNow: suspend () -> String,
    onOpenNote: (String) -> Unit,
    /** The folder chip currently selected, or null for 全部/未分类. */
    onCreateNote: (folderId: String?) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFolderManager: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onSelectionModeChange: (Boolean) -> Unit
) {
    val viewModel = rememberViewModel {
        NoteListViewModel(
            noteRepository,
            settingsRepository,
            folderRepository,
            syncStatusRepository
        )
    }
    val firstLineAsTitle by viewModel.firstLineAsTitle.collectAsStateWithLifecycle()
    val folderBarAutoCollapse by viewModel.folderBarAutoCollapse.collectAsStateWithLifecycle()
    val floatingBarMode by viewModel.floatingBarMode.collectAsStateWithLifecycle()
    val readOnlyNoteIds by viewModel.readOnlyNoteIds.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val layout by viewModel.layout.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val folderNames by viewModel.folderNames.collectAsStateWithLifecycle()
    val folderFilter by viewModel.filter.collectAsStateWithLifecycle()
    // The folder badge is for browsing 全部 / 未分类. Inside one folder every card would
    // repeat the same name, so it is hidden there; the editor still shows the folder.
    val showFolderBadge = folderFilter is FolderFilter.All || folderFilter is FolderFilter.Unfiled
    val listTime by viewModel.listTime.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val syncing by viewModel.syncing.collectAsStateWithLifecycle()
    val motion = LocalMotion.current
    // 液态玻璃 FAB needs the screen recording even on a flat tier: the button samples the
    // same layer the chrome would record, and on 简约 / Material 3 there is otherwise none.
    val liquidFab = LocalLiquidGlassFab.current && LocalVisualCapabilities.current.liquidGlass

    /** 设置 · 列表显示时间 picks which timestamp a card prints. */
    fun shownTime(note: Note): Long =
        if (listTime == NoteListTime.CREATED) note.createdAt else note.updatedAt

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedNoteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val selectionMode = selectedNoteIds.isNotEmpty()
    val selectedNotes = notes.filter { it.id in selectedNoteIds }
    var movingNote by remember { mutableStateOf<Note?>(null) }
    var movingSelection by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingDelete by remember { mutableStateOf<Note?>(null) }
    var confirmSelectionDelete by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Note?>(null) }
    var renameText by remember { mutableStateOf("") }
    var folderPrompt by remember { mutableStateOf<FolderPrompt?>(null) }
    var pendingFolderDelete by remember { mutableStateOf<Folder?>(null) }

    // The navigation bar floats over this list, so the list has to reserve room for it
    // or the last card would sit permanently behind the bar.
    val shellFab = LocalShellFab.current
    val createNote = { onCreateNote((folderFilter as? FolderFilter.In)?.folderId) }
    RegisterTabFab("新建笔记", visible = !selectionMode, action = createNote)
    val bottomInset = LocalBottomBarInset.current + LocalShellFabClearance.current
    val selectionBarReserve = if (selectionMode) {
        88.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    } else 0.dp

    // The list, recorded once per frame so everything floating over it can frost it. It
    // needs a recording of its own rather than the shell's: the shell's contains this
    // screen's chrome, and a layer cannot be sampled while it is being recorded.
    val screenBackdrop = rememberBackdropState()
    // Reuse the resting height on return from the editor, before the first layout pass.
    val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val liquidTopBar = LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS &&
        LocalVisualCapabilities.current.liquidGlass
    val chromeKey = statusBarInset.value to liquidTopBar
    val seedHeight = remember(chromeKey) {
        viewModel.cachedExpandedChromeHeight(chromeKey)?.dp ?: (statusBarInset + 112.dp)
    }
    val chrome = key(chromeKey) { rememberTopChrome(seedHeight = seedHeight) }
    var expandedChromeHeight by remember(chromeKey) { mutableStateOf(seedHeight) }

    BackHandler(enabled = selectionMode) { selectedNoteIds = emptySet() }
    LaunchedEffect(selectionMode) { onSelectionModeChange(selectionMode) }
    LaunchedEffect(notes) {
        val visibleIds = notes.mapTo(mutableSetOf()) { it.id }
        selectedNoteIds = selectedNoteIds intersect visibleIds
    }

    val haptics = rememberAppHaptics()

    // 隐私备忘录 entry: pull the list down while it is already at the top. The pull
    // translates the list from the first pixel and arms the privacy page on release once
    // the finger has travelled PrivacyPullArm. A nested-scroll connection is used rather
    // than a pointerInput on purpose — the gesture has to coexist with the list's own
    // scrolling, and only the residual (the part the list could not consume, which happens
    // exactly at an edge) should count. Hidden rather than shown as an icon so the lock
    // does not advertise that private memos exist.
    val density = LocalDensity.current
    val waterfallState = viewModel.waterfallState
    val listState = viewModel.listState
    val compactState = viewModel.compactState
    // The empty branch is a LazyColumn with no range: a zero-range scrollable is what
    // lets the pull gesture exist there at all (the old hint simply never fired on an
    // empty list).
    val emptyState = rememberLazyListState()

    val atTop: () -> Boolean = {
        if (notes.isEmpty()) {
            !emptyState.canScrollBackward
        } else when (layout) {
            NoteLayout.WATERFALL -> !waterfallState.canScrollBackward
            NoteLayout.LIST -> !listState.canScrollBackward
            NoteLayout.COMPACT -> !compactState.canScrollBackward
        }
    }
    val atBottom: () -> Boolean = {
        if (notes.isEmpty()) {
            !emptyState.canScrollForward
        } else when (layout) {
            NoteLayout.WATERFALL -> !waterfallState.canScrollForward
            NoteLayout.LIST -> !listState.canScrollForward
            NoteLayout.COMPACT -> !compactState.canScrollForward
        }
    }

    val trackScroll = tabScroll(atTop = {
        notes.isEmpty() || when (layout) {
            NoteLayout.WATERFALL -> waterfallState.firstVisibleItemIndex == 0 && waterfallState.firstVisibleItemScrollOffset == 0
            NoteLayout.LIST -> listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
            NoteLayout.COMPACT -> compactState.firstVisibleItemIndex == 0 && compactState.firstVisibleItemScrollOffset == 0
        }
    }) { animate ->
        if (notes.isNotEmpty()) when (layout) {
            NoteLayout.WATERFALL -> if (animate) waterfallState.animateScrollToItem(0) else waterfallState.scrollToItem(0)
            NoteLayout.LIST -> if (animate) listState.animateScrollToItem(0) else listState.scrollToItem(0)
            NoteLayout.COMPACT -> if (animate) compactState.animateScrollToItem(0) else compactState.scrollToItem(0)
        }
    }

    val pull = rememberPrivacyPull(
        // Without 坚果云 there is no drawer to open, so the finger travel goes straight
        // into the list and the privacy hint.
        enabled = syncStatus.configured && !selectionMode,
        atTop = atTop,
        atBottom = atBottom,
        onTrigger = onOpenPrivacy
    )
    // Height of the sync drawer inside the chrome. It is also what the list's top inset
    // accounts for through the measured chrome height, so the first card is pushed down
    // exactly once (padding) while the band translates the rest.
    val shelfHeight = with(density) { pull.shelfOffset.coerceAtLeast(0f).toDp() }
    // The gap the band opens. Clamped at zero: the bottom band pulls the list up, and a
    // Modifier.height must never be negative.
    val stretchHeight = with(density) { pull.stretchOffset.coerceAtLeast(0f).toDp() }

    val isAtTop by remember(notes.isEmpty(), layout) { derivedStateOf { atTop() } }
    val canCollapse = liquidTopBar && folderBarAutoCollapse && !selectionMode &&
        notes.isNotEmpty() && shelfHeight == 0.dp
    val folderBar = remember(canCollapse, floatingBarMode, layout, statusBarInset) {
        FolderBarCollapse(canCollapse, floatingBarMode)
    }
    LaunchedEffect(folderBar, isAtTop) {
        if (isAtTop) folderBar.expand()
    }
    val foldersCompact = folderBar.compact
    val collapseTarget = if (liquidTopBar && foldersCompact &&
        !(syncStatus.configured && shelfHeight > 0.dp)
    ) 1f else 0f
    val collapseProgress by animateFloatAsState(
        targetValue = collapseTarget,
        animationSpec = if (motion.reduced) snap() else motion.glassLayout(),
        label = "folderBarMorph"
    )
    val wantTopSyncPill = syncStatus.configured && (syncStatus.unsynced > 0 || syncing) && shelfHeight == 0.dp
    val syncPillPresence by animateFloatAsState(
        targetValue = if (wantTopSyncPill) 1f else 0f,
        animationSpec = if (motion.reduced) snap() else motion.glassLayout(),
        label = "topSyncPillPresence"
    )
    // Clamp spring overshoot for drawing only. Cache the resting height without the drawer.
    val morph = if (liquidTopBar) collapseProgress.coerceIn(0f, 1f) else 0f
    val fullyExpanded = !foldersCompact && collapseProgress == 0f && shelfHeight == 0.dp
    LaunchedEffect(chrome.height, fullyExpanded, chromeKey, selectionMode) {
        if (fullyExpanded) {
            expandedChromeHeight = chrome.height
            if (!selectionMode) viewModel.rememberExpandedChromeHeight(chromeKey, chrome.height.value)
        }
    }
    val folderBarScroll = remember(folderBar, density) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                if (source == NestedScrollSource.UserInput && !atTop()) {
                    folderBar.scrollBy(consumed.y / density.density)
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    val contentInset = chrome.containerTopPadding
    val listTopPadding = (if (liquidTopBar) maxOf(expandedChromeHeight, chrome.height) else chrome.contentTopPadding) + 12.dp
    val currentFolderLabel = when (val f = folderFilter) {
        FolderFilter.All -> "全部"
        FolderFilter.Unfiled -> "未分类"
        is FolderFilter.In -> folderNames[f.folderId] ?: "文件夹"
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }


    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (!shellFab && !selectionMode) FrostedFab(
                state = screenBackdrop,
                // Creating a memo while a folder chip is selected files it there. The
                // previous callback dropped the filter and the memo always landed in
                // 未分类, which made a folder look like a viewing mode rather than a home.
                onClick = createNote,
                modifier = Modifier.padding(bottom = bottomInset)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "新建笔记")
            }
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { insets ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .nestedScroll(folderBarScroll)
                .nestedScroll(pull.connection)
        ) {
            // Everything that scrolls is recorded inside FrostedTopChrome, and the chrome
            // that samples it — the bar, and the FAB that floats above this Box — is a
            // later sibling of it.
            FrostedTopChrome(
                state = chrome,
                backdrop = screenBackdrop,
                forceRecording = liquidFab,
                bar = {
                    FloatingTopBar(
                        title = { Text("备忘录") },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = chrome.barContainerColor()
                        ),
                        middleContent = if (liquidTopBar && !selectionMode) ({
                            BoxWithConstraints(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val fits = maxWidth >= 56.dp
                                val syncVisibility = (syncPillPresence *
                                    (1f - morph / 0.35f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
                                if (fits && syncVisibility > 0.01f) {
                                    SyncCompactTopPill(
                                        status = syncStatus,
                                        syncing = syncing,
                                        expandedText = maxWidth >= 112.dp,
                                        onSync = {
                                            if (syncVisibility > 0.5f) {
                                                haptics.tick()
                                                viewModel.syncNow(onSyncNow)
                                            }
                                        },
                                        modifier = if (syncVisibility < 0.999f) Modifier.graphicsLayer {
                                            alpha = syncVisibility
                                            scaleX = lerp(0.86f, 1f, syncVisibility)
                                            scaleY = lerp(0.86f, 1f, syncVisibility)
                                        } else Modifier
                                    )
                                }
                                if (fits && morph > 0.01f) {
                                    val pillProgress = ((morph - 0.32f) / 0.68f).coerceIn(0f, 1f)
                                    val canExpand = morph > 0.5f
                                    val barBackdrop = rememberTopGlassBackdrop()
                                    FloatingCapsule(
                                        modifier = if (morph < 0.999f) Modifier.graphicsLayer {
                                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                                            scaleX = lerp(1.32f, 1f, pillProgress)
                                            scaleY = lerp(0.86f, 1f, pillProgress)
                                            translationY = 26.dp.toPx() * (1f - pillProgress)
                                            alpha = pillProgress
                                        } else Modifier,
                                        liveBackdrop = barBackdrop,
                                        role = KyantGlassRole.FLOATING_BUTTON,
                                        interactive = canExpand,
                                        draggable = false
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .clip(CircleShape)
                                                .clickable(enabled = canExpand, onClickLabel = "展开文件夹栏") {
                                                    haptics.tick()
                                                    folderBar.expand()
                                                }
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = currentFolderLabel,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = LocalThemeAccent.current,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Icon(
                                                imageVector = Icons.Outlined.ExpandMore,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = LocalThemeAccent.current
                                            )
                                        }
                                    }
                                }
                            }
                        }) else null,
                        actions = {
                            if (selectionMode) {
                                Text(
                                    "已选 ${selectedNoteIds.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(start = 16.dp, end = 4.dp)
                                )
                                if (selectedNoteIds.size == 1) selectedNotes.singleOrNull()?.let { note ->
                                    NoteOverflowMenu(
                                        description = "更多便签操作",
                                        items = listOf(
                                            NoteMenuItem(if (note.isPinned) "取消置顶" else "置顶", Icons.Outlined.PushPin) {
                                                viewModel.togglePin(note.id)
                                                selectedNoteIds = emptySet()
                                            },
                                            NoteMenuItem("设为私密", Icons.Outlined.Lock) {
                                                onConvert(note.id)
                                                selectedNoteIds = emptySet()
                                            },
                                            NoteMenuItem(
                                                if (note.isArchived) "取消归档" else "归档",
                                                if (note.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive
                                            ) {
                                                viewModel.setArchived(note.id, !note.isArchived)
                                                selectedNoteIds = emptySet()
                                            },
                                            NoteMenuItem("移动到文件夹", Icons.Outlined.Folder) {
                                                movingNote = note
                                                selectedNoteIds = emptySet()
                                            },
                                            NoteMenuItem("移入回收站", Icons.Outlined.Delete, destructive = true) {
                                                pendingDelete = note
                                                selectedNoteIds = emptySet()
                                            }
                                        )
                                    )
                                }
                                IconButton(onClick = { selectedNoteIds = emptySet() }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "退出多选")
                                }
                            } else {
                            IconButton(onClick = onOpenSearch) {
                                Icon(Icons.Outlined.Search, contentDescription = "搜索")
                            }
                            IconButton(onClick = onOpenFolderManager) {
                                Icon(Icons.Outlined.FolderOpen, contentDescription = "文件夹")
                            }
                            // 隐私备忘录 has no icon any more: it is entered by pulling the
                            // list down a little (see the nested-scroll connection below).
                            // Keeping a visible lock would advertise that private memos exist
                            // to anyone glancing at the screen.
                            IconButton(onClick = onOpenSettings) {
                                Box {
                                    Icon(Icons.Outlined.Settings, contentDescription = "设置")
                                    if (liquidTopBar && syncStatus.configured && syncStatus.unsynced > 0) {
                                        Box(
                                            Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 2.dp, y = (-2).dp)
                                                .size(6.dp)
                                                .background(LocalDynamicAccent.current ?: LocalThemeAccent.current, CircleShape)
                                        )
                                    }
                                }
                            }
                            }
                        }
                    )
                    // Keep the glass drawer outside the folder capsule so its shape stays fixed.
                    if (liquidTopBar && syncStatus.configured && shelfHeight > 0.dp) {
                        val drawerProgress = (shelfHeight / SyncStatusRowHeight).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(shelfHeight)
                                .clipToBounds(),
                            contentAlignment = Alignment.Center
                        ) {
                            SyncStatusGlassPill(
                                status = syncStatus,
                                syncing = syncing,
                                onSync = {
                                    haptics.tick()
                                    viewModel.syncNow(onSyncNow)
                                },
                                modifier = Modifier.graphicsLayer {
                                    alpha = drawerProgress
                                    scaleX = lerp(0.90f, 1f, drawerProgress)
                                    scaleY = lerp(0.90f, 1f, drawerProgress)
                                }
                            )
                        }
                    }
                    FolderBarMorph(liquidTopBar, morph) {
                        com.timetrace.core.ui.components.FloatingBarGroup {
                            if (!liquidTopBar && syncStatus.configured && shelfHeight > 0.dp) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(shelfHeight)
                                        .clipToBounds()
                                ) {
                                    SyncStatusRow(
                                        status = syncStatus,
                                        syncing = syncing,
                                        onSync = { viewModel.syncNow(onSyncNow) },
                                        // The drawer Box is shorter than the row while it opens.
                                        // Keep the row at its real height and let the Box clip it,
                                        // so the text is revealed from the top instead of being
                                        // squashed into a fraction of its height.
                                        modifier = Modifier.requiredHeight(SyncStatusRowHeight)
                                    )
                                }
                            }
                            FolderChipRow(
                                folders = folders,
                                filter = folderFilter,
                                onSelect = viewModel::setFolderFilter,
                                onCreate = { folderPrompt = FolderPrompt.Create }
                            )
                        }
                    }
                }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // Flat mode has to clip at the chrome bottom: the chip row has no
                        // surface of its own, so a bottom pull would otherwise drag a card
                        // up through it. Frosted mode's inset is 0 and cards still slide
                        // under the glass.
                        .padding(top = contentInset)
                        .clipToBounds()
                ) {
                Crossfade(
                    targetState = notes.isEmpty(),
                    animationSpec = motion.tween(MotionDurations.BASE),
                    // The rubber band translates the whole list, empty state included; the
                    // lock hint is a sibling drawn in the gap this opens.
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { translationY = pull.stretchOffset },
                    label = "notesBody"
                ) { empty ->
                    if (empty) {
                        // A zero-range scrollable: without it an empty list has nothing to
                        // consume the gesture and the pull-down entry can never fire.
                        LazyColumn(
                            state = emptyState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = listTopPadding,
                                bottom = 12.dp + bottomInset
                            )
                        ) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillParentMaxHeight(0.85f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    EmptyState(
                                        icon = Icons.Outlined.Edit,
                                        title = "还没有备忘",
                                        subtitle = "点右下角「+」记下第一件事"
                                    )
                                }
                            }
                        }
                    } else {
                        NoteCollection(
                            notes = notes,
                            layout = layout,
                            contentPadding = PaddingValues(
                                top = listTopPadding,
                                bottom = 12.dp + bottomInset + selectionBarReserve
                            ),
                            firstLineAsTitle = firstLineAsTitle,
                            folderNameFor = { note ->
                                if (showFolderBadge) note.folderId?.let { folderNames[it] } else null
                            },
                            timeFor = ::shownTime,
                            selectedIds = selectedNoteIds,
                            waterfallState = waterfallState,
                            listState = listState,
                            compactState = compactState,
                            listModifier = trackScroll,
                            onClick = { note ->
                                if (selectionMode) selectedNoteIds = selectedNoteIds.toggle(note.id)
                                else onOpenNote(note.id)
                            },
                            onLongClick = { selectedNoteIds = selectedNoteIds + it.id }
                        )
                    }
                }
                }
            }
            // The privacy hint lives in the gap the rubber band opens — the only thing on
            // this page that hints at the private section, and only while releasing would
            // actually enter. There is no "keep pulling" state: the hint is the release
            // confirmation.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = chrome.height + 12.dp)
                    .fillMaxWidth()
                    .height(stretchHeight)
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                if (pull.armed) {
                    PrivacyPullHint(stretchPx = pull.stretchOffset)
                }
            }
            if (selectionMode) {
                val shouldPin = !selectedNotes.all { it.isPinned }
                SelectionActionBar(
                    backdrop = screenBackdrop,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    actions = listOf(
                        SelectionAction(if (shouldPin) "置顶" else "取消置顶", Icons.Outlined.PushPin) {
                            viewModel.setPinned(selectedNoteIds, shouldPin)
                            selectedNoteIds = emptySet()
                        },
                        SelectionAction("移动", Icons.Outlined.Folder) {
                            movingSelection = selectedNoteIds
                        },
                        SelectionAction("重命名", Icons.Outlined.Edit, enabled = selectedNotes.singleOrNull()?.let { note ->
                            readOnlyNoteIds?.let { note.id !in it } == true
                        } == true) {
                            renameTarget = selectedNotes.singleOrNull()
                            renameText = renameTarget?.title.orEmpty()
                        },
                        SelectionAction("删除", Icons.Outlined.Delete, destructive = true) { confirmSelectionDelete = true }
                    )
                )
            }
        }
    }

    if (confirmSelectionDelete) {
        ConfirmDialog(
            title = "移入回收站",
            message = "确定将所选的 ${selectedNotes.size} 条便签移入回收站吗？可以稍后恢复。",
            confirmLabel = "移入回收站",
            onConfirm = {
                viewModel.moveToTrash(selectedNoteIds)
                selectedNoteIds = emptySet()
                confirmSelectionDelete = false
            },
            onDismiss = { confirmSelectionDelete = false }
        )
    }

    renameTarget?.let { note ->
        AppAlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("重命名便签") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("便签名称") },
                    colors = accentTextFieldColors()
                )
            },
            confirmButton = {
                AccentTextButton(onClick = {
                    viewModel.renameNote(note.id, renameText)
                    renameTarget = null
                    selectedNoteIds = emptySet()
                }, enabled = renameText.isNotBlank()) { Text("保存") }
            },
            dismissButton = { AccentTextButton(onClick = { renameTarget = null }) { Text("取消") } }
        )
    }

    pendingDelete?.let { note ->
        ConfirmDialog(
            title = "移入回收站",
            message = "「${note.displayTitle}」将被移到回收站，可以稍后恢复。",
            confirmLabel = "移入回收站",
            onConfirm = {
                viewModel.moveToTrash(note.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    movingNote?.let { note ->
        FolderPickerDialog(
            folders = folders,
            currentFolderId = note.folderId,
            onPick = { folderId ->
                viewModel.setFolder(note.id, folderId)
                movingNote = null
            },
            onDismiss = { movingNote = null }
        )
    }

    if (movingSelection.isNotEmpty()) {
        val currentFolder = selectedNotes.map { it.folderId }.distinct().singleOrNull()
        FolderPickerDialog(
            folders = folders,
            currentFolderId = currentFolder,
            onPick = { folderId ->
                viewModel.setFolder(movingSelection, folderId)
                movingSelection = emptySet()
                selectedNoteIds = emptySet()
            },
            onDismiss = { movingSelection = emptySet() }
        )
    }

    when (val prompt = folderPrompt) {
        null -> Unit
        FolderPrompt.Create -> FolderNameDialog(
            title = "新建文件夹",
            initial = "",
            onDismiss = { folderPrompt = null },
            onConfirm = { viewModel.createFolder(it) }
        )
        is FolderPrompt.Rename -> FolderNameDialog(
            title = "重命名文件夹",
            initial = prompt.name,
            onDismiss = { folderPrompt = null },
            onConfirm = { viewModel.renameFolder(prompt.id, it) }
        )
    }

    pendingFolderDelete?.let { folder ->
        ConfirmDialog(
            title = "删除文件夹",
            message = "「" + folder.name + "」将被删除，里面的备忘会回到未分类，不会丢失。",
            confirmLabel = "删除",
            onConfirm = {
                viewModel.deleteFolder(folder.id)
                pendingFolderDelete = null
            },
            onDismiss = { pendingFolderDelete = null }
        )
    }
}

@Composable
private fun FolderBarMorph(liquid: Boolean, progress: Float, content: @Composable () -> Unit) {
    if (!liquid) {
        content()
        return
    }
    // Remove the chip hit targets when compact. Keep the same Box during expansion
    // so adding the transform never recreates the row or resets its scroll position.
    if (progress >= 0.99f) return
    Box(
        modifier = if (progress > 0.001f) Modifier.graphicsLayer {
            transformOrigin = TransformOrigin(0.5f, 0f)
            scaleX = lerp(1f, 0.34f, progress)
            scaleY = lerp(1f, 0.76f, progress)
            translationY = -54.dp.toPx() * progress
            alpha = (1f - (progress - 0.32f) / 0.48f).coerceIn(0f, 1f)
        } else Modifier
    ) { content() }
}

private fun Set<String>.toggle(id: String): Set<String> =
    if (id in this) this - id else this + id

/** Folder chips are for filtering; management lives on its own page. */
@Composable
private fun FolderChipRow(
    folders: List<Folder>,
    filter: FolderFilter,
    onSelect: (FolderFilter) -> Unit,
    onCreate: () -> Unit
) {
    val liquid = LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS
    val scrollState = rememberScrollState()
    if (!liquid) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(selected = filter == FolderFilter.All, onClick = { onSelect(FolderFilter.All) }, label = { Text("全部") })
                FilterChip(selected = filter == FolderFilter.Unfiled, onClick = { onSelect(FolderFilter.Unfiled) }, label = { Text("未分类") })
                folders.forEach { folder ->
                    FilterChip(
                        selected = filter == FolderFilter.In(folder.id),
                        onClick = { onSelect(FolderFilter.In(folder.id)) },
                        label = { Text(folder.name) }
                    )
                }
                AccentAssistChip(
                    onClick = onCreate,
                    label = { Text("新建") },
                    leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) }
                )
            }
        }
        return
    }

    val motion = LocalMotion.current
    val density = LocalDensity.current
    val haptics = rememberAppHaptics()
    val tabBounds = remember { mutableStateMapOf<FolderFilter, Pair<Float, Float>>() }
    val animX = remember { Animatable(0f) }
    val animW = remember { Animatable(0f) }
    var initialized by remember { mutableStateOf(false) }
    var rowStartPadPx by remember { mutableStateOf(0f) }
    val target = tabBounds[filter]
    LaunchedEffect(target, motion.reduced) {
        val bounds = target ?: return@LaunchedEffect
        val destX = bounds.first + rowStartPadPx
        val destW = bounds.second
        if (!initialized || motion.reduced) {
            animX.snapTo(destX)
            animW.snapTo(destW)
            initialized = true
        } else {
            val spec = motion.glassSelection(pressed = false, speed = 0.25f)
            kotlinx.coroutines.coroutineScope {
                launch { animX.animateTo(destX, spec) }
                launch { animW.animateTo(destW, spec) }
            }
        }
    }
    LaunchedEffect(filter, target) {
        val bounds = target ?: return@LaunchedEffect
        val left = (bounds.first + rowStartPadPx).roundToInt()
        val right = left + bounds.second.roundToInt()
        val margin = with(density) { 24.dp.roundToPx() }
        val viewStart = scrollState.value
        val viewEnd = viewStart + scrollState.viewportSize
        if (scrollState.viewportSize > 0) {
            val desired = when {
                left - margin < viewStart -> (left - margin).coerceAtLeast(0)
                right + margin > viewEnd -> (right + margin - scrollState.viewportSize).coerceAtLeast(0)
                else -> null
            }
            if (desired != null) scrollState.animateScrollTo(desired)
        }
    }

    val entries = remember(folders) {
        buildList {
            add(FolderFilter.All to "全部")
            add(FolderFilter.Unfiled to "未分类")
            folders.forEach { add(FolderFilter.In(it.id) to it.name) }
        }
    }
    val edgePadPx = with(density) { 8.dp.toPx() }
    rowStartPadPx = edgePadPx

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
    ) {
        if (initialized && animW.value > 1f) {
            FloatingSelectedPill(
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset(animX.value.roundToInt(), 0) }
                    .width(with(density) { animW.value.toDp() })
                    .height(32.dp)
            ) {}
        }
        Row(
            modifier = Modifier
                // 32dp pill inside 48dp touch height leaves 8dp top/bottom; paired with 8dp left/right
                // padding, the inner 16dp pill radius is strictly concentric with FloatingBarGroup's 24dp radius.
                .padding(horizontal = 8.dp, vertical = 0.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            entries.forEach { (itemFilter, labelText) ->
                val selected = filter == itemFilter
                val textColor = if (selected) LocalThemeAccent.current else MaterialTheme.colorScheme.onSurfaceVariant
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .onGloballyPositioned { coords ->
                            tabBounds[itemFilter] = coords.positionInParent().x to coords.size.width.toFloat()
                        }
                        .selectable(
                            selected = selected,
                            interactionSource = null,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (!selected) haptics.tick()
                                onSelect(itemFilter)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .defaultMinSize(minWidth = 48.dp)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalContentColor provides textColor) {
                            ProvideTextStyle(MaterialTheme.typography.labelLarge) { Text(labelText) }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        role = Role.Button,
                        onClick = onCreate
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(CircleShape)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "新建",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** 新建 or 重命名 a folder. */
private sealed interface FolderPrompt {
    data object Create : FolderPrompt
    data class Rename(val id: String, val name: String) : FolderPrompt
}

@Composable
fun FolderNameDialog(
    title: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember(initial) { mutableStateOf(initial) }
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text("文件夹名") },
                colors = accentTextFieldColors(),
                singleLine = true
            )
        },
        confirmButton = {
            AccentTextButton(onClick = { onConfirm(value); onDismiss() }) { Text("保存") }
        },
        dismissButton = { AccentTextButton(onClick = onDismiss) { Text("取消") } }
    )
}

/** Small heading inside the sort / layout dropdown. */
@Composable
private fun MenuLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

/** A tick against the option currently in force, nothing against the rest. */
private fun checkIf(selected: Boolean): (@Composable () -> Unit)? {
    if (!selected) return null
    val mark: @Composable () -> Unit = { Icon(Icons.Outlined.Check, contentDescription = null) }
    return mark
}

private fun layoutLabel(layout: NoteLayout): String = when (layout) {
    NoteLayout.WATERFALL -> "瀑布流"
    NoteLayout.LIST -> "列表"
    NoteLayout.COMPACT -> "紧凑列表"
}

private fun sortLabel(sort: NoteSort): String = when (sort) {
    NoteSort.UPDATED_DESC -> "按更新时间"
    NoteSort.CREATED_DESC -> "按创建时间"
    NoteSort.TITLE_ASC -> "按标题"
}
