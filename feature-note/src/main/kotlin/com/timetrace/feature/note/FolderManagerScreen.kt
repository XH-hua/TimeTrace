package com.timetrace.feature.note

import androidx.activity.compose.BackHandler
import com.timetrace.core.ui.components.FloatingTopBar
import com.timetrace.core.ui.components.FloatingScaffold
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.ui.components.ConfirmDialog
import com.timetrace.core.ui.components.FrostedFab
import com.timetrace.core.ui.components.appTopBarColors
import com.timetrace.core.ui.theme.LocalBottomBarInset
import com.timetrace.core.ui.theme.LocalThemeAccent
import com.timetrace.core.ui.theme.panelBorderColor
import com.timetrace.core.ui.theme.panelColor
import com.timetrace.core.ui.theme.panelShape
import com.timetrace.core.ui.theme.backdropSource
import com.timetrace.core.ui.theme.rememberBackdropState
import com.timetrace.core.ui.theme.tierPaper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FolderManagerScreen(repository: FolderRepository, onBack: () -> Unit, onSelectionModeChange: (Boolean) -> Unit) {
    val folders by repository.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val counts by repository.observeNoteCounts().collectAsStateWithLifecycle(initialValue = emptyMap())
    val accent = LocalThemeAccent.current
    val scope = rememberCoroutineScope()
    val backdrop = rememberBackdropState()
    var prompt by remember { mutableStateOf<Folder?>(null) }
    var create by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmDelete by remember { mutableStateOf(false) }
    val selectedFolders = folders.filter { it.id in selectedIds }
    val selecting = selectedIds.isNotEmpty()
    val noteCountInFolders = selectedFolders.sumOf { counts[it.id] ?: 0 }
    val selectionBottomSpace = if (selecting) 88.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp
    BackHandler(enabled = selecting) { selectedIds = emptySet() }
    LaunchedEffect(selecting) { onSelectionModeChange(selecting) }

    FloatingScaffold(
        existingSource = backdrop,
        topBar = {
            FloatingTopBar(
                title = { Text("文件夹") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回") } },
                actions = if (!selecting) null else ({
                    Text(
                        "已选 ${selectedIds.size}",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(start = 16.dp, end = 4.dp)
                    )
                    IconButton(onClick = { selectedIds = emptySet() }) { Icon(Icons.Outlined.Close, contentDescription = "退出多选") }
                }),
                colors = appTopBarColors()
            )
        },
        floatingActionButton = {
            if (!selecting) {
                FrostedFab(state = backdrop, onClick = { create = true }, modifier = Modifier.padding(bottom = LocalBottomBarInset.current)) {
                    Icon(Icons.Outlined.Add, contentDescription = "新建文件夹")
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            if (folders.isEmpty()) {
                Box(Modifier.fillMaxSize().backdropSource(backdrop).tierPaper(), contentAlignment = Alignment.Center) {
                    com.timetrace.core.ui.components.EmptyState(Icons.Outlined.Folder, "还没有文件夹")
                }
            } else {
                Box(Modifier.fillMaxSize().backdropSource(backdrop).tierPaper()) {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = padding.calculateTopPadding() + 6.dp, bottom = 12.dp + LocalBottomBarInset.current + selectionBottomSpace)
                    ) {
                        items(folders, key = { it.id }) { folder ->
                            FolderManagerRow(
                                folder = folder,
                                count = counts[folder.id] ?: 0,
                                accent = accent,
                                selected = folder.id in selectedIds,
                                onClick = { if (selecting) selectedIds = selectedIds.toggle(folder.id) },
                                onLongClick = { selectedIds = selectedIds + folder.id }
                            )
                        }
                    }
                }
            }
            if (selecting) {
                val targetPinned = selectedFolders.any { it.sortOrder >= 0 }
                SelectionActionBar(
                    backdrop = backdrop,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    actions = listOf(
                        SelectionAction(if (targetPinned) "置顶" else "取消置顶", Icons.Outlined.PushPin) {
                            scope.launch {
                                selectedFolders.filter { (it.sortOrder < 0) != targetPinned }.forEach { repository.setPinned(it.id, targetPinned) }
                            }
                            selectedIds = emptySet()
                        },
                        SelectionAction("删除", Icons.Outlined.Delete, destructive = true) { confirmDelete = true },
                        SelectionAction("重命名", Icons.Outlined.Edit, enabled = selectedFolders.size == 1) {
                            prompt = selectedFolders.singleOrNull()
                        }
                    )
                )
            }
        }
    }

    if (create || prompt != null) {
        val editing = prompt
        FolderNameDialog(
            title = if (editing == null) "新建文件夹" else "重命名文件夹",
            initial = editing?.name.orEmpty(),
            onDismiss = { create = false; prompt = null },
            onConfirm = { name ->
                scope.launch { if (editing == null) repository.create(name) else repository.rename(editing.id, name) }
                create = false; prompt = null; selectedIds = emptySet()
            }
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "删除文件夹",
            message = "您是否要删除所选的 0 条便签和 ${selectedFolders.size} 个文件夹？其中 $noteCountInFolders 条便签将移回未分类，不会丢失。",
            confirmLabel = "删除文件夹",
            onConfirm = {
                val ids = selectedIds.toList()
                scope.launch { ids.forEach { repository.delete(it) } }
                selectedIds = emptySet()
                confirmDelete = false
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderManagerRow(
    folder: Folder,
    count: Int,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val shape = panelShape(16.dp)
    val base = panelColor(elevated = true)
    val borderColor = if (selected) accent.copy(alpha = 0.75f) else panelBorderColor()
    Surface(
        shape = shape,
        color = if (selected) accent.copy(alpha = 0.14f).compositeOver(base) else base,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(shape)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(if (selected) 2.dp else 1.dp, borderColor, shape)
                } else Modifier
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(Modifier.heightIn(min = 64.dp).padding(start = 16.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(folder.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            if (selected) Icon(Icons.Outlined.CheckCircle, contentDescription = "已选中", tint = accent, modifier = Modifier.size(18.dp))
            else if (folder.sortOrder < 0) Icon(Icons.Outlined.PushPin, contentDescription = "已置顶", tint = accent, modifier = Modifier.size(18.dp))
            Text(count.toString(), modifier = Modifier.padding(start = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun Set<String>.toggle(id: String): Set<String> = if (id in this) this - id else this + id
