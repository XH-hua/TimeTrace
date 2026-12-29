package com.timetrace.app

import android.os.Build
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.window.*
import com.timetrace.core.ui.components.AccentTextButton
import com.timetrace.core.ui.components.AppAlertDialog
import com.timetrace.core.data.di.AppContainer
import com.timetrace.core.data.security.VaultStatus
import com.timetrace.feature.note.authenticateWithBiometric
import com.timetrace.feature.sync.SyncRepository
import kotlinx.coroutines.*

internal data class ConversionRequest(val id: String, val onConverted: () -> Unit = {})

@Composable
internal fun ConvertDialog(
    container: AppContainer,
    sync: SyncRepository,
    request: ConversionRequest,
    scope: CoroutineScope,
    dismiss: () -> Unit,
    notify: suspend (String) -> Unit
) {
    val vault = container.vault
    val state by vault.state.collectAsState()
    val activity = androidx.activity.compose.LocalActivity.current
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val canBiometric = Build.VERSION.SDK_INT >= 28 && activity != null &&
        state.status != VaultStatus.NotConfigured &&
        state.biometricEnabled && !state.passphraseRequired
    fun convert(cipher: javax.crypto.Cipher?) {
        if (busy) return
        busy = true
        val chars = password.toCharArray()
        password = ""
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    sync.convert(request.id, container.privateNotes, chars, cipher) {
                        // Close the editor immediately after the local commit, before any network I/O.
                        withContext(Dispatchers.Main.immediate) {
                            request.onConverted()
                            dismiss()
                        }
                    }
                }
                notify(result)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = "认证或转换失败，请重试"
                busy = false
            } finally { chars.fill('\u0000') }
        }
    }
    fun triggerBiometric() {
        val host = activity ?: return
        val cipher = vault.biometricCipher()
        if (cipher == null) {
            error = "请使用口令"
        } else {
            error = ""
            vault.beginAuthPrompt()
            authenticateWithBiometric(host, cipher, "设为私密", ::convert, { error = it }, vault::endAuthPrompt)
        }
    }
    var prompted by remember(request.id) { mutableStateOf(false) }
    LaunchedEffect(canBiometric, request.id) {
        if (canBiometric && !prompted && !busy) {
            prompted = true
            triggerBiometric()
        }
    }
    AppAlertDialog(
        secure = true,
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
        onDismissRequest = { if (!busy) dismiss() },
        title = { Text("设为私密") },
        text = {
            androidx.compose.foundation.layout.Column {
                if (state.status == VaultStatus.NotConfigured) Text("请先在隐私备忘录设置口令")
                else {
                    if (!busy) SecretField(password, "隐私口令") { password = it }
                    if (canBiometric) {
                        AccentTextButton(enabled = !busy, onClick = ::triggerBiometric) { Text("使用指纹") }
                    }
                    if (busy) Text("正在处理…")
                    if (error.isNotEmpty()) Text(error)
                }
            }
        },
        confirmButton = { AccentTextButton(enabled = !busy && password.isNotEmpty(), onClick = { convert(null) }) { Text("确认") } },
        dismissButton = { AccentTextButton(enabled = !busy, onClick = dismiss) { Text("取消") } }
    )
}
