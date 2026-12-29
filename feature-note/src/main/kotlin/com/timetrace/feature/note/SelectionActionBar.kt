package com.timetrace.feature.note

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.theme.BackdropState
import com.timetrace.core.ui.theme.KyantGlassRole
import com.timetrace.core.ui.theme.KyantGlassSurface
import com.timetrace.core.ui.theme.LocalThemeAccent
import com.timetrace.core.ui.theme.LocalVisualSpec
import com.timetrace.core.ui.theme.VisualStyle

data class SelectionAction(
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun SelectionActionBar(
    backdrop: BackdropState?,
    actions: List<SelectionAction>,
    modifier: Modifier = Modifier
) {
    val accent = LocalThemeAccent.current
    val shape = RoundedCornerShape(32.dp)
    val liquid = LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS && backdrop != null
    val frame = Modifier
        .fillMaxWidth()
        .heightIn(min = 64.dp)
        .clip(shape)
        .border(1.dp, accent.copy(alpha = 0.38f), shape)
    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
            .then(frame),
        contentAlignment = Alignment.Center
    ) {
        if (liquid) {
            KyantGlassSurface(backdrop!!, shape, KyantGlassRole.CHROME, Modifier.matchParentSize())
        } else {
            Surface(
                modifier = Modifier.matchParentSize(),
                shape = shape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp
            ) {}
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            actions.forEach { action ->
                val tint = when {
                    !action.enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    action.destructive -> MaterialTheme.colorScheme.error
                    else -> accent
                }
                Column(
                    modifier = Modifier.weight(1f).heightIn(min = 64.dp)
                        .clickable(enabled = action.enabled, role = Role.Button, onClick = action.onClick)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(action.icon, contentDescription = null, tint = tint)
                    Text(action.label, style = MaterialTheme.typography.labelSmall, color = tint)
                }
            }
        }
    }
}
