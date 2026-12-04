package com.timetrace.feature.note

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import com.timetrace.core.ui.components.AppSnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.NoteSort
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.repository.PrivateNoteRepository
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.security.VaultRepository
import com.timetrace.core.data.settings.NoteLayout
import com.timetrace.core.data.settings.NoteListTime
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.ui.components.ConfirmDialog
import com.timetrace.core.ui.components.EmptyState
import com.timetrace.core.ui.components.FrostedFab
import com.timetrace.core.ui.theme.FrostedTopChrome
import com.timetrace.core.ui.theme.LocalBottomBarInset
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.MotionDurations
import com.timetrace.core.ui.theme.barContainerColor
import com.timetrace.core.ui.theme.containerTopPadding
import com.timetrace.core.ui.theme.contentTopPadding
import com.timetrace.core.ui.theme.rememberBackdropState
import com.timetrace.core.ui.theme.rememberTopChrome
import com.timetrace.core.ui.util.rememberViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NoteListScreen(
    noteRepository: NoteRepository,
    todoRepository: TodoRepository,
    settingsRepository: SettingsRepository,
    folderRepository: FolderRepository,
    /** 隐私备忘录 vault state; a memo can only be made private while it is unlocked. */
    vault: VaultRepository,
    privateNoteRepository: PrivateNoteRepository,
    onOpenNote: (String) -> Unit,
    /** The folder chip currently selected, or null for 全部/未分类. */
    onCreateNote: (folderId: String?) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    val viewModel = rememberViewModel {
        NoteListViewModel(
            noteRepository,
            settingsRepository,
            folderRepository,
            privateNoteRepository,
            vault
        )
    }
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val layout by viewModel.layout.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val folderNames by viewModel.folderNames.collectAsStateWithLifecycle()
    val folderFilter by viewModel.filter.collectAsStateWithLifecycle()
    val listTime by viewModel.listTime.collectAsStateWithLifecycle()
    val motion = LocalMotion.current

    /** 设置 · 列表显示时间 picks which timestamp a card prints. */
    fun shownTime(note: Note): Long =
        if (listTime == NoteListTime.CREATED) note.createdAt else note.updatedAt

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf<Note?>(null) }
    var movingNote by remember { mutableStateOf<Note?>(null) }
    var pendingDelete by remember { mutableStateOf<Note?>(null) }
    var folderPrompt by remember { mutableStateOf<FolderPrompt?>(null) }
    var pendingFolderDelete by remember { mutableStateOf<Folder?>(null) }

    // The navigation bar floats over this list, so the list has to reserve room for it
    // or the last card would sit permanently behind the bar.
    val bottomInset = LocalBottomBarInset.current

    // The list, recorded once per frame so everything floating over it can frost it. It
    // needs a recording of its own rather than the shell's: the shell's contains this
    // screen's chrome, and a layer cannot be sampled while it is being recorded.
    val screenBackdrop = rememberBackdropState()
    // Seeded with the height the chrome is designed around — status bar + 64dp app bar +
    // 48dp chip row — so the very first frame is already right; the measurement then takes
    // over, and selecting a folder adds a second line to the chrome and the list follows it
    // instead of hiding under it.
    val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val chrome = rememberTopChrome(seedHeight = statusBarInset + 112.dp)

    // Where the scrolling content starts. Frosted, the list runs the full height and
    // reserves the chrome as *scroll* padding, so cards slide under the frost — that is
    // the whole effect. Flat, the chrome is opaque and the chip row has no surface of its
    // own, so a card sliding under it would ghost straight through the chips: there the
    // scroll area simply starts below the chrome, exactly as it did before. Both numbers
    // come from TopChrome, which is where the reasoning lives.
    val scrollModifier = Modifier.padding(top = chrome.containerTopPadding)
    val listTopPadding = chrome.contentTopPadding + 12.dp

    // 隐私备忘录 entry: pull the list down while it is already at the top. A nested-scroll
    // connection is used rather than a pointerInput on purpose — the gesture has to coexist
    // with the list's own scrolling, and only the residual (the part the list could not
    // consume, which happens exactly at the top edge) should count. Hidden rather than
    // shown as an icon so the lock does not advertise that private memos exist.
    val pullTriggerPx = with(LocalDensity.current) { 128.dp.toPx() }
    var pullDistance by remember { mutableFloatStateOf(0f) }
    val haptics = LocalHapticFeedback.current
    val privacyPullConnection = remember(pullTriggerPx, onOpenPrivacy) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (consumed.y != 0f) {
                    // A real scroll; a partial pull must not carry over into the next one.
                    pullDistance = 0f
                    return Offset.Zero
                }
                if (available.y > 0f) {
                    pullDistance += available.y
                    if (pullDistance >= pullTriggerPx) {
                        pullDistance = 0f
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenPrivacy()
                    }
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }


    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FrostedFab(
                state = screenBackdrop,
                // Creating a memo while a folder chip is selected files it there. The
                // previous callback dropped the filter and the memo always landed in
                // 未分类, which made a folder look like a viewing mode rather than a home.
                onClick = { onCreateNote((folderFilter as? FolderFilter.In)?.folderId) },
                modifier = Modifier.padding(bottom = bottomInset)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "新建笔记")
            }
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(privacyPullConnection)
        ) {
            // Everything that scrolls is recorded inside FrostedTopChrome, and the chrome
            // that samples it — the bar, and the FAB that floats above this Box — is a
            // later sibling of it.
            FrostedTopChrome(
                state = chrome,
                backdrop = screenBackdrop,
                bar = {
                    TopAppBar(
                        title = { Text("备忘录") },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = chrome.barContainerColor()
                        ),
                        actions = {
                            IconButton(onClick = onOpenSearch) {
                                Icon(Icons.Filled.Search, contentDescription = "搜索")
                            }
                            // 隐私备忘录 has no icon any more: it is entered by pulling the
                            // list down a little (see the nested-scroll connection below).
                            // Keeping a visible lock would advertise that private memos exist
                            // to anyone glancing at the screen.
                            IconButton(onClick = onOpenSettings) {
                                Icon(Icons.Filled.Settings, contentDescription = "设置")
                            }
                        }
                    )
                    FolderChipRow(
                        folders = folders,
                        filter = folderFilter,
                        onSelect = viewModel::setFolderFilter,
                        onCreate = { folderPrompt = FolderPrompt.Create },
                        onRename = { folderPrompt = FolderPrompt.Rename(it.id, it.name) },
                        onDelete = { pendingFolderDelete = it }
                    )
                }
            ) {
                // The empty state and the list are two different screens as far as the eye is
                // concerned, and swapping them in one frame is the one place the app visibly
                // "reloads". This also covers the first frame after the query returns, which is
                // when the flash actually happened.
                Crossfade(
                    targetState = notes.isEmpty(),
                    animationSpec = motion.tween(MotionDurations.BASE),
                    modifier = Modifier.fillMaxSize(),
                    label = "notesBody"
                ) { empty ->
                    if (empty) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(top = chrome.height),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyState(
                                icon = Icons.Outlined.Edit,
                                title = "还没有备忘",
                                subtitle = "点右下角「+」记下第一件事"
                            )
                        }
                    } else {
                        when (layout) {
                            NoteLayout.WATERFALL -> LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(2),
                                modifier = Modifier.fillMaxSize().then(scrollModifier),
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    // The first card starts below the chrome; every card after it
                                    // scrolls under the frost.
                                    top = listTopPadding,
                                    end = 12.dp,
                                    bottom = 12.dp + bottomInset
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
                                        folderName = note.folderId?.let { folderNames[it] },
                                        time = shownTime(note),
                                        onClick = { onOpenNote(note.id) },
                                        onLongClick = { selected = note }
                                    )
                                }
                            }

                            NoteLayout.LIST -> LazyColumn(
                                modifier = Modifier.fillMaxSize().then(scrollModifier),
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    top = listTopPadding,
                                    end = 12.dp,
                                    bottom = 12.dp + bottomInset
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
                                        folderName = note.folderId?.let { folderNames[it] },
                                        time = shownTime(note),
                                        onClick = { onOpenNote(note.id) },
                                        onLongClick = { selected = note }
                                    )
                                }
                            }

                            NoteLayout.COMPACT -> LazyColumn(
                                modifier = Modifier.fillMaxSize().then(scrollModifier),
                                contentPadding = PaddingValues(
                                    top = listTopPadding,
                                    bottom = 12.dp + bottomInset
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
                                        time = shownTime(note),
                                        onClick = { onOpenNote(note.id) },
                                        onLongClick = { selected = note }
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            }
            // Pull hint (see privacyPullConnection): it only exists while the finger is
            // actually pulling the list down at the top, so nothing on this page advertises
            // that private memos exist when nobody is looking for them.
            if (pullDistance > 0f) {
                val progress = (pullDistance / pullTriggerPx).coerceIn(0f, 1f)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = chrome.height + 12.dp)
                        .alpha(progress)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "继续下拉进入隐私备忘录",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }

    selected?.let { note ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(note.displayTitle, maxLines = 1) },
            text = {
                Column {
                    ActionRow(if (note.isPinned) "取消置顶" else "置顶", Icons.Filled.PushPin) {
                        viewModel.togglePin(note.id); selected = null
                    }
                    // Sealing the text is what makes the memo disappear from this list, so
                    // the prompt when the vault is locked comes from the ViewModel — a
                    // locked vault and a failed seal mean the same thing to the user.
                    ActionRow("设为私密", Icons.Filled.Lock) {
                        viewModel.makePrivate(note.id); selected = null
                    }
                    ActionRow(if (note.isArchived) "取消归档" else "归档", if (note.isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive) {
                        viewModel.setArchived(note.id, !note.isArchived); selected = null
                    }
                    ActionRow("移动到文件夹", Icons.Filled.Folder) {
                        movingNote = note; selected = null
                    }
                    ActionRow("转为待办", Icons.Filled.Add) {
                        scope.launch {
                            todoRepository.createFromNote(note)
                            snackbarHostState.showSnackbar("已转为今日待办")
                        }
                        selected = null
                    }
                    ActionRow("移入回收站", Icons.Filled.Delete) {
                        pendingDelete = note
                        selected = null
                    }
                }
            },
            confirmButton = {}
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
private fun ActionRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = null)
        Text(text = label, modifier = Modifier.padding(start = 8.dp))
    }
}

