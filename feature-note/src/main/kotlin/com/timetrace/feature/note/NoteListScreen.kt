package com.timetrace.feature.note

import androidx.activity.compose.BackHandler
import com.timetrace.core.ui.components.FloatingTopBar
import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.Role
import com.timetrace.core.ui.theme.LocalThemeAccent
import com.timetrace.core.ui.theme.LocalVisualSpec
import com.timetrace.core.ui.theme.VisualStyle
import com.timetrace.core.ui.components.AccentAssistChip
import com.timetrace.core.ui.components.FloatingSelectedPill
import androidx.compose.material3.ExperimentalMaterial3Api
import com.timetrace.core.ui.components.AccentFilterChip as FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import com.timetrace.core.ui.components.AppSnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import com.timetrace.core.data.sync.SyncStatusRepository
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.NoteSort
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.settings.NoteLayout
import com.timetrace.core.data.settings.NoteListTime
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.repository.FolderRepository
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
    val notePreferences by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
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
    // Seeded with the height the chrome is designed around — status bar + 64dp app bar +
    // 48dp chip row. The sync drawer is collapsed to zero height at rest, so it is not in
    // the seed; when it opens, the measurement grows the chrome and the list follows.
    val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val chrome = rememberTopChrome(seedHeight = statusBarInset + 112.dp)

    BackHandler(enabled = selectionMode) { selectedNoteIds = emptySet() }
    LaunchedEffect(selectionMode) { onSelectionModeChange(selectionMode) }
    LaunchedEffect(notes) {
        val visibleIds = notes.mapTo(mutableSetOf()) { it.id }
        selectedNoteIds = selectedNoteIds intersect visibleIds
    }

    // Where the scrolling content starts. Frosted, the chrome is translucent and the
    // content owns the inset, so cards slide under the glass — that is the whole effect.
    // Flat, the chrome is opaque and the chip row has no surface of its own, so content
    // must start *below* it and be clipped there: otherwise a bottom rubber-band pull
    // would drag a card up through the chips. The Box below applies that clip; the lists
    // no longer pad themselves, so there is exactly one inset.
    val contentInset = chrome.containerTopPadding
    val listTopPadding = chrome.contentTopPadding + 12.dp

    // 隐私备忘录 entry: pull the list down while it is already at the top. The pull
    // translates the list from the first pixel and arms the privacy page on release once
    // the finger has travelled PrivacyPullArm. A nested-scroll connection is used rather
    // than a pointerInput on purpose — the gesture has to coexist with the list's own
    // scrolling, and only the residual (the part the list could not consume, which happens
    // exactly at an edge) should count. Hidden rather than shown as an icon so the lock
    // does not advertise that private memos exist.
    val density = LocalDensity.current
    val waterfallState = rememberLazyStaggeredGridState()
    val listState = rememberLazyListState()
    val compactState = rememberLazyListState()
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
                                Icon(Icons.Outlined.Settings, contentDescription = "设置")
                            }
                            }
                        }
                    )
                    // The sync drawer: collapsed to zero height until the list is pulled
                    // past the top. It sits inside the chrome above the folder chips, so
                    // opening it pushes the chips (and the list inset) down instead of
                    // covering them. Compose the row only while it is open so a collapsed
                    // drawer has no clickable or semantic node.
                    com.timetrace.core.ui.components.FloatingBarGroup {
                        if (syncStatus.configured && shelfHeight > 0.dp) {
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
                        when (layout) {
                            NoteLayout.WATERFALL -> LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(2),
                                state = waterfallState,
                                modifier = Modifier.fillMaxSize().then(trackScroll),
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    // The first card starts below the chrome; every card after it
                                    // scrolls under the frost.
                                    top = listTopPadding,
                                    end = 12.dp,
                                    bottom = 12.dp + bottomInset + selectionBarReserve
                                ),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalItemSpacing = 10.dp
                            ) {
                                items(notes, key = { it.id }) { note ->
                                    NoteCard(
                                        // Pinning a memo moves it to the top of the list, and
                                        // deleting one closes the gap: both used to be a jump
                                        // cut. Placement is the spring; appearing and leaving
                                        // are fades, because a card that grows in from nothing
                                        // draws more attention than the edit deserves.
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = motion.tween(MotionDurations.BASE),
                                            placementSpec = motion.itemPlacement,
                                            fadeOutSpec = motion.tween(MotionDurations.FAST)
                                        ),
                                        note = note,
                                        firstLineAsTitle = notePreferences?.firstLineAsTitle == true,
                                        folderName = if (showFolderBadge) {
                                            note.folderId?.let { folderNames[it] }
                                        } else {
                                            null
                                        },
                                        time = shownTime(note),
                                        selected = note.id in selectedNoteIds,
                                        onClick = {
                                            if (selectionMode) selectedNoteIds = selectedNoteIds.toggle(note.id)
                                            else onOpenNote(note.id)
                                        },
                                        onLongClick = { selectedNoteIds = selectedNoteIds + note.id }
                                    )
                                }
                            }

                            NoteLayout.LIST -> LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize().then(trackScroll),
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    top = listTopPadding,
                                    end = 12.dp,
                                    bottom = 12.dp + bottomInset + selectionBarReserve
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(notes, key = { it.id }) { note ->
                                    NoteCard(
                                        // Pinning a memo moves it to the top of the list, and
                                        // deleting one closes the gap: both used to be a jump
                                        // cut. Placement is the spring; appearing and leaving
                                        // are fades, because a card that grows in from nothing
                                        // draws more attention than the edit deserves.
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = motion.tween(MotionDurations.BASE),
                                            placementSpec = motion.itemPlacement,
                                            fadeOutSpec = motion.tween(MotionDurations.FAST)
                                        ),
                                        note = note,
                                        firstLineAsTitle = notePreferences?.firstLineAsTitle == true,
                                        folderName = if (showFolderBadge) {
                                            note.folderId?.let { folderNames[it] }
                                        } else {
                                            null
                                        },
                                        time = shownTime(note),
                                        selected = note.id in selectedNoteIds,
                                        onClick = {
                                            if (selectionMode) selectedNoteIds = selectedNoteIds.toggle(note.id)
                                            else onOpenNote(note.id)
                                        },
                                        onLongClick = { selectedNoteIds = selectedNoteIds + note.id }
                                    )
                                }
                            }

                            NoteLayout.COMPACT -> LazyColumn(
                                state = compactState,
                                modifier = Modifier.fillMaxSize().then(trackScroll),
                                contentPadding = PaddingValues(
                                    top = listTopPadding,
                                    bottom = 12.dp + bottomInset + selectionBarReserve
                                )
                            ) {
                                items(notes, key = { it.id }) { note ->
                                    NoteCompactRow(
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = motion.tween(MotionDurations.BASE),
                                            placementSpec = motion.itemPlacement,
                                            fadeOutSpec = motion.tween(MotionDurations.FAST)
                                        ),
                                        note = note,
                                        folderName = if (showFolderBadge) {
                                            note.folderId?.let { folderNames[it] }
                                        } else {
                                            null
                                        },
                                        time = shownTime(note),
                                        selected = note.id in selectedNoteIds,
                                        onClick = {
                                            if (selectionMode) selectedNoteIds = selectedNoteIds.toggle(note.id)
                                            else onOpenNote(note.id)
                                        },
                                        onLongClick = { selectedNoteIds = selectedNoteIds + note.id }
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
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
                            notePreferences?.let { note.id !in it.readOnlyNoteIds } == true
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
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("重命名便签") },
            text = {
                OutlinedTextField(value = renameText, onValueChange = { renameText = it }, singleLine = true, label = { Text("便签名称") })
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameNote(note.id, renameText)
                    renameTarget = null
                    selectedNoteIds = emptySet()
                }, enabled = renameText.isNotBlank()) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("取消") } }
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
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                // In Liquid Glass, FilterChip's 32dp pill already carries 8dp interactive padding
                // top and bottom (48dp total). Using horizontal = 8dp, vertical = 0dp creates an
                // exact 8dp uniform margin around the 16dp-radius chip, making it concentric with
                // FloatingBarGroup's 24dp outer capsule radius (16dp + 8dp = 24dp).
                .padding(horizontal = if (liquid) 8.dp else 12.dp, vertical = if (liquid) 0.dp else 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FolderFilterChip(
                selected = filter == FolderFilter.All,
                onClick = { onSelect(FolderFilter.All) },
                label = { Text("全部") }
            )
            FolderFilterChip(
                selected = filter == FolderFilter.Unfiled,
                onClick = { onSelect(FolderFilter.Unfiled) },
                label = { Text("未分类") }
            )
            folders.forEach { folder ->
                FolderFilterChip(
                    selected = filter == FolderFilter.In(folder.id),
                    onClick = { onSelect(FolderFilter.In(folder.id)) },
                    label = { Text(folder.name) }
                )
            }
            if (liquid) {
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
            } else {
                AccentAssistChip(
                    onClick = onCreate,
                    label = { Text("新建") },
                    leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) }
                )
            }
        }

    }
}

@Composable
private fun FolderFilterChip(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit) {
    if (LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS) {
        val textColor = if (selected) LocalThemeAccent.current else MaterialTheme.colorScheme.onSurfaceVariant
        Box(
            modifier = Modifier
                .height(48.dp)
                .selectable(
                    selected = selected,
                    interactionSource = null,
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            val pillContent: @Composable () -> Unit = {
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .defaultMinSize(minWidth = 48.dp)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalContentColor provides textColor) {
                        ProvideTextStyle(MaterialTheme.typography.labelLarge, label)
                    }
                }
            }
            if (selected) {
                FloatingSelectedPill(shape = CircleShape) { pillContent() }
            } else {
                pillContent()
            }
        }
    } else {
        FilterChip(selected = selected, onClick = onClick, label = label)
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text("文件夹名") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value); onDismiss() }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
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
