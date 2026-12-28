package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppSettings
import com.example.data.CategoryEntity
import com.example.data.NoteEntity
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassEmptyState
import com.example.ui.components.GlassSearchField
import com.example.ui.components.ManageListsSheet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPinotebookPalette
import com.example.util.DateTimeFormatters
import com.example.util.ThumbnailCache
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotesScreen(
    notes: List<NoteEntity>,
    categories: List<CategoryEntity>,
    searchQuery: String,
    selectedCategory: String,
    settings: AppSettings,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onNoteClick: (Long) -> Unit,
    onNewNote: () -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onMarkComplete: (NoteEntity) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit,
    onAddCategory: (String, Long) -> Unit,
    onReorderCategories: (List<CategoryEntity>) -> Unit,
    onRenameOrRecolorCategory: (String, String, Long) -> Unit,
    onUpdateCategoryColor: (String, Long) -> Unit,
    onDeleteCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPinotebookPalette.current
    var pendingDelete by remember { mutableStateOf<NoteEntity?>(null) }
    var showManageLists by remember { mutableStateOf(false) }

    val filteredNotes = remember(notes, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        notes.filter { note ->
            val catMatch = when (selectedCategory) {
                "All" -> true
                "Starred" -> note.isPinned
                else -> note.category == selectedCategory
            }
            val textMatch = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                note.plainPreview.lowercase().contains(q) ||
                note.category.lowercase().contains(q)
            catMatch && textMatch
        }
    }

    val categoryColorMap = remember(categories) {
        categories.associate { it.name to Color(it.colorHex) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Pinotebook",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = if (notes.isEmpty()) "Offline notes & ideas"
                    else "${notes.size} active note${if (notes.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                GlassBadge(
                    text = if (settings.batterySaver) "Saver" else "Offline",
                    color = if (settings.batterySaver) palette.warning else palette.success,
                    icon = Icons.Rounded.WifiOff
                )
                IconButton(
                    onClick = { showManageLists = true },
                    modifier = Modifier.testTag("manage_lists_top_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Reorder or edit lists",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Google Tasks-style horizontal reorderable top tab bar with highlight underline
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("notes_horizontal_topbar"),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Starred / Pinned tab
            item(key = "tab_starred") {
                TopBarUnderlineTab(
                    label = "",
                    icon = Icons.Rounded.Star,
                    selected = selectedCategory == "Starred",
                    highlightColor = palette.warning,
                    onClick = { onCategorySelect("Starred") },
                    onLongClick = { showManageLists = true },
                    testTag = "note_tab_starred"
                )
            }

            // All notes tab
            item(key = "tab_all") {
                TopBarUnderlineTab(
                    label = "All",
                    selected = selectedCategory == "All",
                    highlightColor = palette.primary,
                    onClick = { onCategorySelect("All") },
                    onLongClick = { showManageLists = true },
                    testTag = "note_filter_all"
                )
            }

            // User-ordered highlighted list tabs
            items(categories, key = { "tab_${it.name}" }) { cat ->
                val catColor = Color(cat.colorHex)
                TopBarUnderlineTab(
                    label = cat.name,
                    dotColor = catColor,
                    selected = selectedCategory == cat.name,
                    highlightColor = catColor,
                    onClick = { onCategorySelect(cat.name) },
                    onLongClick = { showManageLists = true },
                    testTag = "note_filter_${cat.name.lowercase()}"
                )
            }

            // "+ New list" button just like Google Tasks
            item(key = "tab_new_list") {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showManageLists = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("topbar_new_list_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create or reorder lists",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "New list",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        // Hairline divider under the Google Tasks top bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.glassBorderTop.copy(alpha = 0.25f))
        )

        Spacer(modifier = Modifier.height(10.dp))

        GlassSearchField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = stringResource(R.string.search_notes_hint),
            testTag = "notes_search_input"
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredNotes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                GlassEmptyState(
                    icon = Icons.Outlined.Description,
                    title = when {
                        selectedCategory == "Starred" -> "No starred notes yet"
                        searchQuery.isNotBlank() || selectedCategory != "All" -> "No matching notes"
                        else -> stringResource(R.string.empty_notes_title)
                    },
                    subtitle = when {
                        selectedCategory == "Starred" -> "Tap the pin icon on any note to keep it highlighted here."
                        searchQuery.isNotBlank() || selectedCategory != "All" -> "Try another list or clear your search."
                        else -> stringResource(R.string.empty_notes_subtitle)
                    },
                    actionLabel = if (searchQuery.isBlank() && selectedCategory == "All")
                        "Create Note" else null,
                    onActionClick = onNewNote
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (settings.compactCards) 8.dp else 12.dp),
                contentPadding = PaddingValues(bottom = 104.dp, top = 2.dp)
            ) {
                items(
                    items = filteredNotes,
                    key = { it.id },
                    contentType = { "note_card" }
                ) { note ->
                    val dotColor = categoryColorMap[note.category] ?: palette.primary
                    NoteCard(
                        note = note,
                        categoryColor = dotColor,
                        compact = settings.compactCards,
                        showPreview = settings.showNotePreview,
                        onClick = { onNoteClick(note.id) },
                        onTogglePin = { onTogglePin(note) },
                        onMarkComplete = { onMarkComplete(note) },
                        onDelete = {
                            if (settings.confirmBeforeDelete) {
                                pendingDelete = note
                            } else {
                                onDeleteNote(note)
                            }
                        }
                    )
                }
            }
        }
    }

    if (showManageLists) {
        ManageListsSheet(
            categories = categories,
            onDismiss = { showManageLists = false },
            onAddList = onAddCategory,
            onReorderLists = onReorderCategories,
            onRenameOrRecolor = onRenameOrRecolorCategory,
            onUpdateColorOnly = onUpdateCategoryColor,
            onDeleteList = onDeleteCategory
        )
    }

    pendingDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = palette.surfaceElevated,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Delete note?") },
            text = {
                Text(
                    "\"${note.title.ifBlank { "Untitled Note" }}\" and its attached photos will be removed from this device."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteNote(note)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_note")
                ) {
                    Text("Delete", color = palette.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopBarUnderlineTab(
    label: String,
    selected: Boolean,
    highlightColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    dotColor: Color? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    testTag: String
) {
    val palette = LocalPinotebookPalette.current

    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
            .background(if (selected) highlightColor.copy(alpha = 0.12f) else Color.Transparent)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.padding(top = 10.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = "Starred notes",
                    tint = if (selected) highlightColor else palette.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (selected) highlightColor else dotColor.copy(alpha = 0.7f))
                )
            }
            if (label.isNotEmpty()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) highlightColor else palette.textSecondary,
                    maxLines = 1
                )
            }
        }
        // Iconic Google Tasks bottom highlight bar
        Box(
            modifier = Modifier
                .width(if (icon != null && label.isEmpty()) 22.dp else 36.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                .background(if (selected) highlightColor else Color.Transparent)
        )
    }
}

