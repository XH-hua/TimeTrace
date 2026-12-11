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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.data.repository.PrivateNoteRepository
import com.timetrace.core.data.security.VaultRepository
import com.timetrace.core.data.security.VaultStatus
import com.timetrace.core.data.settings.NoteLayout
import com.timetrace.core.data.settings.NoteListTime
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.AppSnackbarHost
import com.timetrace.core.ui.components.ConfirmDialog
import com.timetrace.core.ui.components.EmptyState
import com.timetrace.core.ui.theme.LocalBottomBarInset
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.MotionDurations
import com.timetrace.core.ui.util.rememberViewModel
import java.time.LocalDate
import javax.crypto.Cipher
import kotlinx.coroutines.launch

/** Matches the design doc: anything shorter is not worth a 200k-iteration PBKDF2 derivation. */
private const val MIN_PASSPHRASE_LENGTH = 8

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
    /** Stamped into the plaintext copy; diagnostics only. */
    appVersion: String,
    onOpenNote: (String) -> Unit,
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
    val layout by viewModel.layout.collectAsStateWithLifecycle()
    val listTime by viewModel.listTime.collectAsStateWithLifecycle()
    val folderNames by viewModel.folderNames.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    // Resolved once: BiometricPrompt needs the Activity, and a prompt built from a plain
    // Context throws. If this is not an Activity the fingerprint path is simply not offered.
    val activity = remember(context) { findActivity(context) }
    val biometricSupported = remember(context) { biometricsAvailable(context) }

    var overflowOpen by remember { mutableStateOf(false) }
    var recoveryUnlockOpen by remember { mutableStateOf(false) }
    var exportOpen by remember { mutableStateOf(false) }
    var exportRecoveryOpen by remember { mutableStateOf(false) }
    /**
     * The plaintext document, built *before* SAF opens. The picker is another app, so it
     * stops this Activity and the shell's 0.9.1 rule locks the vault while it is up —
     * opening the file and then reading the notes would therefore always find a locked
     * vault and write an empty file. Authorised text stays in memory only, and only for
     * the seconds the picker is on screen.
     */
    var pendingPlainExport by remember { mutableStateOf<String?>(null) }

    // The plaintext copy is written through SAF: no storage permission, and the user picks
    // where a file that contains the private text in the clear will live.
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) {
            // The user backed out of the picker; do not keep the plaintext around.
            pendingPlainExport = null
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val json = pendingPlainExport
            pendingPlainExport = null
            val message = runCatching {
                val text = json ?: error("导出内容已失效，请重试")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(text.toByteArray(Charsets.UTF_8))
                } ?: error("无法写入所选位置")
                "私密备忘明文副本已导出"
            }.getOrElse { "导出失败：" + (it.message ?: "未知错误") }
            snackbarHostState.showSnackbar(message)
        }
    }

    // Verification passed: close both authentication dialogs and let the user choose a file.
    // The document is already in hand; nothing below needs the vault to stay unlocked.
    val startPlainExport: (String) -> Unit = { json ->
        pendingPlainExport = json
        exportOpen = false
        exportRecoveryOpen = false
        exportLauncher.launch("timetrace-private-" + LocalDate.now() + ".json")
    }

    val preparePlainExport: () -> Unit = {
        scope.launch {
            val json = viewModel.buildPlainExport(appVersion)
            if (json == null) {
                // Only reachable if the vault locked between verification and this call, or
                // if there is genuinely nothing private to copy.
                exportOpen = false
                exportRecoveryOpen = false
                snackbarHostState.showSnackbar("隐私已上锁或没有私密备忘，请解锁后重试")
            } else {
                startPlainExport(json)
            }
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

    val verifyExportPassphrase: (String) -> Unit = { passphrase ->
        viewModel.verifyPassphraseForExport(passphrase) { ok ->
            if (ok) {
                preparePlainExport()
            } else {
                scope.launch { snackbarHostState.showSnackbar("口令不对") }
            }
        }
    }

    val verifyExportRecovery: (String) -> Unit = { code ->
        viewModel.verifyRecoveryForExport(code) { ok ->
            if (ok) {
                preparePlainExport()
            } else {
                scope.launch { snackbarHostState.showSnackbar("恢复码无效") }
            }
        }
    }

    // 导出明文副本 re-authenticates even though the page is already unlocked: the file
    // leaves the app, so the export itself deserves a fresh proof of ownership.
    val startBiometricExport: () -> Unit = {
        val host = activity
        val cipher = vault.biometricCipher()
        when {
            host == null ->
                scope.launch { snackbarHostState.showSnackbar("无法使用指纹，请用口令验证") }
            cipher == null ->
                scope.launch { snackbarHostState.showSnackbar("指纹密钥已失效，请用口令验证") }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                vault.beginAuthPrompt()
                authenticateWithBiometric(
                    activity = host,
                    cipher = cipher,
                    title = "验证以导出明文副本",
                    onAuthenticated = { authenticated ->
                        viewModel.verifyBiometricForExport(authenticated) { ok ->
                            if (ok) {
                                preparePlainExport()
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar("指纹验证失败，请重试")
                                }
                            }
                        }
                    },
                    onUnavailable = { message ->
                        scope.launch { snackbarHostState.showSnackbar(message) }
                    },
                    onFinished = { vault.endAuthPrompt() }
                )
            }
            else ->
                scope.launch { snackbarHostState.showSnackbar("本机不支持指纹验证，请用口令") }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("隐私备忘录") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    // Locking only exists while unlocked. It lives in the ⋯ menu now: the lock
                    // that used to sit on the bar read as "enter privacy" rather than "lock",
                    // which is exactly the confusion this page is fixing.
                    if (vaultState.status == VaultStatus.Unlocked) {
                        Box {
                            IconButton(onClick = { overflowOpen = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "更多")
                            }
                            DropdownMenu(
                                expanded = overflowOpen,
                                onDismissRequest = { overflowOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("立即上锁") },
                                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                    onClick = {
                                        overflowOpen = false
                                        viewModel.lock()
                                    }
                                )
                                // Enrollment needs an unlocked session (it wraps the session
                                // key), so this lives on the unlocked toolbar, not in settings.
                                if (biometricSupported || vaultState.biometricEnabled) {
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (vaultState.biometricEnabled) "关闭指纹解锁"
                                                else "开启指纹解锁"
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Fingerprint, contentDescription = null)
                                        },
                                        onClick = {
                                            overflowOpen = false
                                            if (vaultState.biometricEnabled) {
                                                viewModel.disableBiometric()
                                            } else {
                                                startBiometricEnrollment()
                                            }
                                        }
                                    )
                                }
                                HorizontalDivider()
                                // 导出明文副本: the only path that writes private text in
                                // the clear. It re-authenticates first (see the dialog).
                                DropdownMenuItem(
                                    text = { Text("导出明文副本") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.FileDownload,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        overflowOpen = false
                                        exportOpen = true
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
        floatingActionButton = {
            // Creating a memo only makes sense in the notes view; in the trash the FAB would
            // be a second way to do the same thing the empty state already explains.
            if (vaultState.status == VaultStatus.Unlocked && filter == PrivacyFilter.NOTES) {
                FloatingActionButton(
                    onClick = { viewModel.create { id -> onOpenNote(id) } },
                    modifier = Modifier.padding(bottom = LocalBottomBarInset.current)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "新建私密备忘")
                }
            }
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (vaultState.status) {
                VaultStatus.NotConfigured -> SetupPanel(
                    busy = busy,
                    onCreate = { passphrase -> viewModel.setup(passphrase) }
                )

                VaultStatus.Locked -> LockedPanel(
                    busy = busy,
                    biometricEnabled = vaultState.biometricEnabled,
                    biometricSupported = biometricSupported,
                    onUnlock = { passphrase -> viewModel.unlock(passphrase) },
                    onBiometric = startBiometricUnlock,
                    onRecovery = { recoveryUnlockOpen = true }
                )

                VaultStatus.Unlocked -> UnlockedBody(
                    notes = notes,
                    filter = filter,
                    query = query,
                    layout = layout,
                    listTime = listTime,
                    folderNames = folderNames,
                    onQueryChange = viewModel::onQueryChange,
                    onFilterChange = viewModel::setFilter,
                    onOpenNote = onOpenNote,
                    onMoveToTrash = { id -> viewModel.moveToTrash(id) },
                    onRestore = { id -> viewModel.restore(id) },
                    onDeleteForever = { id -> viewModel.deleteForever(id) }
                )
            }
        }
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

    if (exportOpen) {
        ExportPlainDialog(
            busy = busy,
            biometricEnabled = vaultState.biometricEnabled && biometricSupported,
            onDismiss = { exportOpen = false },
            onBiometric = startBiometricExport,
            onPassphrase = verifyExportPassphrase,
            onRecovery = { exportRecoveryOpen = true }
        )
    }

    if (exportRecoveryOpen) {
        ExportRecoveryDialog(
            busy = busy,
            onDismiss = { exportRecoveryOpen = false },
            onConfirm = verifyExportRecovery
        )
    }
}

/**
 * 导出明文副本 authentication. The warning is not decoration: this is the one file the
 * app writes that anyone can read without the passphrase, so it sits above the controls
 * rather than in a collapsed disclosure.
 */
@Composable
private fun ExportPlainDialog(
    busy: Boolean,
    biometricEnabled: Boolean,
    onDismiss: () -> Unit,
    onBiometric: () -> Unit,
    onPassphrase: (String) -> Unit,
    onRecovery: () -> Unit
) {
    var passphrase by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("导出明文副本") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        "文件里是明文：拿到它的人不需要口令就能读到全部私密备忘。" +
                            "只在必要时导出，导出后请妥善保管。",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                Spacer(Modifier.height(16.dp))

                if (biometricEnabled) {
                    Button(
                        onClick = onBiometric,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Filled.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("用指纹验证并导出")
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
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("口令") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onPassphrase(passphrase) },
                enabled = passphrase.isNotEmpty() && !busy
            ) { Text("验证并导出") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onRecovery, enabled = !busy) { Text("用恢复码") }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}

/**
 * Recovery-code verification for the export. It uses the non-destructive unlock: proving
 * identity must not silently reset the passphrase the way 忘记口令 does.
 */
@Composable
private fun ExportRecoveryDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("用恢复码验证") },
        text = {
            Column {
                Text(
                    "恢复码只用于验证身份，不会修改现有口令。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("恢复码") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(code) },
                enabled = code.isNotBlank() && !busy
            ) { Text("验证并导出") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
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
        Icon(
            Icons.Filled.Lock,
            contentDescription = null,
            modifier = Modifier.size(40.dp),
            tint = MaterialTheme.colorScheme.primary
        )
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

        Button(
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
        Icon(
            Icons.Filled.Lock,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(16.dp))
        Text("已上锁", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        // No count, no titles, no summaries: while locked the page must not even confirm
        // that a private memo exists.
        Text(
            "验证后才能查看私密备忘",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))

        if (fingerprintFirst) {
            Button(
                onClick = onBiometric,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Filled.Fingerprint,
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
            value = passphrase,
            onValueChange = { passphrase = it },
            label = { Text("口令") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Button(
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
        TextButton(onClick = onRecovery) { Text("用恢复码解锁") }
    }
}

// ---- unlocked body ---------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UnlockedBody(
    notes: List<Note>,
    filter: PrivacyFilter,
    query: String,
    layout: NoteLayout,
    listTime: NoteListTime,
    folderNames: Map<String, String>,
    onQueryChange: (String) -> Unit,
    onFilterChange: (PrivacyFilter) -> Unit,
    onOpenNote: (String) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestore: (String) -> Unit,
    onDeleteForever: (String) -> Unit
) {
    val motion = LocalMotion.current
    val bottomInset = LocalBottomBarInset.current
    var pendingDelete by remember { mutableStateOf<Note?>(null) }
    // Long-pressing a card is how 备忘录 reaches 设为私密 / 归档 / 删除; the same gesture moves a
    // private memo to the recycle bin here, so a card needs no second hit target of its own.
    var pendingTrash by remember { mutableStateOf<Note?>(null) }

    /** 设置 · 列表显示时间 picks which timestamp a card prints. */
    fun shownTime(note: Note): Long =
        if (listTime == NoteListTime.CREATED) note.createdAt else note.updatedAt

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filter == PrivacyFilter.NOTES,
                onClick = { onFilterChange(PrivacyFilter.NOTES) },
                label = { Text("备忘") }
            )
            FilterChip(
                selected = filter == PrivacyFilter.TRASH,
                onClick = { onFilterChange(PrivacyFilter.TRASH) },
                label = { Text("回收站") }
            )
        }

        // Search only searches the private set; it is hidden in the trash where the
        // repository has no pinyin-aware search at all.
        if (filter == PrivacyFilter.NOTES) {
            PrivacySearchField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))
        }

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
                            EmptyState(icon = Icons.Filled.Search, title = "没有找到「$query」")
                        else -> EmptyState(
                            icon = Icons.Outlined.Lock,
                            title = "还没有私密备忘",
                            subtitle = "点右下角「+」新建一条"
                        )
                    }
                }
            } else if (filter == PrivacyFilter.TRASH) {
                // The recycle bin stays a plain compact list: its rows are about restoring or
                // deleting, not about browsing cards.
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp + bottomInset)
                ) {
                    items(notes, key = { it.id }) { note ->
                        Column(
                            modifier = Modifier.animateItem(
                                fadeInSpec = motion.tween(MotionDurations.BASE),
                                placementSpec = motion.itemPlacement,
                                fadeOutSpec = motion.tween(MotionDurations.FAST)
                            )
                        ) {
                            PrivateNoteRow(
                                note = note,
                                inTrash = true,
                                onOpen = { onOpenNote(note.id) },
                                onMoveToTrash = { onMoveToTrash(note.id) },
                                onRestore = { onRestore(note.id) },
                                onDeleteForever = { pendingDelete = note }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            } else {
                // Same three layouts, spacings and paddings as NoteListScreen's list branch,
                // so the private list is 备忘录 with a different source, not a different app.
                when (layout) {
                    NoteLayout.WATERFALL -> LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            top = 12.dp,
                            end = 12.dp,
                            bottom = 96.dp + bottomInset
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalItemSpacing = 10.dp
                    ) {
                        items(notes, key = { it.id }) { note ->
                            NoteCard(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = motion.tween(MotionDurations.BASE),
                                    placementSpec = motion.itemPlacement,
                                    fadeOutSpec = motion.tween(MotionDurations.FAST)
                                ),
                                note = note,
                                query = query.trim(),
                                folderName = note.folderId?.let { folderNames[it] },
                                time = shownTime(note),
                                onClick = { onOpenNote(note.id) },
                                onLongClick = { pendingTrash = note }
                            )
                        }
                    }

                    NoteLayout.LIST -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            top = 12.dp,
                            end = 12.dp,
                            bottom = 96.dp + bottomInset
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(notes, key = { it.id }) { note ->
                            NoteCard(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = motion.tween(MotionDurations.BASE),
                                    placementSpec = motion.itemPlacement,
                                    fadeOutSpec = motion.tween(MotionDurations.FAST)
                                ),
                                note = note,
                                query = query.trim(),
                                folderName = note.folderId?.let { folderNames[it] },
                                time = shownTime(note),
                                onClick = { onOpenNote(note.id) },
                                onLongClick = { pendingTrash = note }
                            )
                        }
                    }

                    NoteLayout.COMPACT -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = 12.dp,
                            bottom = 96.dp + bottomInset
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
                                query = query.trim(),
                                time = shownTime(note),
                                onClick = { onOpenNote(note.id) },
                                onLongClick = { pendingTrash = note }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }

    pendingTrash?.let { note ->
        AlertDialog(
            onDismissRequest = { pendingTrash = null },
            title = { Text(note.displayTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Text(
                    "私密备忘删除后先进回收站，之后可以恢复。",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onMoveToTrash(note.id)
                    pendingTrash = null
                }) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Text(text = "移到回收站", modifier = Modifier.padding(start = 8.dp))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingTrash = null }) { Text("取消") }
            }
        )
    }

    pendingDelete?.let { note ->
        ConfirmDialog(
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
    TextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = { Text("搜索私密备忘，可输拼音") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = "清除")
                }
            }
        },
        shape = RoundedCornerShape(24.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun PrivateNoteRow(
    note: Note,
    inTrash: Boolean,
    onOpen: () -> Unit,
    onMoveToTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = note.displayTitle,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (note.summary.isNotBlank()) {
                Text(
                    text = note.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (inTrash) {
                    note.deletedAt?.let { "删除于 " + TimeUtils.formatRelative(it) } ?: ""
                } else {
                    TimeUtils.formatRelative(note.updatedAt)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "更多")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                if (inTrash) {
                    DropdownMenuItem(
                        text = { Text("恢复") },
                        leadingIcon = {
                            Icon(Icons.Filled.RestoreFromTrash, contentDescription = null)
                        },
                        onClick = {
                            menuOpen = false
                            onRestore()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("彻底删除") },
                        leadingIcon = { Icon(Icons.Filled.DeleteForever, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onDeleteForever()
                        }
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text("移到回收站") },
                        leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onMoveToTrash()
                        }
                    )
                }
            }
        }
    }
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

    AlertDialog(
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
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("恢复码") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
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
            TextButton(
                onClick = { onConfirm(code, passphrase) },
                enabled = canConfirm
            ) { Text("解锁并重设口令") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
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

    AlertDialog(
        onDismissRequest = { /* acknowledged only by 我已抄下 */ },
        title = { Text("你的恢复码") },
        text = {
            Column {
                Text(
                    "这串恢复码只显示这一次。忘记口令时，只能用它恢复隐私备忘，请现在抄下来。",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(16.dp))
                SelectionContainer {
                    Text(
                        text = code,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(code))
                    copied = true
                }) {
                    Text(if (copied) "已复制" else "复制")
                }
                TextButton(onClick = onConfirm) { Text("我已抄下") }
            }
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

// Requires API 29 (BiometricManager was added there); callers check Build.VERSION.SDK_INT.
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
// Requires API 28; callers check Build.VERSION.SDK_INT before invoking.
private fun authenticateWithBiometric(
    activity: Activity,
    cipher: Cipher,
    title: String,
    onAuthenticated: (Cipher) -> Unit,
    onUnavailable: (String) -> Unit,
    onFinished: () -> Unit
) {
    var finished = false

    /** One guard release per prompt, whichever callback lands first. */
    fun finish() {
        if (finished) return
        finished = true
        onFinished()
    }

    try {
        val executor = activity.mainExecutor
        // The framework BiometricPrompt (unlike androidx.biometric) has no CryptoObject overload
        // without a CancellationSignal; the signal also gives the system a way to tear the prompt
        // down when the Activity goes away.
        val cancellationSignal = CancellationSignal()
        val prompt = BiometricPrompt.Builder(activity)
            .setTitle(title)
            .setNegativeButton("取消", executor) { _, _ -> }
            .build()

        prompt.authenticate(
            BiometricPrompt.CryptoObject(cipher),
            cancellationSignal,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    val authenticated = result.cryptoObject?.cipher
                    if (authenticated != null) {
                        onAuthenticated(authenticated)
                    } else {
                        onUnavailable("指纹解锁失败，请用口令解锁")
                    }
                    finish()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    // Cancelling is a choice, not a failure; every other error means the prompt
                    // cannot be used right now and the passphrase is the way in.
                    if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                    ) {
                        onUnavailable("指纹不可用，请用口令解锁")
                    }
                    finish()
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
        onUnavailable("指纹不可用，请用口令解锁")
        finish()
    }
}
