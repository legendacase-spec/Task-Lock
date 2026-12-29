package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.TaskCategory
import com.example.ui.TaskLockUiState
import com.example.ui.TodayTaskItem
import com.example.ui.components.TaskCheckRow

private enum class TaskFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    MOVEMENT("Movement"),
    MIND("Mind"),
    HYDRATION("Hydration"),
    ROUTINE("Routine"),
    SOCIAL("Social"),
    LEARNING("Learning"),
    CUSTOM("Custom"),
}

@Composable
fun TasksScreen(
    state: TaskLockUiState,
    onToggleTask: (Long) -> Unit,
    onTogglePin: (Long, Boolean) -> Unit,
    onPhotoProofRequested: (TodayTaskItem) -> Unit,
    onNoteRequested: (TodayTaskItem) -> Unit,
    onAddCustomTask: (title: String, category: TaskCategory, durationHint: String, photoProof: Boolean, note: Boolean, pinToday: Boolean) -> Unit,
    onDeleteCustomTask: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(TaskFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredTasks by remember(state.allTasks, searchQuery, activeFilter) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            state.allTasks.filter { item ->
                val matchesQuery = q.isEmpty() || item.task.title.lowercase().contains(q)
                val matchesFilter = when (activeFilter) {
                    TaskFilter.ALL -> true
                    TaskFilter.TODAY -> item.isPinnedToday
                    TaskFilter.CUSTOM -> item.task.isCustom
                    else -> item.task.category.equals(activeFilter.name, ignoreCase = true)
                }
                matchesQuery && matchesFilter
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Task Library",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${state.allTasks.size} habits · Complete extra tasks for +5m temp bonuses",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search 35+ healthy tasks...") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasks_search_input"),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TaskFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(filter.label) },
                        )
                    }
                }
            }

            if (filteredTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "No matching tasks",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Try another filter or add your own custom habit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filteredTasks, key = { it.task.id }) { item ->
                        TaskCheckRow(
                            item = item,
                            onToggle = { onToggleTask(item.task.id) },
                            onPhotoProofClick = { onPhotoProofRequested(item) },
                            onNoteClick = { onNoteRequested(item) },
                            trailingAction = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onTogglePin(item.task.id, item.isPinnedToday) },
                                    ) {
                                        Icon(
                                            imageVector = if (item.isPinnedToday) {
                                                Icons.Rounded.Bookmark
                                            } else {
                                                Icons.Rounded.BookmarkBorder
                                            },
                                            contentDescription = if (item.isPinnedToday) {
                                                "Remove from today"
                                            } else {
                                                "Add to today"
                                            },
                                            modifier = Modifier.size(20.dp),
                                            tint = if (item.isPinnedToday) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                    if (item.task.isCustom) {
                                        IconButton(onClick = { onDeleteCustomTask(item.task.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete custom task",
                                                modifier = Modifier.size(20.dp),
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddDialog = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("New Task") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_custom_task_fab"),
        )
    }

    if (showAddDialog) {
        AddCustomTaskDialog(
            onAdd = { title, category, hint, photo, note, pin ->
                showAddDialog = false
                onAddCustomTask(title, category, hint, photo, note, pin)
            },
            onDismiss = { showAddDialog = false },
        )
    }
}

@Composable
private fun AddCustomTaskDialog(
    onAdd: (String, TaskCategory, String, Boolean, Boolean, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var durationHint by remember { mutableStateOf("2 min") }
    var selectedCategory by remember { mutableStateOf(TaskCategory.CUSTOM) }
    var photoProof by remember { mutableStateOf(true) }
    var requiresNote by remember { mutableStateOf(false) }
    var pinToToday by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add custom task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task name") },
                    placeholder = { Text("e.g., Floss teeth or read 10 pages") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_task_title_input"),
                )
                OutlinedTextField(
                    value = durationHint,
                    onValueChange = { durationHint = it },
                    label = { Text("Duration or reps") },
                    placeholder = { Text("e.g., 3 min or 20 reps") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TaskCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Allow photo proof", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = photoProof, onCheckedChange = { photoProof = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Reflection note prompt", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = requiresNote, onCheckedChange = { requiresNote = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Add to today’s checklist", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = pinToToday, onCheckedChange = { pinToToday = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(title, selectedCategory, durationHint, photoProof, requiresNote, pinToToday)
                },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_add_task_button"),
            ) {
                Text("Add Task")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
