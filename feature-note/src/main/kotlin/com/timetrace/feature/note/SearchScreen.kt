package com.timetrace.feature.note

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.repository.TagRepository
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.AccentFilterChip
import com.timetrace.core.ui.components.AccentTextButton
import com.timetrace.core.ui.components.EmptyState
import com.timetrace.core.ui.components.FloatingBarGroup
import com.timetrace.core.ui.components.FloatingScaffold
import com.timetrace.core.ui.components.FloatingSelectedPill
import com.timetrace.core.ui.components.FloatingTopBar
import com.timetrace.core.ui.components.HighlightedText
import com.timetrace.core.ui.components.SectionHeader
import com.timetrace.core.ui.components.TagChip
import com.timetrace.core.ui.components.appTopBarColors
import com.timetrace.core.ui.theme.LocalThemeAccent
import com.timetrace.core.ui.theme.LocalVisualSpec
import com.timetrace.core.ui.theme.VisualStyle
import com.timetrace.core.ui.util.rememberViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    noteRepository: NoteRepository,
    todoRepository: TodoRepository,
    tagRepository: TagRepository,
    settingsRepository: SettingsRepository,
    onOpenNote: (String, Int) -> Unit,
    onOpenTodo: (String) -> Unit,
    onBack: () -> Unit
) {
    val viewModel = rememberViewModel {
        SearchViewModel(noteRepository, todoRepository, tagRepository, settingsRepository)
    }
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val tagFilter by viewModel.tag.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    // Only trust hits that belong to the text currently in the field; see SearchResults.
    val trimmedQuery = query.trim()
    val hitsAreCurrent = results.query == trimmedQuery && results.tag == tagFilter

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    FloatingScaffold(
        topBar = {
            Column {
                FloatingTopBar(
                    searchField = true,
                    title = {
                        TextField(
                            value = query,
                            onValueChange = viewModel::onQueryChange,
                            placeholder = { Text("搜索备忘和待办，可输拼音") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { viewModel.commitQuery() }),
                            colors = TextFieldDefaults.colors(
                                cursorColor = LocalThemeAccent.current,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                        }
                    },
                    actions = if (query.isEmpty()) null else ({
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "清除")
                        }
                    }),
                    colors = appTopBarColors()
                )
                FloatingBarGroup {
                    GlassSegmentedSwitch(
                        options = listOf(
                            SegmentedOption(SearchFilter.ALL, "全部"),
                            SegmentedOption(SearchFilter.NOTES, "备忘"),
                            SegmentedOption(SearchFilter.TODOS, "待办")
                        ),
                        selected = filter,
                        onSelect = viewModel::onFilterChange
                    )
                    if (tags.isNotEmpty()) {
                        val liquid = LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(
                                    horizontal = if (liquid) 8.dp else 16.dp,
                                    vertical = if (liquid) 6.dp else 4.dp
                                ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SearchTag(
                                selected = tagFilter == null,
                                onClick = { viewModel.onTagChange(null) },
                                label = "全部标签"
                            )
                            tags.forEach { entry ->
                                SearchTag(
                                    selected = tagFilter == entry.name,
                                    onClick = {
                                        viewModel.onTagChange(if (tagFilter == entry.name) null else entry.name)
                                    },
                                    label = entry.name
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize()) {

            when {
                query.isBlank() -> {
                    if (history.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                            EmptyState(
                                icon = Icons.Outlined.Search,
                                title = "搜索标题和正文",
                                subtitle = "关键词或拼音首字母，如 hyjl"
                            )
                        }
                    } else {
                        LazyColumn(contentPadding = padding) {
                            item {
                                SectionHeader(
                                    title = "搜索历史",
                                    action = {
                                        AccentTextButton(onClick = viewModel::clearHistory) { Text("清空") }
                                    }
                                )
                            }
                            items(history) { term ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.useHistory(term) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Outlined.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(term, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }

                // The newest query is still in flight: show nothing rather than the
                // previous query's hits, which is what made the list flash.
                !hitsAreCurrent -> Unit

                results.isEmpty -> {
                    Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                        EmptyState(icon = Icons.Outlined.Search, title = "没有找到「$query」")
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = 32.dp)
                    ) {
                        if (results.notes.isNotEmpty()) {
                            item { SectionHeader(title = "备忘 · ${results.notes.size}") }
                            items(results.notes, key = { it.id }) { note ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.commitQuery()
                                            val offset = trimmedQuery.takeIf { it.isNotEmpty() }
                                                ?.let { note.content.indexOf(it, ignoreCase = true) }
                                                ?.coerceAtLeast(0) ?: 0
                                            onOpenNote(note.id, offset)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    HighlightedText(
                                        text = notePreviewTitle(note),
                                        query = trimmedQuery,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1
                                    )
                                    val summary = remember(note, trimmedQuery) {
                                        val match = if (trimmedQuery.isEmpty()) null else {
                                            note.content.lineSequence()
                                                .filter { it.contains(trimmedQuery, ignoreCase = true) }
                                                .mapNotNull(::formatPreviewLine)
                                                .firstOrNull()
                                        }
                                        match ?: notePreviewSummary(note, firstLineAsTitle = false)
                                    }
                                    if (summary.isNotBlank()) {
                                        HighlightedText(
                                            text = summary,
                                            query = trimmedQuery,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = TimeUtils.formatRelative(note.updatedAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        note.tags.forEach { tag -> TagChip(text = tag.name) }
                                        // Search still finds archived memos (only deleted
                                        // rows are excluded), so the row has to say where it
                                        // went or it looks like a memo the list lost.
                                        if (note.isArchived) TagChip(text = "已归档")
                                    }
                                }
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                )
                            }
                        }
                        if (results.todos.isNotEmpty()) {
                            item { SectionHeader(title = "待办 · ${results.todos.size}") }
                            items(results.todos, key = { it.id }) { todo ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.commitQuery()
                                            onOpenTodo(todo.id)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    HighlightedText(
                                        text = todo.title,
                                        query = query,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1
                                    )
                                    if (todo.note.isNotBlank()) {
                                        HighlightedText(
                                            text = todo.note,
                                            query = query,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2
                                        )
                                    }
                                    Text(
                                        text = TimeUtils.describeDay(todo.date) +
                                            (if (todo.isDone) " · 已完成" else ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchTag(label: String, selected: Boolean, onClick: () -> Unit) {
    if (LocalVisualSpec.current.style != VisualStyle.LIQUID_GLASS) {
        AccentFilterChip(selected = selected, onClick = onClick, label = { Text(label) })
        return
    }
    Box(
        modifier = Modifier.height(32.dp).clip(CircleShape)
            .selectable(selected = selected, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) FloatingSelectedPill(Modifier.matchParentSize(), shape = CircleShape) {}
        Text(
            label,
            modifier = Modifier.padding(horizontal = 12.dp),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
