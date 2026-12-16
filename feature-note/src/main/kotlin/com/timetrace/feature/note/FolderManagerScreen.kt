package com.timetrace.feature.note

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.ui.theme.LocalDynamicAccent
import com.timetrace.core.ui.components.ConfirmDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderManagerScreen(repository: FolderRepository, onBack: () -> Unit) {
    val folders by repository.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val counts by repository.observeNoteCounts().collectAsStateWithLifecycle(initialValue = emptyMap())
    val accent = LocalDynamicAccent.current ?: MaterialTheme.colorScheme.primary
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf<Folder?>(null) }
    var create by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Folder?>(null) }
    Scaffold(topBar = {
        TopAppBar(title = { Text("文件夹") }, navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回") }
        })
    }, floatingActionButton = {
        FloatingActionButton(onClick = { create = true }) { Text("+") }
    }) { padding ->
        if (folders.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("还没有文件夹", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            items(folders, key = { it.id }) { folder ->
                FolderManagerRow(
                    folder = folder,
                    count = counts[folder.id] ?: 0,
                    accent = accent,
                    onPin = { scope.launch { repository.togglePinned(folder.id) } },
                    onRename = { prompt = folder },
                    onDelete = { deleting = folder }
                )
                HorizontalDivider()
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
                create = false; prompt = null
            }
        )
    }
    deleting?.let { folder ->
        ConfirmDialog(
            title = "删除文件夹",
            message = "「${folder.name}」将被删除，里面的备忘会回到未分类，不会丢失。",
            confirmLabel = "删除",
            onConfirm = { scope.launch { repository.delete(folder.id) }; deleting = null },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun FolderManagerRow(folder: Folder, count: Int, accent: Color, onPin: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(folder.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (folder.sortOrder < 0) Icon(Icons.Outlined.PushPin, contentDescription = "已置顶", tint = accent, modifier = Modifier.size(18.dp))
        Text(count.toString(), modifier = Modifier.padding(horizontal = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            IconButton(onClick = { expanded = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = "管理文件夹") }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(text = { Text(if (folder.sortOrder < 0) "取消置顶" else "置顶") }, onClick = { expanded = false; onPin() })
                DropdownMenuItem(text = { Text("重命名") }, onClick = { expanded = false; onRename() })
                DropdownMenuItem(text = { Text("删除") }, onClick = { expanded = false; onDelete() })
            }
        }
    }
}