/** 全部 / 未分类 / each folder / 新建. Long-press free management lives in the row below. */
@Composable
private fun FolderChipRow(
    folders: List<Folder>,
    filter: FolderFilter,
    onSelect: (FolderFilter) -> Unit,
    onCreate: () -> Unit,
    onRename: (Folder) -> Unit,
    onDelete: (Folder) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                // 8dp above and below a 32dp chip fixes the row at the 48dp the list
                // reserves for it up top.
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = filter == FolderFilter.All,
                onClick = { onSelect(FolderFilter.All) },
                label = { Text("全部") }
            )
            FilterChip(
                selected = filter == FolderFilter.Unfiled,
                onClick = { onSelect(FolderFilter.Unfiled) },
                label = { Text("未分类") }
            )
            folders.forEach { folder ->
                FilterChip(
                    selected = filter == FolderFilter.In(folder.id),
                    onClick = { onSelect(FolderFilter.In(folder.id)) },
                    label = { Text(folder.name) }
                )
            }
            AssistChip(
                onClick = onCreate,
                label = { Text("新建") },
                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) }
            )
        }

        // Rename / delete only appear while a folder is selected: keeping them off the
        // chips avoids fighting the chip's own click with a long-press.
        val current = (filter as? FolderFilter.In)?.let { selected ->
            folders.firstOrNull { it.id == selected.folderId }
        }
        if (current != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "文件夹「" + current.name + "」",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { onRename(current) }) { Text("重命名") }
                TextButton(onClick = { onDelete(current) }) { Text("删除") }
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
private fun FolderNameDialog(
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
    val mark: @Composable () -> Unit = { Icon(Icons.Filled.Check, contentDescription = null) }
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
