package com.timetrace.feature.note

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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.NoteSort
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.settings.NoteLayout
import com.timetrace.core.data.settings.NoteListTime
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.ui.components.ConfirmDialog
import com.timetrace.core.ui.components.EmptyState
import com.timetrace.core.ui.components.FrostedFab
import com.timetrace.core.ui.theme.ChromeEdge
import com.timetrace.core.ui.theme.FrostedFill
import com.timetrace.core.ui.theme.LocalBottomBarInset
import com.timetrace.core.ui.theme.backdropSource
import com.timetrace.core.ui.theme.chromeBlurRadius
import com.timetrace.core.ui.theme.chromeFill
import com.timetrace.core.ui.theme.chromeHighlight
import com.timetrace.core.ui.theme.rememberBackdropState
import com.timetrace.core.ui.theme.tierPaper
import com.timetrace.core.ui.theme.topBarBlurRamp
import com.timetrace.core.ui.theme.topBarBlurRadius
import com.timetrace.core.ui.theme.topBarHeavyBlurRadius
import com.timetrace.core.ui.util.rememberViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun NoteListScreen(
    noteRepository: NoteRepository,
    todoRepository: TodoRepository,
    settingsRepository: SettingsRepository,
    folderRepository: FolderRepository,
    onOpenNote: (String) -> Unit,
    onCreateNote: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val viewModel = rememberViewModel {
        NoteListViewModel(noteRepository, settingsRepository, folderRepository)
    }
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val layout by viewModel.layout.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val folderNames by viewModel.folderNames.collectAsStateWithLifecycle()
    val folderFilter by viewModel.filter.collectAsStateWithLifecycle()
    val listTime by viewModel.listTime.collectAsStateWithLifecycle()

    /** 设置 · 列表显示时间 picks which timestamp a card prints. */
    fun shownTime(note: Note): Long =
        if (listTime == NoteListTime.CREATED) note.createdAt else note.updatedAt

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var optionsOpen by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Note?>(null) }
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
    val chromeBlur = chromeBlurRadius()
    // The top bar's own radius, thinner than the bottom bar's on purpose (see Styles.kt),
    // plus the heavy end of its gradient. Both are non-null exactly when chromeBlur is.
    val topBarBlur = topBarBlurRadius() ?: chromeBlur ?: 0.dp
    val topBarHeavyBlur = topBarHeavyBlurRadius()
    // Cards enter the bar through its bottom edge, and the gradient is measured from there.
    val topBarRamp = topBarBlurRamp(ChromeEdge.BOTTOM)

    val density = LocalDensity.current
    // How much room the list leaves at the top for the chrome. Seeded with the height the
    // layout is designed around — status bar + 64dp app bar + 48dp chip row — so the very
    // first frame is already right, then corrected by the measurement: selecting a folder
    // adds a second line to the chrome and the list follows it instead of hiding under it.
    val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var chromeHeight by remember { mutableStateOf(statusBarInset + 112.dp) }
    var chromeOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    // Where the scrolling content starts. Frosted, the list runs the full height and
    // reserves the chrome as *scroll* padding, so cards slide under the frost — that is
    // the whole effect. Flat, the chrome is opaque and the chip row has no surface of its
    // own, so a card sliding under it would ghost straight through the chips: there the
    // scroll area simply starts below the chrome, exactly as it did before.
    val scrollModifier = if (chromeBlur != null) Modifier else Modifier.padding(top = chromeHeight)
    val listTopPadding = if (chromeBlur != null) chromeHeight + 8.dp else 12.dp

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }


    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FrostedFab(
                state = screenBackdrop,
                onClick = onCreateNote,
                modifier = Modifier.padding(bottom = bottomInset)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "新建笔记")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Everything that scrolls lives inside this one recorded node, and the chrome
            // below samples it.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (chromeBlur != null) Modifier.backdropSource(screenBackdrop) else Modifier)
                    // Inside the recording, so the sample comes out opaque (see MainActivity).
                    .then(Modifier.tierPaper())
            ) {
        if (notes.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(top = chromeHeight),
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

            // ---- 顶栏 ------------------------------------------------------------------
            //
            // A *later sibling* than the list, which is the only way it can be drawn over
            // it: Material 3's Scaffold paints its content after its topBar slot, so a bar
            // handed to that slot always ends up underneath the list it is meant to float
            // over. Drawn here it is also outside the recorded node, which is what makes
            // sampling that recording legal — a layer cannot be sampled while it is being
            // recorded.
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .onGloballyPositioned {
                        chromeOriginInRoot = it.positionInRoot()
                        chromeHeight = with(density) { it.size.height.toDp() }
                    }
            ) {
                // Composed before the Column so it is drawn behind it: the frost is the
                // chrome's background, not a wash over its text.
                if (chromeBlur != null) {
                    FrostedFill(
                        state = screenBackdrop,
                        panelOriginInRoot = chromeOriginInRoot,
                        // 两段式渐变模糊：下沿 35dp，往上 35dp（本档上下同值＝平），遮罩 0。
                        blurRadius = topBarBlur,
                        heavyBlurRadius = topBarHeavyBlur,
                        ramp = topBarRamp,
                        scrim = chromeFill(ChromeEdge.BOTTOM),
                        highlight = chromeHighlight()
                    )
                }
                Column {
                    TopAppBar(
                        title = { Text("备忘录") },
                        colors = TopAppBarDefaults.topAppBarColors(
                            // Transparent while the panel behind it is frosted: the glass
                            // roles are translucent by design, and painting one here would
                            // wash the blur out from under the title.
                            containerColor = if (chromeBlur != null) {
                                Color.Transparent
                            } else {
                                MaterialTheme.colorScheme.background
                            }
                        ),
                        actions = {
                            IconButton(onClick = onOpenSearch) {
                                Icon(Icons.Filled.Search, contentDescription = "搜索")
                            }
                            // 排序 and 列表样式 are both answers to "how am I looking at this
                            // list", so they share one small panel. 回收站 and 设置 moved out: the
                            // first lives in 设置 · 数据与备份, the second is now a gear.
                            Box {
                                IconButton(onClick = { optionsOpen = true }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Sort,
                                        contentDescription = "排序与列表样式"
                                    )
                                }
                                DropdownMenu(
                                    expanded = optionsOpen,
                                    onDismissRequest = { optionsOpen = false }
                                ) {
                                    MenuLabel("列表样式")
                                    NoteLayout.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(layoutLabel(option)) },
                                            trailingIcon = checkIf(option == layout),
                                            onClick = {
                                                viewModel.setLayout(option)
                                                optionsOpen = false
                                            }
                                        )
                                    }
                                    HorizontalDivider()
                                    MenuLabel("排序")
                                    NoteSort.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(sortLabel(option)) },
                                            trailingIcon = checkIf(option == sort),
                                            onClick = {
                                                viewModel.setSort(option)
                                                optionsOpen = false
                                            }
                                        )
                                    }
                                }
                            }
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
                    ActionRow(if (note.isArchived) "取消归档" else "归档", if (note.isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive) {
                        viewModel.setArchived(note.id, !note.isArchived); selected = null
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
