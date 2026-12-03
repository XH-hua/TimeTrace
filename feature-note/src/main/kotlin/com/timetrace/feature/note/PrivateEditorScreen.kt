package com.timetrace.feature.note

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.repository.PrivateNoteRepository
import com.timetrace.core.ui.components.AppSnackbarHost
import com.timetrace.core.ui.components.ConfirmDialog
import com.timetrace.core.ui.components.EmptyState
import com.timetrace.core.ui.util.rememberViewModel

/**
 * Editor for a single private memo.
 *
 * The screen has a real "cannot open" state: when the vault is locked, `getNote` returns null
 * and the editor must not render an empty note that the user would start typing over. It also
 * freezes itself when a save reports the vault locked mid-edit — the text stays visible, but
 * nothing is written and the banner says so, which is the only honest option when the key is
 * gone from memory.
 *
 * Like the privacy list, it holds FLAG_SECURE for its whole lifetime.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateEditorScreen(
    privateNotes: PrivateNoteRepository,
    noteId: String,
    onBack: () -> Unit
) {
    SecureWindowEffect()

    val viewModel = rememberViewModel(key = noteId) { PrivateEditorViewModel(privateNotes) }
    val title by viewModel.title.collectAsStateWithLifecycle()
    val content by viewModel.content.collectAsStateWithLifecycle()
    val loadState by viewModel.loadState.collectAsStateWithLifecycle()
    val saveState by viewModel.saveState.collectAsStateWithLifecycle()
    val locked by viewModel.locked.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var overflowOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmMakePublic by remember { mutableStateOf(false) }

    LaunchedEffect(noteId) { viewModel.load(noteId) }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when {
                            locked -> "隐私已上锁"
                            saveState == PrivateEditorViewModel.SaveState.SAVING -> "保存中…"
                            saveState == PrivateEditorViewModel.SaveState.SAVED -> "已自动保存"
                            else -> ""
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (loadState == PrivateEditorViewModel.LoadState.READY) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "删除")
                        }
                        Box {
                            IconButton(onClick = { overflowOpen = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "更多")
                            }
                            DropdownMenu(
                                expanded = overflowOpen,
                                onDismissRequest = { overflowOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("取消私密") },
                                    onClick = {
                                        overflowOpen = false
                                        confirmMakePublic = true
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { padding ->
        when (loadState) {
            PrivateEditorViewModel.LoadState.LOADING -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            PrivateEditorViewModel.LoadState.UNAVAILABLE -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyState(
                        icon = Icons.Outlined.Lock,
                        title = "这条私密备忘解不开，可能已上锁",
                        subtitle = "返回后重新解锁隐私空间，再打开这条备忘。"
                    )
                    TextButton(onClick = onBack) { Text("返回") }
                }
            }

            PrivateEditorViewModel.LoadState.READY -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp)
            ) {
                if (locked) {
                    LockedBanner()
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = viewModel::onTitleChange,
                    label = { Text("标题") },
                    singleLine = true,
                    readOnly = locked,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = content,
                    onValueChange = viewModel::onContentChange,
                    label = { Text("正文") },
                    readOnly = locked,
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "移到回收站",
            message = "这条私密备忘会被移到隐私回收站，可以稍后恢复。",
            confirmLabel = "移到回收站",
            onConfirm = {
                confirmDelete = false
                // Navigate only after the row is actually in the trash (see moveToTrash).
                viewModel.moveToTrash { onBack() }
            },
            onDismiss = { confirmDelete = false }
        )
    }

    if (confirmMakePublic) {
        ConfirmDialog(
            title = "取消私密",
            message = "这条备忘会回到普通备忘列表，私密列表和隐私回收站里都不再有它。",
            confirmLabel = "取消私密",
            onConfirm = {
                confirmMakePublic = false
                viewModel.makePublic { success -> if (success) onBack() }
            },
            onDismiss = { confirmMakePublic = false }
        )
    }
}

/** Shown once a save refused to write because the vault locked under the editor. */
@Composable
private fun LockedBanner() {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "隐私已上锁，改动没有保存。请返回解锁后再编辑。",
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer
        )
    }
}
