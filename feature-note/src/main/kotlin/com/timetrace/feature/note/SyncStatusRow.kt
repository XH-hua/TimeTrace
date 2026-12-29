package com.timetrace.feature.note

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.timetrace.core.data.sync.SyncStatus
import com.timetrace.core.ui.theme.LocalDynamicAccent

/**
 * Height of the one global sync line that sits between the title bar and the folder
 * chips. The chrome is measured rather than assumed, so every list below it follows this
 * number without knowing it exists.
 */
internal val SyncStatusRowHeight: androidx.compose.ui.unit.Dp
    @Composable get() = with(androidx.compose.ui.platform.LocalDensity.current) {
        maxOf(32.dp, MaterialTheme.typography.bodyMedium.lineHeight.toDp() + 10.dp)
    }

/**
 * "N 项未同步" / "没有待同步的更改", plus the manual-sync action.
 *
 * It used to be a shelf that opened on a pull-down, which is why tapping it did nothing:
 * the row was a status *label*, not a control. Now that it is part of the top chrome it
 * is a button — tapping it runs the same manual sync as 设置 · 坚果云同步 →「立即同步」,
 * with a spinner in place of the cloud icon while the request is in flight.
 *
 * When 动态取色 is on, the unsynced line uses the wallpaper accent instead of the fixed
 * warning red; the rest of the app still follows the chosen style. The accent is read
 * even on 简约, where the rest of the scheme is deliberately monochrome.
 */
@Composable
internal fun SyncStatusRow(
    status: SyncStatus,
    syncing: Boolean,
    onSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unsynced = status.unsynced
    val text = when {
        syncing -> "正在同步…"
        unsynced > 0 -> "$unsynced 项未同步"
        else -> "没有待同步的更改"
    }
    val color = when {
        syncing -> MaterialTheme.colorScheme.onSurfaceVariant
        unsynced > 0 -> LocalDynamicAccent.current ?: MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    val icon = if (unsynced > 0) Icons.Outlined.CloudUpload else Icons.Outlined.CloudDone

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(SyncStatusRowHeight)
            // A disabled clickable still reports the action, so a second tap during a run
            // does nothing instead of queueing another sync.
            .clickable(enabled = !syncing, onClickLabel = "立即同步", onClick = onSync)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (syncing) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            // Spelled out rather than an icon alone: the whole bug being fixed was that
            // nobody could tell the line was tappable.
            Text(
                text = "立即同步",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
