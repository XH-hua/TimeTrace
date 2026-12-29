package com.timetrace.feature.note

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.hardware.fingerprint.FingerprintManager
import android.os.Build
import android.os.CancellationSignal
import android.view.Window
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.components.AppAlertDialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.data.repository.PrivateNoteRepository
import com.timetrace.core.data.security.VaultRepository
import com.timetrace.core.data.security.VaultStatus
import com.timetrace.core.data.settings.NoteLayout
import com.timetrace.core.data.settings.NoteListTime
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.ui.components.AccentButton
import com.timetrace.core.ui.components.AccentTextButton
import com.timetrace.core.ui.components.AppSnackbarHost
import com.timetrace.core.ui.components.ConfirmDialog
import com.timetrace.core.ui.components.EmptyState
import com.timetrace.core.ui.components.FloatingBarGroup
import com.timetrace.core.ui.components.FloatingTopBar
import com.timetrace.core.ui.components.FrostedFab
import com.timetrace.core.ui.components.accentTextFieldColors
import com.timetrace.core.ui.components.appTopBarColors
import com.timetrace.core.ui.theme.LocalBottomBarInset
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.LocalThemeAccent
import com.timetrace.core.ui.theme.LocalVisualSpec
import com.timetrace.core.ui.theme.MotionDurations
import com.timetrace.core.ui.theme.VisualStyle
import com.timetrace.core.ui.theme.rememberBackdropState
import com.timetrace.core.ui.util.rememberViewModel
import javax.crypto.Cipher
import kotlinx.coroutines.launch

/** Matches the design doc: anything shorter is not worth a 200k-iteration PBKDF2 derivation. */
private const val MIN_PASSPHRASE_LENGTH = 8

private enum class PrivacyAction { MOVE, PUBLISH, TRASH, DELETE, EMPTY }

