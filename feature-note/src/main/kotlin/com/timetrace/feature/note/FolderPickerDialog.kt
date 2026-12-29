package com.timetrace.feature.note

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.components.AppAlertDialog
import com.timetrace.core.data.model.Folder
import com.timetrace.core.ui.components.AccentTextButton
import com.timetrace.core.ui.theme.LocalThemeAccent

/**
 * 「移动到文件夹」picker shared by the memo list and the editor.
 *
 * It is one composable rather than two dialogs so the two entry points can never drift:
 * the same list of folders, the same tick against the current home, the same scroll when
 * a user has more folders than fit on screen. A null pick means 未分类.
 */
@Composable
internal fun FolderPickerDialog(
    folders: List<Folder>,
    currentFolderId: String?,
    onPick: (String?) -> Unit,
    secure: Boolean = false,
    onDismiss: () -> Unit
) {
    AppAlertDialog(
        secure = secure,
        onDismissRequest = onDismiss,
        title = { Text("移动到文件夹") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                FolderOptionRow(
                    label = "未分类",
                    selected = currentFolderId == null,
                    onClick = { onPick(null) }
                )
                folders.forEach { folder ->
                    FolderOptionRow(
                        label = folder.name,
                        selected = currentFolderId == folder.id,
                        onClick = { onPick(folder.id) }
                    )
                }
                if (folders.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "还没有文件夹。到备忘录列表顶部点「新建」创建一个。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            AccentTextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}

/** One row of the 移动到文件夹 picker. */
@Composable
private fun FolderOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            color = if (selected) LocalThemeAccent.current else Color.Unspecified
        )
        if (selected) {
            Icon(
                Icons.Outlined.Check,
                contentDescription = "当前",
                modifier = Modifier.size(16.dp),
                tint = LocalThemeAccent.current
            )
        }
    }
}
