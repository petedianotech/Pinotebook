package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CategoryEntity
import com.example.ui.theme.LocalPinotebookPalette

val LIST_HIGHLIGHT_SWATCHES = listOf(
    0xFF38BDF8L,
    0xFF818CF8L,
    0xFF34D399L,
    0xFFFBBF24L,
    0xFFC084FCL,
    0xFFFB7185L,
    0xFFFAB387L,
    0xFF88C0D0L
)

/**
 * Google Tasks-inspired sheet to create, reorder, color-highlight, rename, and delete
 * the horizontal top bar note lists safely (deleted lists reassign notes to Personal).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageListsSheet(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onAddList: (String, Long) -> Unit,
    onReorderLists: (List<CategoryEntity>) -> Unit,
    onRenameOrRecolor: (oldName: String, newName: String, colorHex: Long) -> Unit,
    onUpdateColorOnly: (name: String, colorHex: Long) -> Unit,
    onDeleteList: (String) -> Unit
) {
    val palette = LocalPinotebookPalette.current
    var newListName by remember { mutableStateOf("") }
    var newListColor by remember { mutableLongStateOf(LIST_HIGHLIGHT_SWATCHES.first()) }
    var editingList by remember { mutableStateOf<CategoryEntity?>(null) }
    var editName by remember { mutableStateOf("") }
    var editColor by remember { mutableLongStateOf(LIST_HIGHLIGHT_SWATCHES.first()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surfaceElevated,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Manage Top Bar Lists",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )
            Text(
                text = "Reorder, create, highlight with colors, or delete lists. Deleting moves notes safely to Personal.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            // Create new list card
            GlassCard(shape = RoundedCornerShape(16.dp), accentBorder = palette.primary.copy(alpha = 0.45f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.backgroundDeep.copy(alpha = 0.65f))
                                .border(
                                    1.dp,
                                    palette.glassBorderTop.copy(alpha = 0.35f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            if (newListName.isEmpty()) {
                                Text(
                                    text = "New list name (e.g. Snippets)…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textMuted
                                )
                            }
                            BasicTextField(
                                value = newListName,
                                onValueChange = { newListName = it.take(24) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                                cursorBrush = SolidColor(palette.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("new_list_name_input")
                            )
                        }
                        Surface(
                            onClick = {
                                if (newListName.isNotBlank()) {
                                    onAddList(newListName.trim(), newListColor)
                                    newListName = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.primary,
                            modifier = Modifier.testTag("add_list_button")
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Create list",
                                    tint = palette.onPrimary
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LIST_HIGHLIGHT_SWATCHES.forEach { hex ->
                            val selected = newListColor == hex
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (selected) 2.5.dp else 0.dp,
                                        color = if (selected) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { newListColor = hex }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Existing lists with Up/Down reorder, color edit, rename, delete
            categories.forEachIndexed { index, cat ->
                val catColor = Color(cat.colorHex)
                val isEditing = editingList?.name == cat.name

                GlassCard(
                    shape = RoundedCornerShape(16.dp),
                    accentBorder = if (isEditing) catColor else null
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragIndicator,
                                contentDescription = null,
                                tint = palette.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(catColor)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )

                            IconButton(
                                enabled = index > 0,
                                onClick = {
                                    val mutable = categories.toMutableList()
                                    val item = mutable.removeAt(index)
                                    mutable.add(index - 1, item)
                                    onReorderLists(mutable)
                                },
                                modifier = Modifier.testTag("move_list_up_${cat.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Move ${cat.name} left",
                                    tint = if (index > 0) palette.textPrimary else palette.textMuted.copy(alpha = 0.3f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                enabled = index < categories.lastIndex,
                                onClick = {
                                    val mutable = categories.toMutableList()
                                    val item = mutable.removeAt(index)
                                    mutable.add(index + 1, item)
                                    onReorderLists(mutable)
                                },
                                modifier = Modifier.testTag("move_list_down_${cat.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "Move ${cat.name} right",
                                    tint = if (index < categories.lastIndex) palette.textPrimary else palette.textMuted.copy(alpha = 0.3f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (isEditing) {
                                        editingList = null
                                    } else {
                                        editingList = cat
                                        editName = cat.name
                                        editColor = cat.colorHex
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit ${cat.name}",
                                    tint = palette.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (cat.name != "Personal") {
                                IconButton(
                                    onClick = { onDeleteList(cat.name) },
                                    modifier = Modifier.testTag("delete_list_${cat.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete ${cat.name}",
                                        tint = palette.danger,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (isEditing) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (cat.name != "Personal") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(palette.backgroundDeep.copy(alpha = 0.65f))
                                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                        ) {
                                            BasicTextField(
                                                value = editName,
                                                onValueChange = { editName = it.take(24) },
                                                singleLine = true,
                                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                    color = palette.textPrimary
                                                ),
                                                cursorBrush = SolidColor(palette.primary),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        Surface(
                                            onClick = {
                                                onRenameOrRecolor(cat.name, editName, editColor)
                                                editingList = null
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = palette.primary
                                        ) {
                                            Box(
                                                modifier = Modifier.size(44.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Save list",
                                                    tint = palette.onPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LIST_HIGHLIGHT_SWATCHES.forEach { hex ->
                                        val selected = editColor == hex
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Color(hex))
                                                .border(
                                                    width = if (selected) 2.dp else 0.dp,
                                                    color = if (selected) Color.White else Color.Transparent,
                                                    shape = CircleShape
                                                )
                                                .clickable {
                                                    editColor = hex
                                                    if (cat.name == "Personal") {
                                                        onUpdateColorOnly(cat.name, hex)
                                                    }
                                                }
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