/**
 * The privacy page. Renders strictly from [VaultStatus]:
 *
 *  - NotConfigured: create a passphrase, then show the recovery code once;
 *  - Locked: passphrase, optional fingerprint, recovery-code reset — and *nothing* about the
 *    contents, not even how many memos exist;
 *  - Unlocked: the private list / trash, search, create, lock.
 *
 * FLAG_SECURE is raised for the whole time this screen is on screen; the recent-tasks thumbnail
 * and any screen capture go black, which is what stops a private memo leaking through the
 * app switcher.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(
    vault: VaultRepository,
    privateNotes: PrivateNoteRepository,
    settingsRepository: SettingsRepository,
    folderRepository: FolderRepository,
    onOpenNote: (String) -> Unit,
    onCreateNote: () -> Unit,
    onBack: () -> Unit
) {
    SecureWindowEffect()

    val viewModel = rememberViewModel {
        PrivacyViewModel(vault, privateNotes, settingsRepository, folderRepository)
    }
    val vaultState by viewModel.vaultState.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val recoveryCode by viewModel.recoveryCode.collectAsStateWithLifecycle()
    // The private list follows the same 设置 · 样式 knobs as 备忘录, so the two lists read as
    // one app instead of two different screens.
    val firstLineAsTitle by viewModel.firstLineAsTitle.collectAsStateWithLifecycle()
    val layout by viewModel.layout.collectAsStateWithLifecycle()
    val listTime by viewModel.listTime.collectAsStateWithLifecycle()
    val folderNames by viewModel.folderNames.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backdrop = rememberBackdropState()
    val context = LocalContext.current
    // Resolved once: BiometricPrompt needs the Activity, and a prompt built from a plain
    // Context throws. If this is not an Activity the fingerprint path is simply not offered.
    val activity = remember(context) { findActivity(context) }
    val biometricSupported = remember(context) { biometricsAvailable(context) }

    var recoveryUnlockOpen by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    val unlocked = vaultState.status == VaultStatus.Unlocked
    val closeSearch = {
        searchOpen = false
        viewModel.onQueryChange("")
    }
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    var selectedNoteIds by remember(unlocked, filter) { mutableStateOf(emptySet<String>()) }
    val selectionMode = selectedNoteIds.isNotEmpty()
    val selectedNotes = notes.filter { it.id in selectedNoteIds }
    val shouldPin = !selectedNotes.all { it.isPinned }
    var pendingAction by remember(unlocked, filter, selectedNoteIds) { mutableStateOf<PrivacyAction?>(null) }
    val clearSelection = { selectedNoteIds = emptySet<String>() }
    val pinSelection = {
        viewModel.setPinned(selectedNoteIds, shouldPin)
        clearSelection()
    }
    BackHandler(unlocked && searchOpen && !selectionMode, onBack = closeSearch)
    BackHandler(enabled = selectionMode, onBack = clearSelection)
    LaunchedEffect(notes) {
        selectedNoteIds = selectedNoteIds intersect notes.mapTo(mutableSetOf()) { it.id }
    }
    LaunchedEffect(unlocked) {
        if (!unlocked) {
            searchOpen = false
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    val startBiometricUnlock: () -> Unit = {
        val host = activity
        val cipher = vault.biometricCipher()
        when {
            host == null -> scope.launch { snackbarHostState.showSnackbar("无法使用指纹，请用口令解锁") }
            // biometricCipher() returns null when the Keystore key was invalidated (a new
            // fingerprint was enrolled, the screen lock was removed, the app was restored).
            cipher == null -> scope.launch { snackbarHostState.showSnackbar("指纹密钥已失效，请用口令解锁") }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                // The system prompt is its own window, which stops the Activity; the shell's
                // 0.9.1 "stopping means lock" rule would otherwise wipe the session key while
                // the prompt is still on screen and fail the unwrap that needs it.
                vault.beginAuthPrompt()
                authenticateWithBiometric(
                    activity = host,
                    cipher = cipher,
                    title = "解锁隐私备忘录",
                    onAuthenticated = { authenticated -> viewModel.unlockWithBiometric(authenticated) },
                    onUnavailable = { message -> scope.launch { snackbarHostState.showSnackbar(message) } },
                    onFinished = { vault.endAuthPrompt() }
                )
            }
            else -> scope.launch { snackbarHostState.showSnackbar("本机不支持指纹解锁，请用口令解锁") }
        }
    }

    val startBiometricEnrollment: () -> Unit = {
        val host = activity
        val cipher = vault.biometricEnrollmentCipher()
        when {
            host == null || !biometricSupported ->
                scope.launch { snackbarHostState.showSnackbar("本机暂不支持指纹解锁") }
            cipher == null ->
                scope.launch { snackbarHostState.showSnackbar("无法使用指纹，请确认系统已录入指纹") }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                vault.beginAuthPrompt()
                authenticateWithBiometric(
                    activity = host,
                    cipher = cipher,
                    title = "开启指纹解锁",
                    onAuthenticated = { authenticated ->
                        viewModel.completeBiometricEnrollment(authenticated)
                    },
                    onUnavailable = { message -> scope.launch { snackbarHostState.showSnackbar(message) } },
                    onFinished = { vault.endAuthPrompt() }
                )
            }
            else -> scope.launch { snackbarHostState.showSnackbar("本机暂不支持指纹解锁") }
        }
    }

    PrivacyScaffold(
        backdrop = backdrop,
        unlocked = unlocked,
        topBar = {
            Column {
                FloatingTopBar(
                    title = { Text("隐私备忘录") },
                    navigationIcon = {
                        IconButton(onClick = if (selectionMode) clearSelection else if (searchOpen) closeSearch else onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                        }
                    },
                    actions = if (!unlocked) null else if (selectionMode) ({
                        Text(
                            "已选 ${selectedNoteIds.size}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(start = 16.dp, end = 4.dp)
                        )
                        if (filter == PrivacyFilter.NOTES && selectedNoteIds.size == 1) {
                            NoteOverflowMenu(
                                secure = true,
                                description = "更多便签操作",
                                items = listOf(
                                    NoteMenuItem(if (shouldPin) "置顶" else "取消置顶", Icons.Outlined.PushPin, onClick = pinSelection),
                                    NoteMenuItem("取消私密", Icons.Outlined.LockOpen) {
                                        pendingAction = PrivacyAction.PUBLISH
                                    },
                                    NoteMenuItem("移动到文件夹", Icons.Outlined.Folder) {
                                        pendingAction = PrivacyAction.MOVE
                                    },
                                    NoteMenuItem("移入回收站", Icons.Outlined.Delete, destructive = true) {
                                        pendingAction = PrivacyAction.TRASH
                                    }
                                )
                            )
                        }
                        IconButton(onClick = clearSelection) {
                            Icon(Icons.Outlined.Close, contentDescription = "退出多选")
                        }
                    }) else ({
                        if (filter == PrivacyFilter.NOTES) {
                            IconButton(onClick = { if (searchOpen) closeSearch() else searchOpen = true }) {
                                if (searchOpen) Icon(Icons.Outlined.Close, contentDescription = "关闭搜索")
                                else Icon(Icons.Outlined.Search, contentDescription = "搜索私密备忘")
                            }
                        }
                        NoteOverflowMenu(
                            secure = true,
                            items = buildList {
                                add(NoteMenuItem("立即上锁", Icons.Outlined.Lock, onClick = viewModel::lock))
                                if (biometricSupported || vaultState.biometricEnabled) {
                                    add(NoteMenuItem(
                                        if (vaultState.biometricEnabled) "关闭指纹解锁" else "开启指纹解锁",
                                        Icons.Outlined.Fingerprint
                                    ) {
                                        if (vaultState.biometricEnabled) viewModel.disableBiometric()
                                        else startBiometricEnrollment()
                                    })
                                }
                                if (filter == PrivacyFilter.TRASH && notes.isNotEmpty()) {
                                    add(NoteMenuItem("清空回收站", Icons.Outlined.DeleteSweep, destructive = true) {
                                        pendingAction = PrivacyAction.EMPTY
                                    })
                                }
                            }
                        )
                    }),
                    colors = appTopBarColors().copy(containerColor = Color.Transparent)
                )
                if (unlocked) {
                    FloatingBarGroup {
                        GlassSegmentedSwitch(
                            options = listOf(
                                SegmentedOption(PrivacyFilter.NOTES, "备忘", Icons.Outlined.Edit),
                                SegmentedOption(PrivacyFilter.TRASH, "回收站", Icons.Outlined.Delete)
                            ),
                            selected = filter,
                            onSelect = {
                                if (it != filter) closeSearch()
                                viewModel.setFilter(it)
                            }
                        )
                        if (searchOpen && filter == PrivacyFilter.NOTES) {
                            PrivacySearchField(query, viewModel::onQueryChange, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            // Creating a memo only makes sense in the notes view; in the trash the FAB would
            // be a second way to do the same thing the empty state already explains.
            if (unlocked && !selectionMode && filter == PrivacyFilter.NOTES) {
                FrostedFab(
                    state = backdrop,
                    onClick = onCreateNote,
                    modifier = Modifier.padding(bottom = LocalBottomBarInset.current)
                        .semantics { contentDescription = "新建私密备忘" }
                ) { Icon(Icons.Outlined.Add, contentDescription = "新建私密备忘") }
            }
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().then(if (unlocked) Modifier else Modifier.padding(padding))) {
            when (vaultState.status) {
                VaultStatus.NotConfigured -> SetupPanel(
                    busy = busy,
                    onCreate = { passphrase -> viewModel.setup(passphrase) }
                )

                VaultStatus.Locked -> LockedPanel(
                    busy = busy,
                    biometricEnabled = vaultState.biometricEnabled && !vaultState.passphraseRequired,
                    biometricSupported = biometricSupported,
                    passphraseRequired = vaultState.passphraseRequired,
                    onUnlock = { passphrase -> viewModel.unlock(passphrase) },
                    onBiometric = startBiometricUnlock,
                    onRecovery = { recoveryUnlockOpen = true }
                )

                VaultStatus.Unlocked -> UnlockedBody(
                    waterfallState = viewModel.waterfallState,
                    listState = viewModel.listState,
                    compactState = viewModel.compactState,
                    topInset = padding.calculateTopPadding(),
                    notes = notes,
                    filter = filter,
                    query = query,
                    layout = layout,
                    firstLineAsTitle = firstLineAsTitle,
                    listTime = listTime,
                    folderNames = folderNames,
                    onOpenNote = onOpenNote,
                    selectedIds = selectedNoteIds,
                    onSelect = { selectedNoteIds = selectedNoteIds + it },
                    onToggle = { selectedNoteIds = selectedNoteIds.toggleNote(it) },
                    onRestore = { id -> viewModel.restore(id) },
                    onDeleteForever = { id -> viewModel.deleteForever(id) }
                )
            }
            if (unlocked && selectionMode) {
                SelectionActionBar(
                    backdrop = backdrop,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    actions = if (filter == PrivacyFilter.TRASH) {
                        trashSelectionActions(
                            onRestore = { viewModel.restore(selectedNoteIds); clearSelection() },
                            onDelete = { pendingAction = PrivacyAction.DELETE }
                        )
                    } else listOf(
                        SelectionAction(if (shouldPin) "置顶" else "取消置顶", Icons.Outlined.PushPin, onClick = pinSelection),
                        SelectionAction("移动", Icons.Outlined.Folder) { pendingAction = PrivacyAction.MOVE },
                        SelectionAction("删除", Icons.Outlined.Delete, destructive = true) {
                            pendingAction = PrivacyAction.TRASH
                        }
                    )
                )
            }
        }
    }

    val dismiss = { pendingAction = null }
    if (unlocked) when (pendingAction) {
        PrivacyAction.MOVE -> FolderPickerDialog(
            secure = true,
            folders = folders,
            currentFolderId = selectedNotes.map { it.folderId }.distinct().singleOrNull(),
            onPick = { folderId ->
                viewModel.moveToFolder(selectedNoteIds, folderId)
                clearSelection()
            },
            onDismiss = dismiss
        )
        PrivacyAction.PUBLISH -> selectedNotes.singleOrNull()?.let { note ->
            ConfirmDialog(
                secure = true,
                title = "取消私密",
                message = "这条备忘将移到普通备忘录，不再加密，并可参与同步。确认取消私密？",
                confirmLabel = "取消私密",
                onConfirm = { viewModel.makePublic(note.id); clearSelection() },
                onDismiss = dismiss
            )
        }
        PrivacyAction.TRASH -> ConfirmDialog(
            secure = true,
            title = "移入回收站",
            message = "将所选 ${selectedNoteIds.size} 条私密备忘移入回收站？之后可以恢复。",
            confirmLabel = "移入回收站",
            onConfirm = { viewModel.moveToTrash(selectedNoteIds); clearSelection() },
            onDismiss = dismiss
        )
        PrivacyAction.DELETE -> ConfirmDialog(
            secure = true,
            title = "彻底删除",
            message = "所选 ${selectedNoteIds.size} 条私密备忘将被永久删除，无法恢复。",
            confirmLabel = "彻底删除",
            onConfirm = { viewModel.deleteForever(selectedNoteIds); clearSelection() },
            onDismiss = dismiss
        )
        PrivacyAction.EMPTY -> ConfirmDialog(
            secure = true,
            title = "清空回收站",
            message = "隐私回收站中的 ${notes.size} 条备忘将被永久删除，无法恢复。",
            confirmLabel = "清空回收站",
            onConfirm = { viewModel.emptyTrash(); dismiss() },
            onDismiss = dismiss
        )
        null -> Unit
    }

    if (recoveryUnlockOpen) {
        RecoveryUnlockDialog(
            busy = busy,
            onDismiss = { recoveryUnlockOpen = false },
            onConfirm = { code, newPassphrase ->
                viewModel.unlockWithRecovery(code, newPassphrase) {
                    recoveryUnlockOpen = false
                }
            }
        )
    }

    // Deliberately placed outside the status branch: the setup path switches the page to
    // Unlocked underneath the dialog, and the code still has to be read exactly once.
    recoveryCode?.let { code ->
        RecoveryCodeDialog(code = code, onConfirm = viewModel::dismissRecoveryCode)
    }
}

// ---- panels ----------------------------------------------------------------------------

@Composable
private fun SetupPanel(busy: Boolean, onCreate: (String) -> Unit) {
    var passphrase by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val longEnough = passphrase.length >= MIN_PASSPHRASE_LENGTH
    val matches = passphrase == confirmation
    val canCreate = longEnough && matches && !busy

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        PrivacyHeroIcon(Icons.Outlined.Lock)
        Spacer(Modifier.height(16.dp))
        Text("创建隐私空间", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "私密备忘在磁盘上只保存密文，口令由你保管，App 不会存明文。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))

        OutlinedTextField(
            colors = accentTextFieldColors(),
            value = passphrase,
            onValueChange = { passphrase = it },
            label = { Text("口令") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            colors = accentTextFieldColors(),
            value = confirmation,
            onValueChange = { confirmation = it },
            label = { Text("确认口令") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        if (passphrase.isNotEmpty() && !longEnough) {
            Spacer(Modifier.height(6.dp))
            Text(
                "口令至少 8 位",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        if (confirmation.isNotEmpty() && !matches) {
            Spacer(Modifier.height(6.dp))
            Text(
                "两次输入的口令不一致",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(20.dp))
        // The one thing a user must understand before committing: there is no "forgot password".
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                "忘记口令后，私密备忘无法恢复；创建后会给你一串恢复码，请抄下来。",
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
        Spacer(Modifier.height(20.dp))

        AccentButton(
            onClick = { onCreate(passphrase) },
            enabled = canCreate,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Text("创建隐私空间")
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "恢复码只显示一次，请抄到离线的安全地方。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LockedPanel(
    busy: Boolean,
    biometricEnabled: Boolean,
    biometricSupported: Boolean,
    passphraseRequired: Boolean,
    onUnlock: (String) -> Unit,
    onBiometric: () -> Unit,
    onRecovery: () -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    val fingerprintFirst = biometricEnabled && biometricSupported

    // Fingerprint is the intended way in, so the prompt opens as soon as the locked page
    // appears — the same visit the user just locked. Keyed on availability only, so a cancel
    // or a failed attempt does not immediately fire a second prompt.
    LaunchedEffect(fingerprintFirst) {
        if (fingerprintFirst) onBiometric()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PrivacyHeroIcon(Icons.Outlined.Lock)
        Spacer(Modifier.height(16.dp))
        Text("已上锁", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        // No count, no titles, no summaries: while locked the page must not even confirm
        // that a private memo exists.
        Text(
            if (passphraseRequired) "已超过 72 小时未使用口令，请先输入口令验证" else "验证后才能查看私密备忘",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))

        if (fingerprintFirst) {
            AccentButton(
                onClick = onBiometric,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Outlined.Fingerprint,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("用指纹解锁")
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "或输入口令",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
        }

        OutlinedTextField(
            colors = accentTextFieldColors(),
            value = passphrase,
            onValueChange = { passphrase = it },
            label = { Text("口令") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        AccentButton(
            onClick = { onUnlock(passphrase) },
            enabled = passphrase.isNotEmpty() && !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Text("解锁")
            }
        }

        Spacer(Modifier.height(8.dp))
        AccentTextButton(onClick = onRecovery) { Text("用恢复码解锁") }
    }
}

@Composable
private fun PrivacyHeroIcon(icon: ImageVector) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.size(76.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

// ---- unlocked body ---------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UnlockedBody(
    waterfallState: LazyStaggeredGridState,
    listState: LazyListState,
    compactState: LazyListState,
    topInset: androidx.compose.ui.unit.Dp,
    notes: List<Note>,
    filter: PrivacyFilter,
    query: String,
    layout: NoteLayout,
    firstLineAsTitle: Boolean,
    listTime: NoteListTime,
    folderNames: Map<String, String>,
    onOpenNote: (String) -> Unit,
    selectedIds: Set<String>,
    onSelect: (String) -> Unit,
    onToggle: (String) -> Unit,
    onRestore: (String) -> Unit,
    onDeleteForever: (String) -> Unit
) {
    val motion = LocalMotion.current
    val bottomInset = LocalBottomBarInset.current
    val selectionMode = selectedIds.isNotEmpty()
    val bottomPadding = if (selectionMode) selectionBarReserve() + 12.dp else 96.dp + bottomInset
    var pendingDelete by remember(filter) { mutableStateOf<String?>(null) }

    /** 设置 · 列表显示时间 picks which timestamp a card prints. */
    fun shownTime(note: Note): Long =
        if (listTime == NoteListTime.CREATED) note.createdAt else note.updatedAt

    Column(modifier = Modifier.fillMaxSize()) {
        // Same reason as the public list: swapping an empty state for a list in one frame is
        // the one place the page visibly "reloads".
        Crossfade(
            targetState = notes.isEmpty(),
            animationSpec = motion.tween(MotionDurations.BASE),
            modifier = Modifier.fillMaxWidth().weight(1f),
            label = "privacyNotesBody"
        ) { empty ->
            if (empty) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    when {
                        filter == PrivacyFilter.TRASH ->
                            EmptyState(icon = Icons.Outlined.Delete, title = "回收站是空的")
                        query.isNotBlank() ->
                            EmptyState(icon = Icons.Outlined.Search, title = "没有找到「$query」")
                        else -> EmptyState(
                            icon = Icons.Outlined.Lock,
                            title = "还没有私密备忘",
                            subtitle = "点右下角「+」新建一条"
                        )
                    }
                }
            } else if (filter == PrivacyFilter.TRASH) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = topInset + 4.dp,
                        bottom = bottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(notes, key = { it.id }) { note ->
                        NoteTrashRow(
                            note = note,
                            onRestore = { onRestore(note.id) },
                            onDeleteForever = { pendingDelete = note.id },
                            firstLineAsTitle = firstLineAsTitle,
                            selected = note.id in selectedIds,
                            selectionMode = selectionMode,
                            onClick = { if (selectionMode) onToggle(note.id) },
                            onLongClick = { onSelect(note.id) },
                            modifier = Modifier.animateItem(
                                fadeInSpec = motion.tween(MotionDurations.BASE),
                                placementSpec = motion.itemPlacement,
                                fadeOutSpec = motion.tween(MotionDurations.FAST)
                            ).padding(horizontal = 12.dp)
                        )
                    }
                }
            } else {
                NoteCollection(
                    notes = notes,
                    layout = layout,
                    waterfallState = waterfallState,
                    listState = listState,
                    compactState = compactState,
                    contentPadding = PaddingValues(top = topInset + 12.dp, bottom = bottomPadding),
                    firstLineAsTitle = firstLineAsTitle,
                    folderNameFor = { note -> note.folderId?.let { folderNames[it] } },
                    timeFor = ::shownTime,
                    query = query.trim(),
                    selectedIds = selectedIds,
                    onClick = { if (selectionMode) onToggle(it.id) else onOpenNote(it.id) },
                    onLongClick = { onSelect(it.id) }
                )
            }
        }
    }

    notes.firstOrNull { it.id == pendingDelete }?.let { note ->
        ConfirmDialog(
            secure = true,
            title = "彻底删除",
            message = "「${note.displayTitle}」将被永久删除，无法恢复。",
            confirmLabel = "永久删除",
            onConfirm = {
                onDeleteForever(note.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

/**
 * The private list's search field, styled like the rest of the app's inputs: a rounded,
 * filled pill with the search glyph leading and a clear button trailing — not a bare
 * OutlinedTextField, which is what made this page look like a different app.
 */
@Composable
private fun PrivacySearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val background = MaterialTheme.colorScheme.surfaceContainerLow.let {
        if (LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS) it.copy(alpha = 0.45f) else it
    }
    TextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = { Text("搜索私密备忘，可输拼音") },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Outlined.Close, contentDescription = "清除")
                }
            }
        },
        shape = RoundedCornerShape(18.dp),
        colors = TextFieldDefaults.colors(
            cursorColor = LocalThemeAccent.current,
            focusedContainerColor = background,
            unfocusedContainerColor = background,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        modifier = modifier.fillMaxWidth().focusRequester(focus)
    )
}

