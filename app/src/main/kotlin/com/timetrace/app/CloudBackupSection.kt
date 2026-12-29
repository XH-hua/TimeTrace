package com.timetrace.app

import android.text.format.Formatter
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.timetrace.core.data.backup.BackupExporter
import com.timetrace.core.data.backup.BackupImporter
import com.timetrace.core.data.backup.ImportSummary
import com.timetrace.core.data.settings.AppSettings
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.AccentTextButton
import com.timetrace.core.ui.components.AppMessage
import com.timetrace.core.ui.components.SectionHeader
import com.timetrace.core.ui.components.SettingsCard
import com.timetrace.core.ui.components.SettingsCardDivider
import com.timetrace.core.ui.components.SettingsRow
import com.timetrace.feature.sync.SyncRepository
import com.timetrace.feature.sync.cleanupCandidates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun BackupTimes(settings: AppSettings) {
    fun time(value: Long?) = value?.let(TimeUtils::formatDateTime) ?: "暂无记录"
    SectionHeader("最近记录")
    SettingsCard {
        SettingsRow("本机导出时间", subtitle = time(settings.lastBackupExportAt))
        SettingsCardDivider()
        SettingsRow("云端整库备份时间", subtitle = time(settings.cloudBackupAt))
        SettingsCardDivider()
        SettingsRow("公开双向同步时间", subtitle = time(settings.lastSyncAt))
    }
}

@Composable
internal fun CloudBackupSection(
    settings: AppSettings,
    repository: SyncRepository,
    exporter: BackupExporter,
    importer: BackupImporter,
    version: String,
    host: SnackbarHostState,
    preview: (Pair<ByteArray, ImportSummary>) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var progress by remember { mutableStateOf<String?>(null) }
    var listing by remember(settings.syncUrl, settings.syncAccount, settings.syncFolder) {
        mutableStateOf<SyncRepository.Listing?>(null)
    }
    var organize by remember { mutableStateOf(false) }

    fun runTask(label: String, action: suspend () -> String?) {
        if (progress != null) return
        progress = label
        scope.launch {
            val message = try {
                action()?.let { AppMessage(it) }
            } catch (error: Exception) {
                listing = null
                failureMessage("操作失败", error)
            } finally {
                progress = null
            }
            if (message != null) host.showSnackbar(message)
        }
    }

    fun list(cleanup: Boolean) = runTask("读取云端快照…") {
        organize = cleanup
        listing = repository.listBackups()
        null
    }

    SectionHeader("整库备份")
    SettingsCard {
        SettingsRow(
            "备份到 WebDAV",
            subtitle = "使用已保存的连接，包含私密密文和密钥包裹参数。公开内容未加密。",
            onClick = {
                runTask("正在备份并校验…") {
                    withContext(Dispatchers.IO) { repository.backup(exporter, version) }
                    "云端整库备份已校验"
                }
            },
            trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        )
        SettingsCardDivider()
        SettingsRow(
            "从 WebDAV 恢复",
            subtitle = "选择快照，下载后先预览",
            onClick = { list(false) },
            trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        )
        SettingsCardDivider()
        SettingsRow(
            "整理旧云端备份",
            subtitle = "查看建议清单，确认后才删除",
            onClick = { list(true) },
            trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        )
    }
    progress?.let {
        Text(
            it,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )
    }

    listing?.let { list ->
        val deletions = remember(list) { cleanupCandidates(list.items) }
        val removing = remember(deletions) { deletions.toSet() }
        AlertDialog(
            onDismissRequest = { if (progress == null) listing = null },
            title = { Text(if (organize) "整理旧云端备份" else "选择云端快照") },
            text = {
                Column {
                    if (organize) Text("近 7 天每天保留最新 1 份，近 4 周每周保留最新 1 份。始终保留最新快照。删除后无法撤销。")
                    if (list.items.isEmpty()) Text("当前目录还没有备份")
                    progress?.let { Text(it) }
                    LazyColumn(Modifier.weight(1f, fill = false)) {
                        items(list.items, key = { it.name }) { item ->
                            val mark = when {
                                !organize -> ""
                                item in removing -> "删除 · "
                                else -> "保留 · "
                            }
                            val size = if (item.size > 0) Formatter.formatFileSize(context, item.size) else "大小未知"
                            val suffix = item.name.removeSuffix(".zip").takeLast(6)
                            SettingsRow(
                                mark + TimeUtils.formatDateTime(item.time),
                                subtitle = "$size · ${item.count} 条 · $suffix",
                                onClick = if (organize) null else ({
                                    runTask("下载并检查快照…") {
                                        val selected = withContext(Dispatchers.IO) {
                                            val bytes = repository.download(list, item)
                                            bytes to importer.preview(bytes)
                                        }
                                        listing = null
                                        preview(selected)
                                        null
                                    }
                                })
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (organize && deletions.isNotEmpty()) {
                    TextButton(
                        enabled = progress == null,
                        onClick = {
                            runTask("正在整理…") {
                                repository.cleanup(list, deletions)
                                listing = null
                                "已删除 ${deletions.size} 份旧备份"
                            }
                        }
                    ) { Text("确认删除 ${deletions.size} 份", color = MaterialTheme.colorScheme.error) }
                }
            },
            dismissButton = {
                AccentTextButton(enabled = progress == null, onClick = { listing = null }) { Text("关闭") }
            }
        )
    }
}