@Composable
private fun NoteCard(
    note: NoteEntity,
    categoryColor: Color,
    compact: Boolean,
    showPreview: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onMarkComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalPinotebookPalette.current
    val firstImagePath = remember(note.id, note.updatedAtMillis, note.imageCount) {
        ThumbnailCache.getFirstImagePath(note)
    }

    GlassCard(
        shape = RoundedCornerShape(if (compact) 15.dp else 20.dp),
        accentBorder = if (note.isPinned) categoryColor else null,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("note_card_${note.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (compact) 12.dp else 16.dp,
                    end = 6.dp,
                    top = if (compact) 9.dp else 13.dp,
                    bottom = if (compact) 4.dp else 8.dp
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(categoryColor.copy(alpha = 0.14f))
                                .border(0.5.dp, categoryColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(categoryColor)
                            )
                            Text(
                                text = note.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = categoryColor
                            )
                        }

                        if (note.useMonospace) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = "Monospace note",
                                tint = palette.textMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        if (note.imageCount > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = "Attached photos",
                                    tint = palette.secondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${note.imageCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.secondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(if (compact) 4.dp else 7.dp))

                    Text(
                        text = note.title.ifBlank { "Untitled Note" },
                        style = if (compact) MaterialTheme.typography.titleSmall
                        else MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (showPreview && note.plainPreview.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = note.plainPreview,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = if (note.useMonospace) JetBrainsMonoFontFamily
                                else MaterialTheme.typography.bodyMedium.fontFamily
                            ),
                            color = palette.textSecondary,
                            maxLines = if (compact) 1 else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (firstImagePath != null) {
                    AsyncImage(
                        model = File(firstImagePath),
                        contentDescription = "Note thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (compact) 48.dp else 64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                1.dp,
                                palette.glassBorderTop.copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp)
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = DateTimeFormatters.formatDateTime(note.updatedAtMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.testTag("pin_note_${note.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                            tint = if (note.isPinned) categoryColor else palette.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onMarkComplete,
                        modifier = Modifier.testTag("complete_note_${note.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircleOutline,
                            contentDescription = "Mark note complete",
                            tint = palette.success,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_note_${note.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete note",
                            tint = palette.textMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