// ---- dialogs ---------------------------------------------------------------------------

@Composable
private fun RecoveryUnlockDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (code: String, newPassphrase: String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val longEnough = passphrase.length >= MIN_PASSPHRASE_LENGTH
    val matches = passphrase == confirmation
    val canConfirm = code.isNotBlank() && longEnough && matches && !busy

    AppAlertDialog(
        secure = true,
        onDismissRequest = onDismiss,
        title = { Text("用恢复码解锁") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "输入创建或重置时抄下的恢复码，并设置新的口令。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    colors = accentTextFieldColors(),
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("恢复码") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    colors = accentTextFieldColors(),
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("新口令") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    colors = accentTextFieldColors(),
                    value = confirmation,
                    onValueChange = { confirmation = it },
                    label = { Text("确认新口令") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                if (passphrase.isNotEmpty() && !longEnough) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "口令至少 8 位",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (confirmation.isNotEmpty() && !matches) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "两次输入的口令不一致",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            AccentTextButton(
                onClick = { onConfirm(code, passphrase) },
                enabled = canConfirm
            ) { Text("解锁并重设口令") }
        },
        dismissButton = {
            AccentTextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

/**
 * The one-shot recovery code. There is intentionally no cancel: the code is not stored anywhere
 * the user can get it back from, so dismissing without writing it down silently removes the only
 * way back into the vault.
 */
@Composable
private fun RecoveryCodeDialog(code: String, onConfirm: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    AppAlertDialog(
        secure = true,
        onDismissRequest = { /* acknowledged only by 我已抄下 */ },
        title = { Text("你的恢复码") },
        text = {
            Column {
                Text(
                    "这串恢复码只显示这一次。忘记口令时，只能用它恢复隐私备忘，请现在抄下来。",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                ) {
                    SelectionContainer(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(
                            text = code,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        },
        dismissButton = {
            AccentTextButton(onClick = {
                clipboard.setText(AnnotatedString(code))
                copied = true
            }) {
                Text(if (copied) "已复制" else "复制")
            }
        },
        confirmButton = {
            AccentTextButton(onClick = onConfirm) { Text("我已抄下") }
        }
    )
}

// ---- FLAG_SECURE -----------------------------------------------------------------------

/**
 * Raises FLAG_SECURE on the hosting Activity for as long as the calling screen is composed.
 *
 * Reading the window through the Activity rather than the window of a sub-ComposeView matters:
 * the flag is per-window, and only the Activity's window is the one the system captures for
 * recents and screenshots. If the context is not an Activity (a preview, an unusual host) the
 * effect is skipped instead of crashing.
 */
@Composable
internal fun SecureWindowEffect() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = findActivity(view.context)?.window
        SecureWindow.acquire(window)
        onDispose { SecureWindow.release(window) }
    }
}

/**
 * Reference-counted FLAG_SECURE for this process's privacy screens.
 *
 * A plain "add on enter, clear on leave" is not enough here: Navigation Compose keeps the
 * outgoing destination composed for the whole transition, so privacy → private editor would
 * clear the flag *after* the editor had already set it, leaving the editor capturable — the
 * exact screen the flag exists for. Counting the screens that ask for it keeps the flag up
 * until the last one leaves, and a different window resets the count (Activity recreation).
 */
private object SecureWindow {
    private var window: Window? = null
    private var holders = 0

    fun acquire(target: Window?) {
        if (target == null) return
        if (target !== window) {
            holders = 0
            window = target
        }
        holders++
        target.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    fun release(target: Window?) {
        if (target == null || target !== window) return
        holders--
        if (holders <= 0) {
            holders = 0
            target.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            window = null
        }
    }
}

/**
 * Compose usually hands a Composable the Activity itself, but a themed or ContextWrapper host
 * would fail a naive `as? Activity` cast for no good reason; walk the wrappers so the flag is
 * still applied. Returns null when there is genuinely no Activity to attach to.
 */
internal fun findActivity(context: Context): Activity? {
    var current: Context? = context
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

// ---- biometric plumbing ----------------------------------------------------------------

/**
 * Whether a fingerprint/face unlock can be offered on this device.
 *
 * Three paths because the framework moved twice: BiometricManager arrived in API 29, its
 * `canAuthenticate(authenticators)` overload and the Authenticators constants in API 30. Below
 * 28 there is no BiometricPrompt at all, so the entry point is simply not shown.
 */
private fun biometricsAvailable(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
    // A capability probe must never take the app down: on a build that shipped without the
    // USE_BIOMETRIC permission canAuthenticate() throws SecurityException (this crashed the
    // privacy page once), and some OEM builds throw from the fingerprint service too.
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            supportsBiometricManager(context)
        } else {
            supportsFingerprintHardware(context)
        }
    }.getOrDefault(false)
}

@androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
private fun supportsBiometricManager(context: Context): Boolean {
    // The framework class is a system service, not a static factory: it is fetched through
    // Context.getSystemService, which is why there is no BiometricManager.from() here.
    val manager = context.getSystemService(BiometricManager::class.java) ?: return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    } else {
        @Suppress("DEPRECATION")
        manager.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
    }
}

@Suppress("DEPRECATION")
private fun supportsFingerprintHardware(context: Context): Boolean {
    val fingerprint = context.getSystemService(FingerprintManager::class.java) ?: return false
    return fingerprint.isHardwareDetected && fingerprint.hasEnrolledFingerprints()
}

/**
 * Runs the platform BiometricPrompt against [cipher] (a framework API since 28, no extra
 * dependency) and hands the authenticated cipher back. The callback arrives on the Activity's
 * main executor, so the caller can go straight into a ViewModel call.
 *
 * [onFinished] is called exactly once, on every terminal path — success, error (including the
 * user cancelling), and a prompt that refuses to start — so the caller can always undo its
 * [VaultRepository.beginAuthPrompt] guard. That guard matters because the prompt is a window
 * of its own that stops the Activity: without it, the shell's "stopping means lock" rule would
 * drop the session key while the prompt is still up, and the wrap that needs it would fail
 * after a successful check.
 */
@androidx.annotation.RequiresApi(Build.VERSION_CODES.P)
fun authenticateWithBiometric(
    activity: Activity,
    cipher: Cipher,
    title: String,
    onAuthenticated: (Cipher) -> Unit,
    onUnavailable: (String) -> Unit,
    onFinished: () -> Unit
) {
    var finished = false

    /** One guard release per prompt, whichever callback lands first. */
    fun finish(action: () -> Unit = {}) {
        if (finished) return
        finished = true
        try {
            action()
        } finally {
            onFinished()
        }
    }

    try {
        val executor = activity.mainExecutor
        // The framework BiometricPrompt (unlike androidx.biometric) has no CryptoObject overload
        // without a CancellationSignal; the signal also gives the system a way to tear the prompt
        // down when the Activity goes away.
        val cancellationSignal = CancellationSignal()
        val prompt = BiometricPrompt.Builder(activity)
            .setTitle(title)
            .setNegativeButton("取消", executor) { _, _ -> finish() }
            .build()

        prompt.authenticate(
            BiometricPrompt.CryptoObject(cipher),
            cancellationSignal,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    finish {
                        val authenticated = result.cryptoObject?.cipher
                        if (authenticated != null) onAuthenticated(authenticated)
                        else onUnavailable("指纹解锁失败，请用口令解锁")
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    // Cancelling is a choice, not a failure; every other error means the prompt
                    // cannot be used right now and the passphrase is the way in.
                    finish {
                        if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                            errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                        ) onUnavailable("指纹不可用，请用口令解锁")
                    }
                }

                override fun onAuthenticationFailed() {
                    // A finger that did not match; the prompt stays open for another try, so
                    // the guard has to stay up until the prompt actually ends.
                }
            }
        )
    } catch (t: Exception) {
        // Building the prompt or showing it can throw (no biometric service, a bad host
        // Activity). Release the guard here too, or auto-lock would stay disabled for good.
        finish { onUnavailable("指纹不可用，请用口令解锁") }
    }
}
