package com.timetrace.feature.note

import com.timetrace.core.ui.components.FloatingTopBar
import com.timetrace.core.ui.components.FloatingScaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.data.repository.PrivateNoteRepository
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.ui.components.appTopBarColors
import com.timetrace.core.ui.util.rememberViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateEditorScreen(
    privateNotes: PrivateNoteRepository,
    folderRepository: FolderRepository,
    settingsRepository: SettingsRepository,
    noteId: String?,
    onBack: () -> Unit
) {
    SecureWindowEffect()

    val viewModel = rememberViewModel(key = noteId ?: "new_private_note") {
        PrivateEditorViewModel(privateNotes, folderRepository)
    }
    val loadState by viewModel.loadState.collectAsStateWithLifecycle()
    val locked by viewModel.locked.collectAsState()
    LaunchedEffect(noteId) { viewModel.load(noteId) }

    if (!locked && loadState == PrivateEditorViewModel.LoadState.READY) {
        EditorCore(viewModel, settingsRepository, ready = true, onBack = onBack)
        return
    }
    FloatingScaffold(paperOnly = true, topBar = {
        FloatingTopBar(
            title = { Text("私密备忘") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                }
            },
            colors = appTopBarColors()
        )
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).padding(16.dp), contentAlignment = Alignment.Center) {
            when {
                locked -> LockedBanner()
                loadState == PrivateEditorViewModel.LoadState.UNAVAILABLE -> Text("无法打开这条私密备忘")
                else -> Text("加载中…")
            }
        }
    }
}

@Composable
private fun LockedBanner() {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "隐私已上锁，请返回解锁后再编辑。",
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer
        )
    }
}
