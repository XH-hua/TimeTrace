package com.timetrace.feature.note

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.PersistableBundle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.repository.TagRepository
import com.timetrace.core.data.settings.AppSettings
import com.timetrace.core.data.settings.NoteDateDisplay
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.AccentTextButton
import com.timetrace.core.ui.components.AppAlertDialog
import com.timetrace.core.ui.components.AppMessageOverlay
import com.timetrace.core.ui.components.ConfirmDialog
import com.timetrace.core.ui.components.FloatingCapsule as NoteEditorCapsule
import com.timetrace.core.ui.theme.KyantGlassRole
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.LocalPageBackdrop
import com.timetrace.core.ui.theme.LocalVisualCapabilities
import com.timetrace.core.ui.theme.LocalVisualSpec
import com.timetrace.core.ui.theme.VisualStyle
import com.timetrace.core.ui.theme.backdropSource
import com.timetrace.core.ui.theme.decoratePage
import com.timetrace.core.ui.theme.rememberBackdropState
import com.timetrace.core.ui.theme.resolveNoteColorMark
import com.timetrace.core.ui.theme.tierPaper
import com.timetrace.core.ui.util.rememberViewModel
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    noteRepository: NoteRepository,
    @Suppress("UNUSED_PARAMETER") tagRepository: TagRepository,
    folderRepository: FolderRepository,
    settingsRepository: SettingsRepository,
    noteId: String?,
    initialFolderId: String? = null,
    searchBodyOffset: Int? = null,
    onBack: () -> Unit,
    onConvert: ((String, () -> Unit) -> Unit)? = null,
) {
    val viewModel = rememberViewModel(key = noteId ?: "new-note") {
        NoteEditorViewModel(
            noteRepository,
            folderRepository,
            noteId,
            initialFolderId
        )
    }
    val ready by viewModel.ready.collectAsStateWithLifecycle()
    EditorCore(viewModel, settingsRepository, ready, onBack, searchBodyOffset, onConvert)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EditorCore(
    viewModel: EditorModel,
    settingsRepository: SettingsRepository,
    ready: Boolean,
    onBack: () -> Unit,
    searchBodyOffset: Int? = null,
    onConvert: ((String, () -> Unit) -> Unit)? = null,
) {
    val publicEditor = viewModel as? NoteEditorViewModel
    val privateEditor = viewModel as? PrivateEditorViewModel
    val noteId = viewModel.preferenceId
    val context = LocalContext.current
    val title by viewModel.title.collectAsStateWithLifecycle()
    val content by viewModel.content.collectAsStateWithLifecycle()
    val isPinned by viewModel.isPinned.collectAsStateWithLifecycle()
    val isArchived by viewModel.isArchived.collectAsStateWithLifecycle()
    val color by viewModel.color.collectAsStateWithLifecycle()
    val saveState by viewModel.saveState.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val folderId by viewModel.folderId.collectAsStateWithLifecycle()
    val createdAt by viewModel.createdAt.collectAsStateWithLifecycle()
    val updatedAt by viewModel.updatedAt.collectAsStateWithLifecycle()
    val preferences by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
    val settings = preferences ?: AppSettings()
    val readOnly = noteId != null && (preferences == null || noteId in settings.readOnlyNoteIds)
    val focusManager = LocalFocusManager.current
    val measures = remember { BodyMeasures() }
    val titleFocus = remember { FocusRequester() }
    var editing by remember { mutableStateOf(false) }
    var pendingLink by remember(noteId) { mutableStateOf<Triple<DetectedLink, Int, Int>?>(null) }
    var titleExpanded by remember { mutableStateOf(false) }
    val imeVisible = WindowInsets.isImeVisible
    var imeWasVisible by remember { mutableStateOf(false) }
    val history = remember(viewModel, ready) { NoteEditHistory(viewModel.title.value, viewModel.content.value) }
    val firstLineTitle = settings.firstLineAsTitle && history.fields.title.text.isEmpty()
    fun applyHistory() {
        val fields = history.fields
        if (ready && !readOnly && fields.title.composition == null && fields.composition == null) {
            viewModel.onTitleChange(fields.title.text)
            viewModel.onContentChange(fields.source)
        }
    }
    fun finishInput() {
        history.finishEditing()
        applyHistory()
    }
    var focusRequest by remember { mutableIntStateOf(0) }
    fun requestField() { focusRequest++ }
    LaunchedEffect(imeVisible) {
        if (imeVisible) {
            imeWasVisible = true
        } else if (imeWasVisible) {
            imeWasVisible = false
            finishInput()
            focusManager.clearFocus()
            editing = false
            titleExpanded = false
        }
    }
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    var focusRequested by rememberSaveable(noteId) { mutableStateOf(false) }
    LaunchedEffect(focusRequest) {
        if (focusRequest == 0 || readOnly || !ready) return@LaunchedEffect
        val target = history.fields
        withFrameNanos { }
        if (target.inTitle != history.fields.inTitle || target.doc.current.id != history.fields.doc.current.id)
            return@LaunchedEffect
        if (target.inTitle) {
            if (firstLineTitle || !editing) return@LaunchedEffect
            titleFocus.requestFocus()
        } else measures.rows[target.doc.current.id]?.requester?.requestFocus()
        keyboard?.show()
    }
    LaunchedEffect(noteId, preferences != null, ready) {
        if (publicEditor != null && noteId == null && ready && preferences != null && !focusRequested) {
            focusRequested = true
            requestField()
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
    val presentation = remember(titleSpan, firstLineTitle) {
        if (!firstLineTitle) VisualTransformation.None else VisualTransformation { text ->
            TransformedText(buildAnnotatedString {
                append(text)
                addStyle(titleSpan, 0, text.text.substringBefore('\n').length)
            }, OffsetMapping.Identity)
        }
    }

    val done: () -> Unit = {
        finishInput()
        viewModel.flush {
            focusManager.clearFocus()
            keyboard?.hide()
            editing = false
            titleExpanded = false
        }
    }

    val colorMark = resolveNoteColorMark(color.raw)
    val hasColor = !color.isNone
    val currentFolderName = folders.firstOrNull { it.id == folderId }?.name
    // 设置 · 编辑页显示颜色标记. Off means the colour only shows on the list card.
    val showColorMark = hasColor && settings.showNoteColorInEditor

    var showCustomColorDialog by remember(viewModel, readOnly) { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    var confirmMakePublic by remember { mutableStateOf(false) }
    val scroll = if (privateEditor != null) remember { ScrollState(0) } else rememberScrollState()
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
    LaunchedEffect(privateEditor) {
        privateEditor?.messages?.collect { saveMessages.showSnackbar(it) }
    }
    LaunchedEffect(saveState) {
        when (saveState) {
            SaveState.FAILED -> {
                val action = saveMessages.showSnackbar("保存失败，修改仍在编辑器中", "重试", duration = SnackbarDuration.Indefinite)
                if (action == SnackbarResult.ActionPerformed) viewModel.flush()
            }
            SaveState.SAVING -> saveMessages.showSnackbar("保存中…", duration = SnackbarDuration.Indefinite)
            SaveState.SAVED -> saveMessages.showSnackbar("已保存", duration = SnackbarDuration.Short)
            SaveState.IDLE -> Unit
        }
    }
    var viewportTop by remember { mutableStateOf(Float.NaN) }
    var bodyTopInContent by remember { mutableStateOf(Float.NaN) }
    val topBarHeight = with(density) { 64.dp.toPx() }
    var naturalBodyPx by remember { mutableIntStateOf(0) }
    val doc = history.fields.doc
    val fittingBody = bodyFocused && editing && !readOnly
    val bodyBudgetPx = (viewportHeight - (bodyTopInContent - viewportTop))
        .takeIf { it.isFinite() }?.toInt()?.coerceAtLeast(0) ?: 0
    val spacerBasePx = with(density) { (12.dp + toolbarSpace).roundToPx() }
    val desiredTailPx = with(density) { inputTail.roundToPx() }
    val tailPx = if (fittingBody && !settings.noteTypewriter && naturalBodyPx > 0 &&
        naturalBodyPx <= bodyBudgetPx - spacerBasePx) {
        minOf(desiredTailPx, bodyBudgetPx - spacerBasePx - naturalBodyPx)
    } else desiredTailPx

    val toolbarDock = remember(noteId) { NoteToolbarDock() }
    var rememberedKind by remember(viewModel) { mutableStateOf(ListKind.CHECK) }
    var rememberedStamp by remember(viewModel) { mutableStateOf(DateStampKind.DATE_TIME) }
    fun bodyChanged(refocus: Boolean, reveal: Boolean) {
        applyHistory()
        if (refocus) requestField()
        if (reveal) bodyInputChange++
    }
    fun applyBodyToolEdit(action: BlockDoc.() -> BlockDoc) {
        if (!ready || readOnly) return
        toolbarAutoExpanded = false
        history.transform(action)
        bodyChanged(true, true)
    }

    var restoredPosition by remember(noteId, searchBodyOffset) { mutableStateOf(noteId == null) }
    var readingChange by remember(noteId) { mutableIntStateOf(0) }
    var savedChange by remember(noteId) { mutableIntStateOf(0) }
    val hasGeometry = viewportTop.isFinite() && bodyTopInContent.isFinite()
    val longEnough = scroll.maxValue != Int.MAX_VALUE &&
        scroll.maxValue > with(density) { 56.dp.toPx() }
    val layoutMatches = history.fields.source == content && measures.ready(doc)
    LaunchedEffect(bodyInputChange) {
        if (bodyInputChange == 0 || !imeVisible || readOnly || scroll.isScrollInProgress) {
            return@LaunchedEffect
        }
        withFrameNanos { }
        val value = history.fields.body
        val row = measures.rows[history.fields.doc.current.id] ?: return@LaunchedEffect
        val layout = row.layout ?: return@LaunchedEffect
        if (!value.selection.collapsed || layout.layoutInput.text.text != value.text ||
            scroll.isScrollInProgress || !row.top.isFinite() || !viewportTop.isFinite()) return@LaunchedEffect
        val caret = layout.getCursorRect(value.selection.start)
        val target = if (settings.noteTypewriter) {
            row.top - viewportTop + caret.center.y - (viewportHeight + topBarHeight) / 2
        } else {
            val lowerLimit = viewportHeight - 2f * lineHeightPx - with(density) { toolbarSpace.toPx() }
            if (lowerLimit <= topBarHeight) return@LaunchedEffect
            maxOf(scroll.value.toFloat(), row.top - viewportTop + caret.bottom - lowerLimit)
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
        val destination = if (requested != null && requested > 0 && requested in content.indices &&
            history.fields.doc === doc && measures.ready(doc)) {
            (measures.topAt(doc.atSource(content, requested)) - viewportTop - topBarHeight).roundToInt()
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
        if (publicEditor?.converted == true || !restoredPosition || readingChange == savedChange) return
        val change = readingChange
        val position = if (longEnough && scroll.value > 0 && hasGeometry && layoutMatches) {
            val visibleTop = viewportTop + if (hideChrome) 0f else topBarHeight
            NoteReadingPosition.capture(content, measures.visibleOffset(doc, content, visibleTop + scroll.value))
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
            finishInput()
        }
        scope.launch {
            saveReadingPosition()
            viewModel.flush(onBack)
        }
    }
    BackHandler(onBack = saveAndReturn)
    // Observe the Activity directly for private notes so sealing precedes VaultAutoLock.
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val stopOwner = if (privateEditor != null) findActivity(context) as? androidx.lifecycle.LifecycleOwner else null
    LifecycleEventEffect(Lifecycle.Event.ON_STOP, lifecycleOwner = stopOwner ?: owner) {
        finishInput()
        if (privateEditor != null) {
            pendingLink = null
            privateEditor.onStop()
            history.clear()
        } else {
            viewModel.flush()
            scope.launch { saveReadingPosition() }
        }
    }

    val motion = LocalMotion.current
    val visibility by animateFloatAsState(
        if (hideChrome) 0f else 1f, motion.tween(150), label = "noteReadingChrome"
    )
    val travel = with(density) { 8.dp.toPx() }
    var footerHeight by remember { mutableIntStateOf(0) }
    val chromeSemantics = if (hideChrome) Modifier.clearAndSetSemantics { hideFromAccessibility() } else Modifier

    fun fullText(): String {
        val fields = history.fields
        return listOf(fields.title.text, fields.source).filter { it.isNotEmpty() }.joinToString("\n")
    }
    fun copyText(text: String) {
        val clip = ClipData.newPlainText("备忘录", text)
        if (privateEditor != null) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
        }
        context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(clip)
    }
    val canEditChecked = !readOnly && doc.hasCheckedItems()
    val menuItems = listOfNotNull(
        noteId?.takeIf { preferences != null && ready }?.let { id ->
            NoteMenuItem(if (readOnly) "解除只读" else "锁定为只读", Icons.Outlined.Lock) {
                finishInput()
                focusManager.clearFocus()
                keyboard?.hide()
                editing = false
                titleExpanded = false
                viewModel.flush {
                    scope.launch { settingsRepository.setNoteReadOnly(id, !readOnly) }
                }
            }
        },
        if (canEditChecked) NoteMenuItem("清除已完成项", Icons.Outlined.DeleteSweep) {
            applyBodyToolEdit { clearCheckedItems() }
        } else null,
        if (canEditChecked) NoteMenuItem("全部取消勾选", Icons.Outlined.CheckBoxOutlineBlank) {
            applyBodyToolEdit { uncheckAll() }
        } else null,
        publicEditor?.let {
            NoteMenuItem("分享文本", Icons.Outlined.Share) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, fullText())
                }
                context.startActivity(Intent.createChooser(intent, "分享备忘"))
            }
        },
        NoteMenuItem("复制全文", Icons.Outlined.ContentCopy) {
            copyText(fullText())
        },
        NoteMenuItem("移动到文件夹", Icons.Outlined.Folder) { showFolderPicker = true },
        NoteMenuItem(if (isArchived) "取消归档" else "归档", if (isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive) {
            viewModel.setArchived(!isArchived)
        },
        publicEditor?.takeIf { onConvert != null }?.let { editor ->
            NoteMenuItem("设为私密", Icons.Outlined.Lock) {
                finishInput()
                editor.flush {
                    onConvert?.invoke(editor.id) {
                        editor.onConverted()
                        history.clear()
                    }
                }
            }
        },
        privateEditor?.let {
            NoteMenuItem("取消私密", Icons.Outlined.Lock, destructive = true) { confirmMakePublic = true }
        },
        NoteMenuItem("移入回收站", Icons.Outlined.Delete, destructive = true) { confirmDelete = true }
    )

    val liveTopGlass = LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS &&
        LocalVisualCapabilities.current.liquidGlass
    val topBackdrop = rememberBackdropState().takeIf { liveTopGlass }
    com.timetrace.core.ui.theme.RegisterPageBackdrop(topBackdrop.takeIf { privateEditor == null })
    CompositionLocalProvider(LocalPageBackdrop provides topBackdrop.takeIf { privateEditor == null }) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                AppMessageOverlay(
                    saveMessages,
                    bottomInset = toolbarSpace,
                    modifier = Modifier.navigationBarsPadding().imePadding()
                )
            }
        ) { _ ->
            Box(Modifier.fillMaxSize()) {
                // Only the paper and scrollable content are recorded. Glass and controls
                // are drawn as siblings above it, never inside their own source layer.
                Box(Modifier.fillMaxSize().then(
                    if (topBackdrop != null && (visibility > 0f || showKeyboardToolbar)) Modifier.backdropSource(topBackdrop) else Modifier
                ).tierPaper().decoratePage()) {
                    Box(
                        Modifier.fillMaxSize()
                            .windowInsetsPadding(ScaffoldDefaults.contentWindowInsets)
                            .onGloballyPositioned { viewportTop = it.localToRoot(Offset.Zero).y }
                    ) {
                Column(
                    modifier = Modifier.fillMaxSize().imePadding()
                        .onSizeChanged { viewportHeight = it.height }.nestedScroll(readingScroll)
                        .then(if (liveTopGlass) Modifier else Modifier.drawWithContent {
                            val bottom = (size.height - (if (imeVisible) 0 else footerHeight) * visibility)
                                .coerceIn(0f, size.height)
                            clipRect(bottom = bottom) { this@drawWithContent.drawContent() }
                        })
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

                if (!firstLineTitle && title.isEmpty() && editing && !titleExpanded) {
                    AccentTextButton(onClick = { titleExpanded = true }) {
                        Text("＋ 添加标题", style = MaterialTheme.typography.labelMedium)
                    }
                }
                fun focusBody() {
                    if (!readOnly && ready && history.fields.title.composition == null) {
                        history.selectBlock(0)
                        requestField()
                    }
                }

                if (!firstLineTitle && (title.isNotEmpty() || editing && titleExpanded)) BasicTextField(
                    value = history.fields.title,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusBody() }),
                    readOnly = readOnly || !ready,
                    onValueChange = {
                        history.updateTitle(it)
                        applyHistory()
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
                            history.selectTitle()
                            applyHistory()
                            titleExpanded = true
                            editing = true
                        }
                    },
                    decorationBox = { inner ->
                        if (history.fields.title.text.isEmpty()) {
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

                if (settings.noteDateDisplay != NoteDateDisplay.NONE) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = noteDateLabel(settings.noteDateDisplay, createdAt, updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                }

                Column(Modifier.fillMaxWidth().onSizeChanged { naturalBodyPx = it.height }
                    .onGloballyPositioned { bodyTopInContent = it.localToRoot(Offset.Zero).y + scroll.value }) {
                    BlockEditorBody(
                        history, measures, bodyStyle, presentation, readOnly || !ready, scroll,
                        onFocus = { focused ->
                            bodyFocused = focused
                            if (focused && ready && !readOnly) {
                                editing = true
                                applyHistory()
                            }
                        },
                        onChange = ::bodyChanged,
                        readingMode = !editing,
                        onLinkClick = { link, blockIdx, offset -> pendingLink = Triple(link, blockIdx, offset) }
                    )
                }
                val reserve = when {
                    imeVisible -> 12.dp + toolbarSpace + with(density) { tailPx.toDp() }
                    else -> with(density) { footerHeight.toDp() } + if (liveTopGlass) 8.dp else 12.dp
                }
                val blank = with(density) { (bodyBudgetPx - naturalBodyPx).coerceAtLeast(0).toDp() }
                Spacer(Modifier.fillMaxWidth().height(maxOf(reserve, blank))
                    .clickable(
                        enabled = ready && !readOnly,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = "从末尾续写"
                    ) {
                        history.selectBlock(history.fields.doc.blocks.lastIndex)
                        history.transform { endOfBody() }
                        bodyChanged(true, true)
                    })
                }
                    }
                }
                // A transparent layout row only: it has no painted plate, divider, or
                // pointer handler. The gaps pass touch through to the scrolled page.
                Box(Modifier.fillMaxSize().windowInsetsPadding(ScaffoldDefaults.contentWindowInsets)) {
                if (visibility > 0f) com.timetrace.core.ui.components.FloatingTopRow(
                    modifier = Modifier.align(Alignment.TopCenter).then(chromeSemantics).graphicsLayer {
                        alpha = visibility
                        translationY = -(1f - visibility) * travel
                    }
                ) {
                    NoteEditorCapsule(liveBackdrop = topBackdrop, role = KyantGlassRole.FLOATING_BUTTON, draggable = true) {
                        IconButton(onClick = saveAndReturn, enabled = !hideChrome) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                        }
                    }
                    if (!editing && longEnough) {
                        NoteEditorCapsule(liveBackdrop = topBackdrop, role = KyantGlassRole.FLOATING_BUTTON, draggable = true) {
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
                    NoteEditorCapsule(liveBackdrop = topBackdrop) {
                        Row {
                            if (editing && imeVisible && !readOnly) {
                                IconButton(enabled = !hideChrome && history.canUndo, onClick = { history.undo(); bodyChanged(true, true) }) {
                                    Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "撤销")
                                }
                                IconButton(enabled = !hideChrome && history.canRedo, onClick = { history.redo(); bodyChanged(true, true) }) {
                                    Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "重做")
                                }
                                IconButton(onClick = done, enabled = !hideChrome && saveState != SaveState.SAVING) {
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
                                NoteColorPickerMenu(
                                    current = color,
                                    recentCustomColors = if (privateEditor != null) emptyList() else settings.recentCustomNoteColors,
                                    enabled = !hideChrome && !readOnly,
                                    secure = privateEditor != null,
                                    liveBackdrop = topBackdrop,
                                    onPick = viewModel::setColor,
                                    onOpenCustomPicker = { showCustomColorDialog = true }
                                )
                            }
                        }
                    }
                    NoteEditorCapsule(liveBackdrop = topBackdrop, role = KyantGlassRole.FLOATING_BUTTON, draggable = true) {
                        NoteOverflowMenu(
                            items = menuItems,
                            enabled = !hideChrome,
                            preserveIme = editing,
                            secure = privateEditor != null,
                            liveBackdrop = topBackdrop
                        )
                    }
                }
                if (showKeyboardToolbar) {
                    NoteKeyboardToolbar(
                        liveBackdrop = topBackdrop,
                        activeKind = doc.current.kind,
                        activeHeading = doc.current is HeadingItem,
                        activeQuote = doc.current is QuoteItem,
                        onHeading = { applyBodyToolEdit { toggleHeading() } },
                        onQuote = { applyBodyToolEdit { toggleQuote() } },
                        rememberedKind = rememberedKind,
                        onList = { kind ->
                            rememberedKind = kind
                            applyBodyToolEdit { toggleList(kind) }
                        },
                        onDivider = { applyBodyToolEdit { insertDivider() } },
                        rememberedStamp = rememberedStamp,
                        onInsertStamp = { kind ->
                            rememberedStamp = kind
                            val now = System.currentTimeMillis()
                            val formatted = when (kind) {
                                DateStampKind.DATE_TIME -> TimeUtils.formatDateTime(now)
                                DateStampKind.DATE -> TimeUtils.formatDate(now)
                                DateStampKind.TIME -> TimeUtils.formatTime(now)
                            }
                            applyBodyToolEdit { insertText(formatted) }
                        },
                        expanded = toolbarExpanded,
                        onExpandedChange = {
                            toolbarExpanded = it
                            toolbarAutoExpanded = false
                            if (!it && !history.fields.body.selection.collapsed) toolbarManualCollapsed = true
                        },
                        dock = toolbarDock,
                        modifier = Modifier.fillMaxSize().imePadding().padding(top = 64.dp)
                    )
                }
                if (!imeVisible && visibility > 0f) Box(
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
                        liveBackdrop = topBackdrop,
                        folderName = currentFolderName,
                        wordCount = doc.visibleCharCount(title),
                        enabled = !hideChrome,
                        onChooseFolder = { showFolderPicker = true }
                    )
                }
                }
            }
        }

        pendingLink?.let { (link, blockIdx, offset) ->
            val isUrl = link.kind == LinkKind.URL
            AppAlertDialog(
                secure = privateEditor != null,
                onDismissRequest = { pendingLink = null },
                title = { Text(if (isUrl) "打开链接" else "拨打电话") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text(link.raw)
                        if (privateEditor != null) {
                            Text("打开后将跳转至外部应用", Modifier.padding(top = 8.dp),
                                style = MaterialTheme.typography.labelSmall)
                        }
                    }
                },
                dismissButton = {
                    if (!readOnly) {
                        AccentTextButton(onClick = {
                            pendingLink = null
                            history.selectBlock(blockIdx)
                            history.transform { focus(blockIdx, offset) }
                            bodyChanged(true, true)
                        }) { Text("编辑") }
                    }
                    AccentTextButton(onClick = {
                        pendingLink = null
                        copyText(link.raw)
                    }) { Text("复制") }
                },
                confirmButton = {
                    AccentTextButton(onClick = {
                        pendingLink = null
                        val intent = Intent(if (isUrl) Intent.ACTION_VIEW else Intent.ACTION_DIAL, Uri.parse(link.uri))
                        try {
                            context.startActivity(intent)
                        } catch (_: ActivityNotFoundException) {
                            scope.launch { saveMessages.showSnackbar("未找到可打开此内容的应用") }
                        }
                    }) { Text(if (isUrl) "打开" else "拨号") }
                }
            )
        }

        if (showCustomColorDialog && !readOnly) {
            CustomNoteColorDialog(
                current = color,
                secure = privateEditor != null,
                onDismiss = { showCustomColorDialog = false },
                onConfirm = { picked ->
                    showCustomColorDialog = false
                    viewModel.setColor(picked)
                    if (privateEditor == null) {
                        scope.launch {
                            try {
                                settingsRepository.rememberCustomNoteColor(picked.raw)
                            } catch (_: IOException) {
                                saveMessages.showSnackbar("未能记录最近使用的颜色")
                            }
                        }
                    }
                }
            )
        }

        if (showFolderPicker) {
            FolderPickerDialog(
                secure = privateEditor != null,
                folders = folders,
                currentFolderId = folderId,
                onPick = { viewModel.setFolder(it); showFolderPicker = false },
                onDismiss = { showFolderPicker = false }
            )
        }

        if (confirmMakePublic && privateEditor != null) {
            ConfirmDialog(
                secure = true,
                title = "取消私密",
                message = "这条备忘会回到普通备忘列表，私密列表和隐私回收站里都不再有它。",
                confirmLabel = "取消私密",
                onConfirm = {
                    confirmMakePublic = false
                    finishInput()
                    privateEditor.makePublic(onBack)
                },
                onDismiss = { confirmMakePublic = false }
            )
        }
        if (confirmDelete) {
            val trash = if (privateEditor != null) "隐私回收站" else "回收站"
            ConfirmDialog(
                secure = privateEditor != null,
                title = "移入$trash",
                message = "这条备忘会被移到$trash，可以稍后恢复。",
                confirmLabel = "移入$trash",
                onConfirm = {
                    confirmDelete = false
                    finishInput()
                    viewModel.delete(onBack)
                },
                onDismiss = { confirmDelete = false }
            )
        }
    }
}

/** "创建于 … · 修改于 …" — which halves appear is 设置 · 编辑页显示日期. */
private fun noteDateLabel(display: NoteDateDisplay, createdAt: Long, updatedAt: Long): String =
    when (display) {
        NoteDateDisplay.NONE -> ""
        NoteDateDisplay.BOTH -> "创建于 " + TimeUtils.formatDateTime(createdAt) +
            " · 修改于 " + TimeUtils.formatDateTime(updatedAt)
        NoteDateDisplay.CREATED -> "创建于 " + TimeUtils.formatDateTime(createdAt)
        NoteDateDisplay.MODIFIED -> "修改于 " + TimeUtils.formatDateTime(updatedAt)
    }
