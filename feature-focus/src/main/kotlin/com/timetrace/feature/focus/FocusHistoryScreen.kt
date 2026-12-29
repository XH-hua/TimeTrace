package com.timetrace.feature.focus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.model.FocusSession
import com.timetrace.core.data.repository.FocusRepository
import com.timetrace.core.ui.components.FloatingScaffold
import com.timetrace.core.ui.components.FloatingTopBar
import com.timetrace.core.ui.components.appTopBarColors
import com.timetrace.core.ui.theme.LocalThemeAccent
import com.timetrace.core.ui.theme.panelColor
import com.timetrace.core.ui.theme.panelShape
import com.timetrace.core.ui.util.rememberViewModel
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusHistoryScreen(repository: FocusRepository, onBack: () -> Unit) {
    val viewModel = rememberViewModel { FocusHistoryViewModel(repository) }
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    FloatingScaffold(topBar = {
        FloatingTopBar(
            title = { Text("专注记录") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "返回") } },
            colors = appTopBarColors()
        )
    }) { padding ->
        if (sessions.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                com.timetrace.core.ui.components.EmptyState(Icons.Outlined.History, "还没有专注记录")
            }
        } else LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(top = padding.calculateTopPadding() + 8.dp, bottom = 8.dp)) {
            items(sessions, key = { it.id }) { session -> FocusSessionCard(session) }
        }
    }
}

@Composable
private fun FocusSessionCard(session: FocusSession) {
    val formatter = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT, Locale.getDefault())
    val time = formatter.format(Date(session.startAt))
    val accent = LocalThemeAccent.current
    Surface(
        shape = panelShape(),
        color = accent.copy(alpha = 0.045f).compositeOver(panelColor(elevated = true)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(session.todoTitle?.takeIf(String::isNotBlank) ?: "自由专注", style = MaterialTheme.typography.titleSmall)
                Text(time, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${session.actualMinutes} 分钟",
                    color = if (session.completed) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum")
                )
                Text(if (session.completed) "已完成" else "提前结束", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private class FocusHistoryViewModel(repository: FocusRepository) : androidx.lifecycle.ViewModel() {
    val sessions = repository.observeRecentFocus().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
