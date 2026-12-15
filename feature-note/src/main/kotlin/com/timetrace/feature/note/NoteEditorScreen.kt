package com.timetrace.feature.note

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.model.NoteColor
import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.repository.TagRepository
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.settings.AppSettings
import com.timetrace.core.data.settings.NoteDateDisplay
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.ConfirmDialog
import com.timetrace.core.ui.components.TagChip
import com.timetrace.core.ui.theme.NoteColorMarks
import com.timetrace.core.ui.util.rememberViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    noteRepository: NoteRepository,
    todoRepository: TodoRepository,
    tagRepository: TagRepository,
    folderRepository: FolderRepository,
    settingsRepository: SettingsRepository,
    noteId: String?,
    initialFolderId: String? = null,
    onBack: () -> Unit,
    onTodoCreated: (String) -> Unit
) {
    val viewModel = rememberViewModel(key = noteId ?: "new-note") {
        NoteEditorViewModel(
            noteRepository,
            todoRepository,
            tagRepository,
            folderRepository,
            noteId,
            initialFolderId
        )
    }
    val title by viewModel.title.collectAsStateWithLifecycle()
    val content by viewModel.content.collectAsStateWithLifecycle()
    val isPinned by viewModel.isPinned.collectAsStateWithLifecycle()
    val isArchived by viewModel.isArchived.collectAsStateWithLifecycle()
    val color by viewModel.color.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val saveState by viewModel.saveState.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val folderId by viewModel.folderId.collectAsStateWithLifecycle()
    val createdAt by viewModel.createdAt.collectAsStateWithLifecycle()
    val updatedAt by viewModel.updatedAt.collectAsStateWithLifecycle()
    val settings by settingsRepository.settings
        .collectAsStateWithLifecycle(initialValue = AppSettings())

    val colorMark = NoteColorMarks.getOrElse(color.ordinal) { NoteColorMarks.first() }
    val hasColor = color != NoteColor.NONE
    val currentFolderName = folders.firstOrNull { it.id == folderId }?.name
    // 设置 · 编辑页显示颜色标记. Off means the colour only shows on the list card.
    val showColorMark = hasColor && settings.showNoteColorInEditor

    var menuOpen by remember { mutableStateOf(false) }
    var showColors by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var tagInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (saveState) {
                            NoteEditorViewModel.SaveState.SAVING -> "保存中…"
                            NoteEditorViewModel.SaveState.SAVED -> "已自动保存"
                            NoteEditorViewModel.SaveState.IDLE -> ""
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    IconButton(onClick = viewModel::togglePin) {
                        Icon(
                            Icons.Outlined.PushPin,
                            contentDescription = if (isPinned) "取消置顶" else "置顶",
                            tint = if (isPinned) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showColors = !showColors }) {
                        Icon(
                            Icons.Outlined.Palette,
                            contentDescription = if (hasColor) "颜色标记（已设置）" else "颜色标记",
                            tint = if (showColorMark) colorMark else LocalContentColor.current
                        )
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "更多")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("添加标签") },
                                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                                onClick = { menuOpen = false; showTagDialog = true }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        folders.firstOrNull { it.id == folderId }?.let { "文件夹：" + it.name }
                                            ?: "移动到文件夹"
                                    )
                                },
                                leadingIcon = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                                onClick = { menuOpen = false; showFolderPicker = true }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isArchived) "取消归档" else "归档") },
                                leadingIcon = {
                                    Icon(
                                        if (isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                        contentDescription = null
                                    )
                                },
                                onClick = { menuOpen = false; viewModel.setArchived(!isArchived) }
                            )
                            DropdownMenuItem(
                                text = { Text("转为待办") },
                                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    viewModel.convertToTodo { todoId -> onTodoCreated(todoId) }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("移入回收站") },
                                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                                onClick = { menuOpen = false; confirmDelete = true }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // The list marks a coloured note with a bar on its card; mirror that here so
            // the mark is visible while reading or editing, not only once the palette is
            // opened. Previously the editor showed no sign of the colour at all.
            if (showColorMark) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colorMark)
                )
                Spacer(Modifier.height(12.dp))
            }

            if (showColors) {
                ColorPickerRow(current = color, onPick = { viewModel.setColor(it); showColors = false })
                Spacer(Modifier.height(8.dp))
            }

            if (tags.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tags.forEach { tag ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TagChip(text = tag.name)
                            IconButton(
                                onClick = { viewModel.removeTag(tag.name) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "移除标签",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            BasicTextField(
                value = title,
                onValueChange = viewModel::onTitleChange,
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (title.isEmpty()) {
                        Text(
                            text = "标题",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                    inner()
                }
            )

            // 设置 · 编辑页显示日期. Sits under the title so the metadata reads as part of
            // the note rather than as chrome.
            Spacer(Modifier.height(4.dp))
            Text(
                text = noteDateLabel(settings.noteDateDisplay, createdAt, updatedAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 所属文件夹 is editable right here rather than only inside 「更多」. The old
            // overflow entry was easy to miss *and* broken, which together read as "this
            // app has no way to change a memo's folder".
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { showFolderPicker = true }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.Folder,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = currentFolderName?.let { "文件夹：$it" } ?: "未分类 · 点击选择文件夹",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(12.dp))

            BasicTextField(
                value = content,
                onValueChange = viewModel::onContentChange,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 320.dp),
                decorationBox = { inner ->
                    if (content.isEmpty()) {
                        Text(
                            text = "开始记录…",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                    inner()
                }
            )
            Spacer(Modifier.height(96.dp))
        }
    }

    if (showTagDialog) {
        AlertDialog(
            onDismissRequest = { showTagDialog = false },
            title = { Text("添加标签") },
            text = {
                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    singleLine = true,
                    label = { Text("标签名") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addTag(tagInput)
                    tagInput = ""
                    showTagDialog = false
                }) { Text("添加") }
            },
            dismissButton = {
                TextButton(onClick = { showTagDialog = false }) { Text("取消") }
            }
        )
    }

    if (showFolderPicker) {
        FolderPickerDialog(
            folders = folders,
            currentFolderId = folderId,
            onPick = { viewModel.setFolder(it); showFolderPicker = false },
            onDismiss = { showFolderPicker = false }
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "移入回收站",
            message = "这条备忘会被移到回收站，可以稍后恢复。",
            confirmLabel = "移入回收站",
            onConfirm = {
                confirmDelete = false
                viewModel.delete()
                onBack()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

/** "创建于 … · 修改于 …" — which halves appear is 设置 · 编辑页显示日期. */
private fun noteDateLabel(display: NoteDateDisplay, createdAt: Long, updatedAt: Long): String =
    when (display) {
        NoteDateDisplay.BOTH -> "创建于 " + TimeUtils.formatDateTime(createdAt) +
            " · 修改于 " + TimeUtils.formatDateTime(updatedAt)
        NoteDateDisplay.CREATED -> "创建于 " + TimeUtils.formatDateTime(createdAt)
        NoteDateDisplay.MODIFIED -> "修改于 " + TimeUtils.formatDateTime(updatedAt)
    }

/** Screen-reader names for the swatches; the circles themselves carry no text. */
private val NoteColorLabels = listOf("无颜色", "红色", "橙色", "黄色", "绿色", "蓝色", "紫色")

@Composable
private fun ColorPickerRow(current: NoteColor, onPick: (NoteColor) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NoteColor.entries.forEachIndexed { index, option ->
            val mark = NoteColorMarks.getOrElse(index) { NoteColorMarks.first() }
            val isSelected = option == current
            val label = NoteColorLabels.getOrElse(index) { "颜色 " + index }
            Box(
                modifier = Modifier
                    .size(if (isSelected) 26.dp else 22.dp)
                    .clip(CircleShape)
                    .background(
                        if (index == 0) MaterialTheme.colorScheme.surfaceVariant else mark
                    )
                    .clickable(onClickLabel = label) { onPick(option) }
                    .semantics {
                        contentDescription = label
                        selected = isSelected
                    },
                contentAlignment = Alignment.Center
            ) {
                if (index == 0) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "无颜色",
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
