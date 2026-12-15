package com.timetrace.feature.note

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.model.NoteColor
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.data.repository.PrivateNoteRepository
import com.timetrace.core.data.settings.NoteDateDisplay
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.AppSnackbarHost
import com.timetrace.core.ui.components.AppActionSheet
import com.timetrace.core.ui.components.AppActionSheetItem
import com.timetrace.core.ui.components.ConfirmDialog
import com.timetrace.core.ui.components.EmptyState
import com.timetrace.core.ui.theme.NoteColorMarks
import com.timetrace.core.ui.util.rememberViewModel

/**
 * Editor for a single private memo.
 *
 * The page mirrors [NoteEditorScreen] on purpose — same colour bar, date line, title/body
 * typography, folder row and ⋯ menu — because a private memo should not feel like a
 * different, plainer app. What it deliberately does *not* have is anything that would write
 * the plaintext beyond the encrypted columns: no tags, no 转为待办 (a todo title is stored in
 * clear text and would leak the memo). Metadata that is already plaintext on the row —
 * colour, pin, archive, folder — is kept, so 取消私密 returns the memo to its old home.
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
    folderRepository: FolderRepository,
    settingsRepository: SettingsRepository,
    noteId: String,
    onBack: () -> Unit
) {
    SecureWindowEffect()

    val viewModel = rememberViewModel(key = noteId) {
        PrivateEditorViewModel(privateNotes, folderRepository, settingsRepository)
    }
    val title by viewModel.title.collectAsStateWithLifecycle()
    val content by viewModel.content.collectAsStateWithLifecycle()
    val isPinned by viewModel.isPinned.collectAsStateWithLifecycle()
    val isArchived by viewModel.isArchived.collectAsStateWithLifecycle()
    val color by viewModel.color.collectAsStateWithLifecycle()
    val folderId by viewModel.folderId.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val createdAt by viewModel.createdAt.collectAsStateWithLifecycle()
    val updatedAt by viewModel.updatedAt.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val loadState by viewModel.loadState.collectAsStateWithLifecycle()
    val saveState by viewModel.saveState.collectAsStateWithLifecycle()
    val locked by viewModel.locked.collectAsStateWithLifecycle()

    val colorMark = NoteColorMarks.getOrElse(color.ordinal) { NoteColorMarks.first() }
    val hasColor = color != NoteColor.NONE
    // 设置 · 编辑页显示颜色标记. Off means the colour only shows on the list card.
    val showColorMark = hasColor && settings.showNoteColorInEditor
    val currentFolderName = folders.firstOrNull { it.id == folderId }?.name

    val snackbarHostState = remember { SnackbarHostState() }
    var menuOpen by remember { mutableStateOf(false) }
    var showColors by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }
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
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (loadState == PrivateEditorViewModel.LoadState.READY) {
                        IconButton(onClick = viewModel::togglePin, enabled = !locked) {
                            Icon(
                                Icons.Outlined.PushPin,
                                contentDescription = if (isPinned) "取消置顶" else "置顶",
                                tint = if (isPinned) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showColors = !showColors },
                            enabled = !locked
                        ) {
                            Icon(
                                Icons.Outlined.Palette,
                                contentDescription = if (hasColor) "颜色标记（已设置）" else "颜色标记",
                                tint = if (showColorMark) colorMark else LocalContentColor.current
                            )
                        }
                        IconButton(onClick = { menuOpen = true }, enabled = !locked) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "更多")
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

                // Same mark the list card draws and the public editor shows, so the colour is
                // visible while writing and not only once the palette is opened.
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
                    ColorPickerRow(
                        current = color,
                        onPick = { viewModel.setColor(it); showColors = false }
                    )
                    Spacer(Modifier.height(8.dp))
                }

                BasicTextField(
                    value = title,
                    onValueChange = viewModel::onTitleChange,
                    readOnly = locked,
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
                // the memo rather than as chrome.
                Spacer(Modifier.height(4.dp))
                Text(
                    text = privateNoteDateLabel(settings.noteDateDisplay, createdAt, updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(12.dp))

                // The body takes everything above the folder row, like a page of paper.
                BasicTextField(
                    value = content,
                    onValueChange = viewModel::onContentChange,
                    readOnly = locked,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().weight(1f),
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

                // 所属文件夹 sits at the bottom of the page. A private memo keeps its folder so
                // 取消私密 can put it back where it was; a memo created inside 隐私备忘录 starts
                // at 未分类, which is what the null default means.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(enabled = !locked) { showFolderPicker = true }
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
                Spacer(Modifier.height(8.dp))
            }
        }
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

    if (menuOpen) {
        AppActionSheet(
            title = "私密备忘操作",
            subtitle = "这些操作不会把正文移出本机加密区",
            onDismiss = { menuOpen = false },
            items = listOf(
                AppActionSheetItem(
                    title = currentFolderName?.let { "文件夹：$it" } ?: "移动到文件夹",
                    supportingText = "只修改分类，不改变私密内容",
                    icon = Icons.Outlined.Folder,
                    onClick = { showFolderPicker = true }
                ),
                AppActionSheetItem(
                    title = if (isArchived) "取消归档" else "归档",
                    supportingText = if (isArchived) "回到私密备忘列表" else "从私密备忘列表收起",
                    icon = if (isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                    onClick = { viewModel.setArchived(!isArchived) }
                ),
                AppActionSheetItem(
                    title = "移入回收站",
                    supportingText = "进入隐私回收站，可以稍后恢复",
                    icon = Icons.Outlined.Delete,
                    destructive = true,
                    onClick = { confirmDelete = true }
                ),
                AppActionSheetItem(
                    title = "取消私密",
                    supportingText = "取消加密并移回普通备忘列表",
                    icon = Icons.Outlined.Lock,
                    onClick = { confirmMakePublic = true }
                )
            )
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

/** "创建于 … · 修改于 …" — which halves appear is 设置 · 编辑页显示日期. */
private fun privateNoteDateLabel(
    display: NoteDateDisplay,
    createdAt: Long,
    updatedAt: Long
): String = when (display) {
    NoteDateDisplay.BOTH -> "创建于 " + TimeUtils.formatDateTime(createdAt) +
        " · 修改于 " + TimeUtils.formatDateTime(updatedAt)
    NoteDateDisplay.CREATED -> "创建于 " + TimeUtils.formatDateTime(createdAt)
    NoteDateDisplay.MODIFIED -> "修改于 " + TimeUtils.formatDateTime(updatedAt)
}

/**
 * Screen-reader names for the swatches; the circles themselves carry no text.
 *
 * This mirrors the picker in [NoteEditorScreen] instead of sharing it: that one is
 * `private` to its file, and the editor was out of scope for this change. Extracting both
 * into one internal composable is a follow-up for whoever owns that file.
 */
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
