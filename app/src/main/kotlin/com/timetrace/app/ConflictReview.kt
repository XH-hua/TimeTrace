package com.timetrace.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.timetrace.core.ui.components.AccentTextButton
import com.timetrace.core.ui.components.AppAlertDialog
import com.timetrace.core.ui.theme.LocalThemeAccent
import com.timetrace.feature.sync.Comparison
import com.timetrace.feature.sync.Resolution
import com.timetrace.feature.sync.SyncRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun ConflictReview(
    sync: SyncRepository,
    tokens: Set<String>,
    dismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val entries = remember(tokens) { tokens.sorted() }
    var index by remember { mutableIntStateOf(0) }
    val token = entries.getOrNull(index.coerceAtMost(entries.lastIndex)) ?: return
    var loaded by remember(token) { mutableStateOf(false) }
    var comparison by remember(token) { mutableStateOf<Comparison?>(null) }
    var error by remember(token) { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    LaunchedEffect(token) {
        try {
            comparison = sync.comparison(token)
            loaded = true
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            error = "读取失败，请重新打开对比"
        }
    }
    fun select(choice: Resolution) {
        if (saving) return
        saving = true
        scope.launch {
            try {
                sync.resolve(token, comparison, choice)
                if (entries.size == 1) dismiss()
                index = 0
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                error = "处理失败，内容可能已变更。请重新打开对比。"
            } finally {
                saving = false
            }
        }
    }
    AppAlertDialog(
        secure = true,
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
        onDismissRequest = { if (!saving) dismiss() },
        title = { Text("有 ${entries.size} 条冲突待处理") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val versions = comparison
                when {
                    error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    !loaded -> Text("正在读取…")
                    versions == null -> Text("其中一份已不可用。可移除此提示，现有内容保持不变。")
                    else -> {
                        Text("高亮标出有变化的行。选择一份后，另一份会标为删除。", style = MaterialTheme.typography.bodySmall)
                        VersionText("本机", versions.local, versions.remote)
                        VersionText("云端", versions.remote, versions.local)
                    }
                }
                if (loaded && error == null) {
                    val accent = LocalThemeAccent.current
                    if (versions == null) {
                        AccentTextButton(enabled = !saving, onClick = { select(Resolution.BOTH) }) { Text("移除此提示") }
                    } else Resolution.entries.forEach { choice ->
                        OutlinedButton(
                            onClick = { select(choice) },
                            enabled = !saving,
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                        ) { Text(choice.label) }
                    }
                }
            }
        },
        confirmButton = {
            if (entries.size > 1) AccentTextButton(enabled = !saving, onClick = { index = (index + 1) % entries.size }) {
                Text("下一条")
            }
        },
        dismissButton = { AccentTextButton(enabled = !saving, onClick = dismiss) { Text("稍后处理") } }
    )
}

@Composable
private fun VersionText(label: String, text: String, other: String) {
    val accent = LocalThemeAccent.current
    val ink = MaterialTheme.colorScheme.onSurface
    Text(label, style = MaterialTheme.typography.labelLarge, color = accent)
    val marked = remember(text, other, accent, ink) {
        val lines = other.lines()
        buildAnnotatedString {
            text.lineSequence().forEachIndexed { i, line ->
                if (i > 0) append('\n')
                if (line == lines.getOrNull(i)) append(line)
                else withStyle(SpanStyle(color = ink, background = accent.copy(alpha = 0.16f))) {
                    append(line.ifEmpty { " " })
                }
            }
        }
    }
    Text(marked, style = MaterialTheme.typography.bodyMedium)
}
