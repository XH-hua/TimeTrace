package com.timetrace.app

import android.app.Activity
import android.app.KeyguardManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.timetrace.core.data.settings.AppSettings
import com.timetrace.core.ui.components.AccentButton
import com.timetrace.core.ui.components.AccentTextButton
import com.timetrace.core.ui.components.SettingsCard
import com.timetrace.core.ui.components.accentTextFieldColors
import com.timetrace.feature.sync.SyncRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun SecretField(value: String, hint: String, change: (String) -> Unit) {
    OutlinedTextField(
        value, change, modifier = Modifier.fillMaxWidth(), label = { Text(hint) }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        colors = accentTextFieldColors()
    )
}

@Suppress("DEPRECATION")
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ConnectionDraft(settings: AppSettings, sync: SyncRepository, host: SnackbarHostState) {
    val context = LocalContext.current
    val vault = (context.applicationContext as? TimeTraceApp)?.container?.vault
    val scope = rememberCoroutineScope()
    var url by remember(settings.syncUrl) { mutableStateOf(settings.syncUrl) }
    var account by remember(settings.syncAccount) { mutableStateOf(settings.syncAccount) }
    var folder by remember(settings.syncFolder) { mutableStateOf(settings.syncFolder) }
    var password by remember { mutableStateOf("") }
    var reuse by remember(settings.syncPasswordSet) { mutableStateOf(settings.syncPasswordSet) }
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    var signal by remember { mutableStateOf<CancellationSignal?>(null) }
    fun finish(ok: Boolean) {
        val action = pending ?: return
        pending = null
        signal = null
        vault?.endAuthPrompt()
        if (ok) action()
    }
    DisposableEffect(Unit) { onDispose { signal?.cancel(); finish(false) } }
    val credentials = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        finish(it.resultCode == Activity.RESULT_OK)
    }
    fun authenticate(save: Boolean) {
        if (pending != null) return
        val guard = context.getSystemService(KeyguardManager::class.java)
        if (guard?.isDeviceSecure != true || vault == null) {
            scope.launch { host.showSnackbar("请先设置系统锁屏密码") }
            return
        }
        val server = url.trim()
        val user = account.trim()
        val path = folder.trim().trim('/')
        val secret = password
        val useOld = reuse
        pending = {
            scope.launch {
                val message = runCatching {
                    withContext(Dispatchers.IO) {
                        sync.configure(server, user, path, secret, useOld, save)
                    }.also {
                        if (save) { password = ""; reuse = true }
                    }
                }.getOrElse { it.message ?: "连接操作失败" }
                host.showSnackbar(message)
            }
        }
        vault.beginAuthPrompt()
        try {
            val title = "验证 WebDAV 连接设置"
            if (Build.VERSION.SDK_INT >= 29) {
                val cancel = CancellationSignal()
                signal = cancel
                BiometricPrompt.Builder(context).setTitle(title).setDeviceCredentialAllowed(true)
                    .build().authenticate(cancel, context.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = finish(true)
                        override fun onAuthenticationError(code: Int, message: CharSequence) = finish(false)
                    })
            } else credentials.launch(requireNotNull(guard.createConfirmDeviceCredentialIntent(title, null)))
        } catch (_: Exception) {
            finish(false)
            scope.launch { host.showSnackbar("系统认证不可用") }
        }
    }
    val fieldColors = accentTextFieldColors()
    SettingsCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                url, { url = it; password = ""; reuse = false },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text("服务器地址") }, colors = fieldColors
            )
            OutlinedTextField(
                account, { account = it; password = ""; reuse = false },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text("账号") }, colors = fieldColors
            )
            SecretField(password, if (reuse) "应用密码（已保存）" else "应用密码") { password = it; reuse = false }
            OutlinedTextField(
                folder, { folder = it },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text("同步目录") }, colors = fieldColors
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccentButton(onClick = { authenticate(true) }) { Text("保存") }
                AccentTextButton(onClick = { authenticate(false) }) { Text("测试未保存连接") }
            }
        }
    }
}
