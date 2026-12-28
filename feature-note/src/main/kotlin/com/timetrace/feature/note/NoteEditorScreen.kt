package com.timetrace.feature.note


import androidx.activity.compose.BackHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.delay
import java.io.IOException
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.timetrace.core.ui.theme.LocalMotion
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.TextButton
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.runtime.Composable
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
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
import com.timetrace.core.ui.theme.LocalVisualCapabilities
import com.timetrace.core.ui.theme.LocalVisualSpec
import com.timetrace.core.ui.theme.VisualStyle
import com.timetrace.core.ui.theme.backdropSource
import com.timetrace.core.ui.theme.rememberBackdropState
import com.timetrace.core.ui.theme.NoteColorMarks
import com.timetrace.core.ui.util.rememberViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    noteRepository: NoteRepository,
    todoRepository: TodoRepository,
    tagRepository: TagRepository,
    folderRepository: FolderRepository,
    settingsRepository: SettingsRepository,
    noteId: String?,
    initialFolderId: String? = null,
    searchBodyOffset: Int? = null,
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
    val preferences by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
    val settings = preferences ?: AppSettings()
    val ready by viewModel.ready.collectAsStateWithLifecycle()
    val readOnly = noteId != null && (preferences == null || noteId in settings.readOnlyNoteIds)
    val firstLineTitle = settings.firstLineAsTitle && title.isEmpty()
    val focusManager = LocalFocusManager.current
    val bodyFocus = remember { FocusRequester() }
    val titleFocus = remember { FocusRequester() }
    var editing by remember { mutableStateOf(false) }
    var titleExpanded by remember { mutableStateOf(false) }
    val imeVisible = WindowInsets.isImeVisible
    var imeWasVisible by remember { mutableStateOf(false) }
    val history = remember(noteId, ready) { NoteEditHistory(title, content) }
    LaunchedEffect(imeVisible) {
        if (imeVisible) {
            imeWasVisible = true
        } else if (imeWasVisible) {
            imeWasVisible = false
            history.finishComposition()
            applyHistoryToModel(history, viewModel)
            history.breakGroup()
            focusManager.clearFocus()
            editing = false
            titleExpanded = false
        }
    }
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    var focusRequested by rememberSaveable(noteId) { mutableStateOf(false) }
    LaunchedEffect(noteId, preferences != null) {
        if (noteId == null && preferences != null && !focusRequested) {
            focusRequested = true
            withFrameNanos { }
            bodyFocus.requestFocus()
            keyboard?.show()
        }
    }
    val bodyLayout = settings.noteBodyLayout
    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = bodyLayout.fontSizeSp.sp,
        lineHeight = bodyLayout.lineHeightSp.sp,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Proportional,
            trim = LineHeightStyle.Trim.None,
            mode = LineHeightStyle.Mode.Minimum
        )
    )
    val density = LocalDensity.current
    val titleStyle = MaterialTheme.typography.headlineSmall
    val titleSpan = titleStyle.toSpanStyle().copy(fontFamily = titleStyle.fontFamily ?: FontFamily.Default)
    val listBodyColor = MaterialTheme.colorScheme.onSurface
    val presentation = remember(titleSpan, firstLineTitle, listBodyColor, bodyLayout.fontSizeSp) {
        NoteListPresentation(
            if (firstLineTitle) titleSpan else null,
            listBodyColor,
            bodyLayout.fontSizeSp.sp
        )
    }

    fun applyHistory() {
        applyHistoryToModel(history, viewModel)
    }

    val done: () -> Unit = {
        history.finishComposition()
        history.breakGroup()
        applyHistory()
        viewModel.flush {
            focusManager.clearFocus()
            keyboard?.hide()
            editing = false
            titleExpanded = false
        }
    }

    val colorMark = NoteColorMarks.getOrElse(color.ordinal) { NoteColorMarks.first() }
    val hasColor = color != NoteColor.NONE
    val currentFolderName = folders.firstOrNull { it.id == folderId }?.name
    // 设置 · 编辑页显示颜色标记. Off means the colour only shows on the list card.
    val showColorMark = hasColor && settings.showNoteColorInEditor

    var showColors by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var tagInput by remember { mutableStateOf("") }

    val scroll = rememberScrollState()
    var bodyFocused by remember { mutableStateOf(false) }
    val showKeyboardToolbar = editing && imeVisible && bodyFocused && ready && !readOnly
    var toolbarExpanded by remember(noteId) { mutableStateOf(false) }
    var toolbarAutoExpanded by remember(noteId) { mutableStateOf(false) }
    var toolbarManualCollapsed by remember(noteId) { mutableStateOf(false) }
    LaunchedEffect(showKeyboardToolbar, history.fields.body.selection.collapsed) {
        val collapsed = history.fields.body.selection.collapsed
        if (!showKeyboardToolbar) {
            toolbarExpanded = false
            toolbarAutoExpanded = false
            toolbarManualCollapsed = false
        } else if (!collapsed) {
            if (!toolbarManualCollapsed && !toolbarExpanded) {
                toolbarExpanded = true
                toolbarAutoExpanded = true
            }
        } else {
            toolbarManualCollapsed = false
            if (toolbarAutoExpanded) {
                toolbarExpanded = false
                toolbarAutoExpanded = false
            }
        }
    }
    val toolbarSpace = if (showKeyboardToolbar) 64.dp else 0.dp
    var viewportHeight by remember { mutableIntStateOf(0) }
    var bodyInputChange by remember { mutableIntStateOf(0) }
    val lineHeightPx = with(density) { bodyStyle.lineHeight.toPx() }
    val inputTail = with(density) {
        if (!imeVisible || !editing) 0.dp else
            (if (settings.noteTypewriter) viewportHeight * 0.5f else 2f * lineHeightPx).toDp()
    }
    val saveMessages = remember { SnackbarHostState() }
    LaunchedEffect(saveState) {
        when (saveState) {
            NoteEditorViewModel.SaveState.FAILED -> {
                val action = saveMessages.showSnackbar("保存失败，修改仍在编辑器中", "重试", duration = SnackbarDuration.Indefinite)
                if (action == SnackbarResult.ActionPerformed) viewModel.flush()
            }
            NoteEditorViewModel.SaveState.SAVING -> saveMessages.showSnackbar("保存中…", duration = SnackbarDuration.Indefinite)
            NoteEditorViewModel.SaveState.SAVED -> saveMessages.showSnackbar("已保存", duration = SnackbarDuration.Short)
            NoteEditorViewModel.SaveState.IDLE -> Unit
        }
    }
    var viewportTop by remember { mutableStateOf(Float.NaN) }
    var bodyTopInContent by remember { mutableStateOf(Float.NaN) }
    val topBarHeight = with(density) { 64.dp.toPx() }
    var bodyMetrics by remember { mutableStateOf<TextLayoutResult?>(null) }
    val fittingBody = bodyFocused && editing && !readOnly
    val bodyBudgetPx = (viewportHeight - (bodyTopInContent - viewportTop))
        .takeIf { it.isFinite() }?.toInt()?.coerceAtLeast(0) ?: 0
    val spacerBasePx = with(density) { (12.dp + toolbarSpace).roundToPx() }
    val desiredTailPx = with(density) { inputTail.roundToPx() }
    val naturalBodyPx = bodyMetrics?.let { layout ->
        kotlin.math.ceil(layout.getLineBottom(layout.lineCount - 1)).toInt()
    }
    val tailPx = if (fittingBody && !settings.noteTypewriter && naturalBodyPx != null &&
        naturalBodyPx <= bodyBudgetPx - spacerBasePx) {
        minOf(desiredTailPx, bodyBudgetPx - spacerBasePx - naturalBodyPx)
    } else desiredTailPx

    val toolbarDock = remember(noteId) { NoteToolbarDock() }
    fun applyBodyToolEdit(
        revealCaret: Boolean = true,
        transform: (TextFieldValue) -> TextFieldValue
    ) {
        if (!readOnly && ready && history.fields.body.composition == null) {
            val before = history.fields.body
            val after = transform(before)
            if (after != before) {
                history.breakGroup()
                history.updateBody(after)
                history.breakGroup()
                if (after.text != before.text) {
                    viewModel.onContentChange(after.text)
                    if (revealCaret && after.selection.collapsed) bodyInputChange++
                }
            }
        }
    }

    var restoredPosition by remember(noteId, searchBodyOffset) { mutableStateOf(noteId == null) }
    var readingChange by remember(noteId) { mutableIntStateOf(0) }
    var savedChange by remember(noteId) { mutableIntStateOf(0) }
    val hasGeometry = viewportTop.isFinite() && bodyTopInContent.isFinite()
    val longEnough = scroll.maxValue != Int.MAX_VALUE &&
        scroll.maxValue > with(density) { 56.dp.toPx() }
    val layoutMatches = bodyMetrics?.layoutInput?.text?.text?.length == content.length
    LaunchedEffect(bodyInputChange) {
        if (bodyInputChange == 0 || !imeVisible || !bodyFocused || readOnly || scroll.isScrollInProgress) {
            return@LaunchedEffect
        }
        withFrameNanos { }
        val value = history.fields.body
        val layout = bodyMetrics ?: return@LaunchedEffect
        if (!value.selection.collapsed || layout.layoutInput.text.text.length != value.text.length ||
            scroll.isScrollInProgress || !bodyTopInContent.isFinite() || !viewportTop.isFinite()) return@LaunchedEffect
        val caret = layout.getCursorRect(value.selection.start)
        val target = if (settings.noteTypewriter) {
            bodyTopInContent - viewportTop + caret.center.y - (viewportHeight + topBarHeight) / 2
        } else {
            val lowerLimit = viewportHeight - 2f * lineHeightPx - with(density) { toolbarSpace.toPx() }
            if (lowerLimit <= topBarHeight) return@LaunchedEffect
            maxOf(scroll.value.toFloat(), bodyTopInContent - viewportTop + caret.bottom - lowerLimit)
        }
        val destination = target.roundToInt().coerceIn(0, scroll.maxValue)
        if (kotlin.math.abs(destination - scroll.value) >= with(density) { 4.dp.toPx() }) {
            scroll.scrollTo(destination)
        }
    }
    LaunchedEffect(ready, preferences != null, hasGeometry, layoutMatches, scroll.maxValue != Int.MAX_VALUE) {
        if (restoredPosition || !ready || preferences == null || !hasGeometry ||
            !layoutMatches || scroll.maxValue == Int.MAX_VALUE) return@LaunchedEffect
        val id = noteId ?: return@LaunchedEffect
        val requested = when {
            !longEnough -> null
            searchBodyOffset != null -> searchBodyOffset
            else -> try {
                NoteReadingPosition.decode(settingsRepository.getReadingPosition(id))?.locate(content)
            } catch (_: IOException) {
                null
            }
        }
        val layout = bodyMetrics
        val destination = if (layout != null && requested != null && requested > 0 && requested in content.indices) {
            val line = layout.getLineForOffset(requested)
            (bodyTopInContent - viewportTop - topBarHeight + layout.getLineTop(line)).roundToInt()
        } else 0
        if (readingChange == 0 && !editing) scroll.scrollTo(destination.coerceIn(0, scroll.maxValue))
        restoredPosition = true
    }
    val accessibility = LocalContext.current.getSystemService(android.view.accessibility.AccessibilityManager::class.java)
    val mayHideChrome = ready && !editing && !imeVisible &&
        accessibility?.isTouchExplorationEnabled != true &&
        history.fields.title.selection.collapsed && history.fields.body.selection.collapsed
    val hideDistance = with(density) { 56.dp.toPx() }
    val revealDistance = with(density) { 16.dp.toPx() }
    val reader = remember(scroll, hideDistance, revealDistance) {
        NoteReadingChrome(hideDistance, revealDistance)
    }
    val readingScroll = remember(reader, mayHideChrome) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (mayHideChrome && source == NestedScrollSource.UserInput) {
                    reader.onScroll(-consumed.y, scroll.value, scroll.maxValue)
                    if (consumed.y != 0f) readingChange++
                }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(mayHideChrome, scroll.value == 0, scroll.maxValue > hideDistance) {
        if (!mayHideChrome || scroll.value == 0 || scroll.maxValue <= hideDistance) reader.reveal()
    }
    val hideChrome = mayHideChrome && reader.hidden
    suspend fun saveReadingPosition() {
        val id = noteId ?: return
        if (!restoredPosition || readingChange == savedChange) return
        val change = readingChange
        val layout = bodyMetrics
        val position = if (longEnough && scroll.value > 0 && hasGeometry && layoutMatches && layout != null) {
            val visibleTop = viewportTop + if (hideChrome) 0f else topBarHeight
            val y = (visibleTop + scroll.value - bodyTopInContent).coerceAtLeast(0f)
            val firstLine = layout.getLineForVerticalPosition(y)
            NoteReadingPosition.capture(content, layout.getLineStart(firstLine))
        } else null
        try {
            settingsRepository.setReadingPosition(id, position?.encode())
            savedChange = change
        } catch (_: IOException) {
            // A local reading preference must never block leaving the editor.
        }
    }

    LaunchedEffect(readingChange, editing, restoredPosition) {
        if (restoredPosition && !editing && readingChange != savedChange) {
            delay(450)
            saveReadingPosition()
        }
    }

    val saveAndReturn: () -> Unit = {
        if (ready && !readOnly) {
            history.finishComposition()
            applyHistory()
        }
        scope.launch {
            saveReadingPosition()
            viewModel.flush(onBack)
        }
    }
    BackHandler(onBack = saveAndReturn)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        scope.launch { saveReadingPosition() }
        viewModel.flush()
    }

    val motion = LocalMotion.current
    val visibility by animateFloatAsState(
        if (hideChrome) 0f else 1f, motion.tween(150), label = "noteReadingChrome"
    )
    val travel = with(density) { 8.dp.toPx() }
    var footerHeight by remember { mutableIntStateOf(0) }
    val chromeSemantics = if (hideChrome) Modifier.clearAndSetSemantics { hideFromAccessibility() } else Modifier

    val menuItems = listOfNotNull(
        noteId?.takeIf { preferences != null && ready }?.let { id ->
            NoteMenuItem(if (readOnly) "解除只读" else "锁定为只读", Icons.Outlined.Lock) {
                focusManager.clearFocus()
                keyboard?.hide()
                editing = false
                titleExpanded = false
                viewModel.flush {
                    scope.launch { settingsRepository.setNoteReadOnly(id, !readOnly) }
                }
            }
        },
        NoteMenuItem("添加标签", Icons.Outlined.Add) { showTagDialog = true },
        NoteMenuItem("移动到文件夹", Icons.Outlined.Folder) { showFolderPicker = true },
        NoteMenuItem(if (isArchived) "取消归档" else "归档", if (isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive) {
            viewModel.setArchived(!isArchived)
        },
        NoteMenuItem("转为待办", Icons.Outlined.Add) {
            viewModel.convertToTodo { todoId -> onTodoCreated(todoId) }
        },
        NoteMenuItem("移入回收站", Icons.Outlined.Delete, destructive = true) { confirmDelete = true }
    )

    val liveTopGlass = LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS &&
        LocalVisualCapabilities.current.liquidGlass
    val topBackdrop = rememberBackdropState()
    Scaffold(
        snackbarHost = { SnackbarHost(saveMessages, Modifier.imePadding().padding(bottom = toolbarSpace)) }
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).onGloballyPositioned {
                viewportTop = it.localToRoot(Offset.Zero).y
            }
        ) {
            // Only the paper and scrollable content are recorded. Glass and controls
            // are drawn as siblings above it, never inside their own source layer.
            Box(Modifier.fillMaxSize().then(
                if (liveTopGlass && (visibility > 0f || showKeyboardToolbar)) Modifier.backdropSource(topBackdrop) else Modifier
            ).background(MaterialTheme.colorScheme.background)) {
            Column(
                modifier = Modifier.fillMaxSize().imePadding()
                    .onSizeChanged { viewportHeight = it.height }.nestedScroll(readingScroll)
                    .drawWithContent {
                        val bottom = (size.height - (if (imeVisible) 0 else footerHeight) * visibility)
                            .coerceIn(0f, size.height)
                        clipRect(bottom = bottom) { this@drawWithContent.drawContent() }
                    }
                    .verticalScroll(scroll).padding(horizontal = bodyLayout.horizontalPaddingDp.dp)
            ) {
            Spacer(Modifier.height(64.dp))
            // The list marks a coloured note with a bar on its card; mirror that here so
            // the mark is visible while reading or editing, not only once the palette is
            // opened. Previously the editor showed no sign of the colour at all.
            if (showColorMark) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .width(32.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colorMark)
                )
                Spacer(Modifier.height(12.dp))
            }

            if (showColors) {
                NoteColorPickerRow(current = color, onPick = { viewModel.setColor(it); showColors = false })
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

            if (!firstLineTitle && title.isEmpty() && editing && !titleExpanded) {
                TextButton(onClick = { titleExpanded = true }) {
                    Text("＋ 添加标题", style = MaterialTheme.typography.labelMedium)
                }
            }
            fun focusBody() {
                if (!readOnly && ready && history.fields.title.composition == null) {
                    history.breakGroup()
                    bodyFocus.requestFocus()
                    keyboard?.show()
                }
            }

            if (!firstLineTitle && (title.isNotEmpty() || editing && titleExpanded)) BasicTextField(
                value = history.fields.title,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusBody() }),
                readOnly = readOnly || !ready,
                onValueChange = {
                    history.updateTitle(it)
                    if (it.composition == null) viewModel.onTitleChange(it.text)
                },
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().focusRequester(titleFocus).onPreviewKeyEvent {
                    if (it.type == KeyEventType.KeyDown && (it.key == Key.Enter || it.key == Key.NumPadEnter) &&
                        !readOnly && ready && history.fields.title.composition == null) {
                        focusBody()
                        true
                    } else false
                }.onFocusChanged {
                    if (it.isFocused && !readOnly && ready) {
                        history.breakGroup()
                        titleExpanded = true
                        editing = true
                    }
                },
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

            LaunchedEffect(titleExpanded) {
                if (titleExpanded && title.isEmpty() && !firstLineTitle && editing) {
                    titleFocus.requestFocus()
                    keyboard?.show()
                }
            }

            // 设置 · 编辑页显示日期. Sits under the title so the metadata reads as part of
            // the note rather than as chrome.
            Spacer(Modifier.height(4.dp))
            Text(
                text = noteDateLabel(settings.noteDateDisplay, createdAt, updatedAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))

            BasicTextField(
                value = history.fields.body,
                onTextLayout = { bodyMetrics = it },
                readOnly = readOnly || !ready,
                visualTransformation = presentation,
                onValueChange = { input ->
                    if (!readOnly && ready) {
                        val before = history.fields.body
                        val value = applyNoteInput(before, input)
                        val structural = value.text != input.text
                        if (structural) history.breakGroup()
                        history.updateBody(value)
                        if (structural) history.breakGroup()
                        val changed = value.text != before.text
                        if (changed && value.selection.collapsed) bodyInputChange++
                        if (value.composition == null) viewModel.onContentChange(value.text)
                    } else {
                        // Reading/locked notes still support native text selection.
                        history.updateBody(history.fields.body.copy(selection = input.selection))
                    }
                },
                textStyle = bodyStyle,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned {
                        bodyTopInContent = it.localToRoot(Offset.Zero).y + scroll.value
                    }
                    .noteDividerLines({ bodyMetrics }, { history.fields.body }, listBodyColor.copy(alpha = 0.48f))
                    .then(
                        if (!readOnly && ready) Modifier.noteChecklistTap(
                            key = history,
                            isAllowed = { !readOnly && ready && !scroll.isScrollInProgress },
                            value = { history.fields.body },
                            layout = { bodyMetrics },
                            scrollPosition = { scroll.value },
                            onTap = { marker, expectedText ->
                                val current = history.fields.body
                                if (!scroll.isScrollInProgress && current.text == expectedText &&
                                    current.composition == null
                                ) applyBodyToolEdit(revealCaret = false) { it.toggleChecklistAt(marker) }
                            },
                            onDivider = { start, end ->
                                if (!readOnly && ready && !scroll.isScrollInProgress) {
                                    val current = history.fields.body
                                    val last = current.text.length
                                    history.breakGroup()
                                    history.updateBody(
                                        current.copy(
                                            selection = androidx.compose.ui.text.TextRange(
                                                start.coerceIn(0, last),
                                                end.coerceIn(0, last)
                                            ),
                                            composition = null
                                        )
                                    )
                                    editing = true
                                    bodyFocus.requestFocus()
                                    keyboard?.show()
                                }
                            }
                        ) else Modifier
                    )
                    .focusRequester(bodyFocus)
                    .onFocusChanged {
                        bodyFocused = it.isFocused
                        if (it.isFocused && !readOnly && ready) {
                            history.breakGroup()
                            editing = true
                        }
                    }
                    .defaultMinSize(minHeight = with(density) {
                        if (fittingBody) {
                            // The field and its trailing caret room share the same height budget.
                            (bodyBudgetPx - spacerBasePx - tailPx).coerceAtLeast(0).toDp()
                        } else {
                            maxOf(320.dp, (viewportHeight - topBarHeight).coerceAtLeast(0f).toDp() - 100.dp)
                        }
                    }),
                decorationBox = { inner ->
                    if (content.isEmpty()) {
                        Text(
                            text = "开始记录…",
                            style = bodyStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                    inner()
                }
            )
            Spacer(Modifier.height(12.dp + toolbarSpace + with(density) { (if (imeVisible) tailPx else footerHeight).toDp() }))
            }
            }
            // A transparent layout row only: it has no painted plate, divider, or
            // pointer handler. The gaps pass touch through to the scrolled page.
            if (visibility > 0f) Row(
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    .then(chromeSemantics).graphicsLayer {
                        alpha = visibility
                        translationY = -(1f - visibility) * travel
                    }.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val backdrop = if (liveTopGlass) topBackdrop else null
                NoteEditorCapsule(liveBackdrop = backdrop) {
                    IconButton(onClick = saveAndReturn, enabled = !hideChrome) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                }
                if (!editing && longEnough) {
                    NoteEditorCapsule(liveBackdrop = backdrop) {
                        IconButton(enabled = !hideChrome, onClick = {
                            scope.launch {
                                reader.reveal()
                                scroll.scrollTo(0)
                                readingChange++
                                saveReadingPosition()
                            }
                        }) {
                            Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "回到开头")
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                NoteEditorCapsule(liveBackdrop = backdrop) {
                    Row {
                        if (editing && imeVisible && !readOnly) {
                            IconButton(enabled = !hideChrome && history.canUndo, onClick = { history.undo(); applyHistory() }) {
                                Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "撤销")
                            }
                            IconButton(enabled = !hideChrome && history.canRedo, onClick = { history.redo(); applyHistory() }) {
                                Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "重做")
                            }
                            IconButton(onClick = done, enabled = !hideChrome && saveState != NoteEditorViewModel.SaveState.SAVING) {
                                Icon(Icons.Outlined.Check, contentDescription = "完成")
                            }
                        } else {
                            IconButton(onClick = viewModel::togglePin, enabled = !hideChrome) {
                                Icon(
                                    Icons.Outlined.PushPin,
                                    contentDescription = if (isPinned) "取消置顶" else "置顶",
                                    tint = if (isPinned) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { showColors = !showColors }, enabled = !hideChrome) {
                                Icon(
                                    Icons.Outlined.Palette,
                                    contentDescription = if (hasColor) "颜色标记（已设置）" else "颜色标记",
                                    tint = if (showColorMark) colorMark else LocalContentColor.current
                                )
                            }
                        }
                    }
                }
                NoteEditorCapsule(liveBackdrop = backdrop) {
                    NoteOverflowMenu(items = menuItems, enabled = !hideChrome, preserveIme = editing)
                }
            }
            if (showKeyboardToolbar) {
                NoteKeyboardToolbar(
                    liveBackdrop = if (liveTopGlass) topBackdrop else null,
                    value = history.fields.body,
                    expanded = toolbarExpanded,
                    onExpandedChange = {
                        toolbarExpanded = it
                        toolbarAutoExpanded = false
                        if (!it && !history.fields.body.selection.collapsed) toolbarManualCollapsed = true
                    },
                    onEdit = { newValue ->
                        toolbarAutoExpanded = false
                        applyBodyToolEdit { newValue }
                    },
                    dock = toolbarDock,
                    modifier = Modifier.fillMaxSize().imePadding().padding(top = 64.dp)
                )
            }
            if (!imeVisible) Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .onSizeChanged { footerHeight = it.height }
                    .then(chromeSemantics)
                    .graphicsLayer {
                        alpha = visibility
                        translationY = (1f - visibility) * travel
                    }
                    .padding(horizontal = bodyLayout.horizontalPaddingDp.dp)
            ) {
                NoteEditorFooter(
                    folderName = currentFolderName,
                    title = title,
                    content = content,
                    enabled = !hideChrome,
                    onChooseFolder = { showFolderPicker = true }
                )
            }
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
                viewModel.delete(onBack)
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


private fun applyHistoryToModel(history: NoteEditHistory, viewModel: NoteEditorViewModel) {
    viewModel.onTitleChange(history.fields.title.text)
    viewModel.onContentChange(history.fields.body.text)
}
