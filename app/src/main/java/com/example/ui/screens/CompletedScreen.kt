package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CategoryEntity
import com.example.data.NoteEntity
import com.example.data.TaskEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassEmptyState
import com.example.ui.theme.LocalPinotebookPalette
import com.example.util.DateTimeFormatters

enum class CompletedFilter(val label: String) {
    ALL("All"),
    NOTES("Notes"),
    TASKS("Tasks")
}

private sealed class CompletedEntry(val category: String, val completedAt: Long) {
    data class Note(val entity: NoteEntity) : CompletedEntry(
        category = entity.category.ifBlank { "Personal" },
        completedAt = entity.completedAtMillis ?: entity.updatedAtMillis
    )

    data class Task(val entity: TaskEntity) : CompletedEntry(
        category = entity.category.ifBlank { "Personal" },
        completedAt = entity.completedAtMillis ?: entity.updatedAtMillis
    )
}

@Composable
fun CompletedScreen(
    completedNotes: List<NoteEntity>,
    completedTasks: List<TaskEntity>,
    categories: List<CategoryEntity>,
    onOpenNote: (Long) -> Unit,
    onRestoreNote: (NoteEntity) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit,
    onRestoreTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onClearAllCompleted: (List<NoteEntity>) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPinotebookPalette.current
    var filter by remember { mutableStateOf(CompletedFilter.ALL) }
    var showClearDialog by remember { mutableStateOf(false) }
    val collapsedGroups = remember { mutableStateMapOf<String, Boolean>() }

    val categoryColorMap = remember(categories) {
        categories.associate { it.name to Color(it.colorHex) }
    }

    val groupedEntries = remember(completedNotes, completedTasks, filter) {
        val entries = buildList {
            if (filter != CompletedFilter.TASKS) {
                completedNotes.forEach { add(CompletedEntry.Note(it)) }
            }
            if (filter != CompletedFilter.NOTES) {
                completedTasks.forEach { add(CompletedEntry.Task(it)) }
            }
        }
        entries
            .sortedByDescending { it.completedAt }
            .groupBy { it.category }
            .toSortedMap()
    }

    val totalCount = completedNotes.size + completedTasks.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Completed",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = if (totalCount == 0) "Grouped by category"
                    else "$totalCount completed item${if (totalCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }

            if (totalCount > 0) {
                IconButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.testTag("clear_completed_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = "Clear all completed",
                        tint = palette.danger
                    )
                }
            }
        }

        // Segmented filter pill
        GlassCard(
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CompletedFilter.entries.forEach { tab ->
                    val selected = filter == tab
                    val count = when (tab) {
                        CompletedFilter.ALL -> totalCount
                        CompletedFilter.NOTES -> completedNotes.size
                        CompletedFilter.TASKS -> completedTasks.size
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (selected) palette.primaryContainer else Color.Transparent)
                            .border(
                                1.dp,
                                if (selected) palette.primary.copy(alpha = 0.6f) else Color.Transparent,
                                RoundedCornerShape(11.dp)
                            )
                            .clickable { filter = tab }
                            .padding(vertical = 9.dp)
                            .testTag("completed_filter_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${tab.label} ($count)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) palette.textPrimary else palette.textSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (groupedEntries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                GlassEmptyState(
                    icon = Icons.Outlined.Inventory2,
                    title = stringResource(R.string.empty_completed_title),
                    subtitle = stringResource(R.string.empty_completed_subtitle)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 104.dp, top = 4.dp)
            ) {
                groupedEntries.forEach { (catName, entries) ->
                    item(key = "group_$catName") {
                        val catColor = categoryColorMap[catName] ?: palette.primary
                        val isCollapsed = collapsedGroups[catName] == true

                        GlassCard(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Category group header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { collapsedGroups[catName] = !isCollapsed }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(catColor)
                                        )
                                        Text(
                                            text = catName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(catColor.copy(alpha = 0.16f))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "${entries.size}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = catColor
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (isCollapsed) Icons.Rounded.ExpandMore
                                        else Icons.Rounded.ExpandLess,
                                        contentDescription = if (isCollapsed) "Expand group" else "Collapse group",
                                        tint = palette.textSecondary
                                    )
                                }

                                AnimatedVisibility(visible = !isCollapsed) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 6.dp, bottom = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        entries.forEach { entry ->
                                            CompletedItemRow(
                                                entry = entry,
                                                onOpenNote = onOpenNote,
                                                onRestoreNote = onRestoreNote,
                                                onDeleteNote = onDeleteNote,
                                                onRestoreTask = onRestoreTask,
                                                onDeleteTask = onDeleteTask
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = palette.surfaceElevated,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Clear all completed?") },
            text = {
                Text("This permanently deletes all $totalCount completed notes and tasks from this device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllCompleted(completedNotes)
                        showClearDialog = false
                    }
                ) {
                    Text("Clear All", color = palette.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun CompletedItemRow(
    entry: CompletedEntry,
    onOpenNote: (Long) -> Unit,
    onRestoreNote: (NoteEntity) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit,
    onRestoreTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit
) {
    val palette = LocalPinotebookPalette.current

    val title = when (entry) {
        is CompletedEntry.Note -> entry.entity.title.ifBlank { "Untitled Note" }
        is CompletedEntry.Task -> entry.entity.title
    }
    val typeLabel = when (entry) {
        is CompletedEntry.Note -> "Note"
        is CompletedEntry.Task -> "Task"
    }
    val icon = when (entry) {
        is CompletedEntry.Note -> Icons.Rounded.Description
        is CompletedEntry.Task -> Icons.Rounded.TaskAlt
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.backgroundDeep.copy(alpha = 0.42f))
            .clickable {
                if (entry is CompletedEntry.Note) onOpenNote(entry.entity.id)
            }
            .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = palette.success,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    textDecoration = TextDecoration.LineThrough
                ),
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.textMuted,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "$typeLabel · ${DateTimeFormatters.formatDateTime(entry.completedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
        }
        IconButton(
            onClick = {
                when (entry) {
                    is CompletedEntry.Note -> onRestoreNote(entry.entity)
                    is CompletedEntry.Task -> onRestoreTask(entry.entity)
                }
            }
        ) {
            Icon(
                imageVector = Icons.Rounded.Restore,
                contentDescription = "Restore item",
                tint = palette.primary,
                modifier = Modifier.size(19.dp)
            )
        }
        IconButton(
            onClick = {
                when (entry) {
                    is CompletedEntry.Note -> onDeleteNote(entry.entity)
                    is CompletedEntry.Task -> onDeleteTask(entry.entity)
                }
            }
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete completed item",
                tint = palette.textMuted,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}
