package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CategoryEntity
import com.example.data.TaskEntity
import com.example.data.TaskPriority
import com.example.data.TaskRepeat
import com.example.notifications.ReminderScheduler
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassEmptyState
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.GlassSearchField
import com.example.ui.components.SlidingDateTimePicker
import com.example.ui.theme.LocalPinotebookPalette
import com.example.util.DateTimeFormatters
import java.util.Calendar

@Composable
fun TasksScreen(
    tasks: List<TaskEntity>,
    categories: List<CategoryEntity>,
    searchQuery: String,
    selectedCategory: String,
    use24HourTime: Boolean,
    showEditorForTask: TaskEntity?,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onOpenNewTask: () -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onDismissEditor: () -> Unit,
    onSaveTask: (
        existingId: Long,
        title: String,
        details: String,
        category: String,
        priority: TaskPriority,
        dueAtMillis: Long?,
        reminderEnabled: Boolean,
        repeatRule: TaskRepeat
    ) -> Unit,
    onToggleComplete: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPinotebookPalette.current
    var pendingDelete by remember { mutableStateOf<TaskEntity?>(null) }

    val filteredTasks = remember(tasks, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        tasks.filter { task ->
            val catMatch = selectedCategory == "All" || task.category == selectedCategory
            val textMatch = q.isEmpty() ||
                task.title.lowercase().contains(q) ||
                task.details.lowercase().contains(q) ||
                task.category.lowercase().contains(q)
            catMatch && textMatch
        }
    }

    val categoryColorMap = remember(categories) {
        categories.associate { it.name to Color(it.colorHex) }
    }

    val upcomingCount = remember(tasks) {
        val now = System.currentTimeMillis()
        tasks.count { it.reminderEnabled && (it.dueAtMillis ?: 0L) > now }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Tasks",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = if (tasks.isEmpty()) "Plan with sliding reminders"
                    else "${tasks.size} open task${if (tasks.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }

            if (upcomingCount > 0) {
                GlassBadge(
                    text = "$upcomingCount alert${if (upcomingCount == 1) "" else "s"}",
                    color = palette.primary,
                    icon = Icons.Rounded.NotificationsActive
                )
            }
        }

        GlassSearchField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = stringResource(R.string.search_tasks_hint),
            testTag = "tasks_search_input"
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                GlassFilterChip(
                    label = "All",
                    selected = selectedCategory == "All",
                    onClick = { onCategorySelect("All") }
                )
            }
            items(categories, key = { it.name }) { cat ->
                GlassFilterChip(
                    label = cat.name,
                    selected = selectedCategory == cat.name,
                    dotColor = Color(cat.colorHex),
                    onClick = { onCategorySelect(cat.name) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                GlassEmptyState(
                    icon = Icons.Outlined.TaskAlt,
                    title = if (searchQuery.isNotBlank() || selectedCategory != "All")
                        "No matching tasks"
                    else stringResource(R.string.empty_tasks_title),
                    subtitle = if (searchQuery.isNotBlank() || selectedCategory != "All")
                        "Try another search term or category."
                    else stringResource(R.string.empty_tasks_subtitle),
                    actionLabel = if (searchQuery.isBlank() && selectedCategory == "All")
                        "Add Task" else null,
                    onActionClick = onOpenNewTask
                )
            }
        } else {
            val groupedTasks = remember(filteredTasks) {
                val now = System.currentTimeMillis()
                val todayCal = Calendar.getInstance()
                val overdue = mutableListOf<TaskEntity>()
                val today = mutableListOf<TaskEntity>()
                val upcoming = mutableListOf<TaskEntity>()
                val later = mutableListOf<TaskEntity>()
                filteredTasks.forEach { t ->
                    val due = t.dueAtMillis
                    when {
                        due == null -> later.add(t)
                        due < now -> overdue.add(t)
                        DateTimeFormatters.isSameDay(
                            todayCal,
                            Calendar.getInstance().apply { timeInMillis = due }
                        ) -> today.add(t)
                        else -> upcoming.add(t)
                    }
                }
                buildList {
                    if (overdue.isNotEmpty()) add("Overdue" to overdue)
                    if (today.isNotEmpty()) add("Today" to today)
                    if (upcoming.isNotEmpty()) add("Upcoming" to upcoming)
                    if (later.isNotEmpty()) add("No date" to later)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 104.dp, top = 4.dp)
            ) {
                groupedTasks.forEach { (sectionLabel, sectionTasks) ->
                    item(key = "section_$sectionLabel") {
                        Text(
                            text = "$sectionLabel (${sectionTasks.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (sectionLabel == "Overdue") palette.danger else palette.textSecondary,
                            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(sectionTasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            categoryColor = categoryColorMap[task.category] ?: palette.primary,
                            use24HourTime = use24HourTime,
                            onClick = { onEditTask(task) },
                            onToggleComplete = { onToggleComplete(task) },
                            onDelete = { pendingDelete = task }
                        )
                    }
                }
            }
        }
    }

    if (showEditorForTask != null) {
        TaskEditorBottomSheet(
            initialTask = showEditorForTask,
            categories = categories,
            use24HourTime = use24HourTime,
            onDismiss = onDismissEditor,
            onSave = { title, details, cat, priority, dueAt, remind, repeat ->
                onSaveTask(showEditorForTask.id, title, details, cat, priority, dueAt, remind, repeat)
                onDismissEditor()
            },
            onToast = onToast
        )
    }

    pendingDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = palette.surfaceElevated,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Delete task?") },
            text = { Text("Remove \"${task.title}\" and cancel its scheduled alert?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTask(task)
                        pendingDelete = null
                    }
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

@Composable
private fun TaskCard(
    task: TaskEntity,
    categoryColor: Color,
    use24HourTime: Boolean,
    onClick: () -> Unit,
    onToggleComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalPinotebookPalette.current
    val priority = TaskPriority.fromName(task.priority)
    val priorityColor = when (priority) {
        TaskPriority.HIGH -> palette.danger
        TaskPriority.MEDIUM -> palette.warning
        TaskPriority.LOW -> palette.tertiary
    }
    val dueMillis = task.dueAtMillis
    val isOverdue = dueMillis != null && dueMillis < System.currentTimeMillis()

    GlassCard(
        shape = RoundedCornerShape(18.dp),
        accentBorder = if (isOverdue) palette.danger.copy(alpha = 0.7f) else null,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_card_${task.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier.testTag("complete_task_${task.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = "Mark task complete",
                    tint = priorityColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 6.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (task.details.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = task.details,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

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
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(categoryColor)
                        )
                        Text(
                            text = task.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = categoryColor
                        )
                    }

                    if (dueMillis != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (task.reminderEnabled) Icons.Rounded.Alarm
                                else Icons.Rounded.NotificationsOff,
                                contentDescription = null,
                                tint = if (isOverdue) palette.danger else palette.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = DateTimeFormatters.formatDateTime(dueMillis, use24HourTime),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOverdue) palette.danger else palette.textSecondary
                            )
                        }
                    }

                    val repeat = TaskRepeat.fromName(task.repeatRule)
                    if (repeat != TaskRepeat.NONE) {
                        GlassBadge(
                            text = repeat.label,
                            color = palette.secondary,
                            horizontalPadding = 7.dp
                        )
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_task_${task.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete task",
                    tint = palette.textMuted,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorBottomSheet(
    initialTask: TaskEntity,
    categories: List<CategoryEntity>,
    use24HourTime: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        details: String,
        category: String,
        priority: TaskPriority,
        dueAtMillis: Long?,
        reminderEnabled: Boolean,
        repeatRule: TaskRepeat
    ) -> Unit,
    onToast: (String) -> Unit
) {
    val palette = LocalPinotebookPalette.current
    val context = LocalContext.current

    var title by remember { mutableStateOf(initialTask.title) }
    var details by remember { mutableStateOf(initialTask.details) }
    var category by remember {
        mutableStateOf(initialTask.category.ifBlank { categories.firstOrNull()?.name ?: "Personal" })
    }
    var priority by remember { mutableStateOf(TaskPriority.fromName(initialTask.priority)) }
    var repeatRule by remember { mutableStateOf(TaskRepeat.fromName(initialTask.repeatRule)) }
    var hasSchedule by remember { mutableStateOf(initialTask.dueAtMillis != null || initialTask.id == 0L) }
    var reminderEnabled by remember { mutableStateOf(initialTask.reminderEnabled || initialTask.id == 0L) }
    var selectedMillis by remember {
        mutableLongStateOf(
            initialTask.dueAtMillis ?: (System.currentTimeMillis() + 60 * 60_000L)
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToast("Notifications enabled for reminders")
        } else {
            onToast("Notifications are off · You can enable them in Settings")
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (initialTask.id == 0L) "New Task" else "Edit Task",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Surface(
                    onClick = {
                        if (reminderEnabled && hasSchedule && !ReminderScheduler.hasNotificationPermission(context)) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        onSave(
                            title,
                            details,
                            category,
                            priority,
                            if (hasSchedule) selectedMillis else null,
                            hasSchedule && reminderEnabled,
                            if (hasSchedule) repeatRule else TaskRepeat.NONE
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = palette.primary,
                    modifier = Modifier.testTag("save_task_button")
                ) {
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onPrimary,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }

            // Task title input
            GlassCard(shape = RoundedCornerShape(16.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    if (title.isEmpty()) {
                        Text(
                            text = "What do you want to do?",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textMuted
                        )
                    }
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it.take(160) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                        cursorBrush = SolidColor(palette.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_title_input")
                    )
                }
            }

            // Optional details
            GlassCard(shape = RoundedCornerShape(16.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    if (details.isEmpty()) {
                        Text(
                            text = "Details (optional)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted
                        )
                    }
                    BasicTextField(
                        value = details,
                        onValueChange = { details = it.take(1200) },
                        maxLines = 4,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textSecondary),
                        cursorBrush = SolidColor(palette.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_details_input")
                    )
                }
            }

            // Category chips
            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories, key = { it.name }) { cat ->
                    GlassFilterChip(
                        label = cat.name,
                        selected = category == cat.name,
                        dotColor = Color(cat.colorHex),
                        onClick = { category = cat.name }
                    )
                }
            }

            // Priority pills
            Text(
                text = "Priority",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TaskPriority.entries.forEach { p ->
                    val pColor = when (p) {
                        TaskPriority.HIGH -> palette.danger
                        TaskPriority.MEDIUM -> palette.warning
                        TaskPriority.LOW -> palette.tertiary
                    }
                    val selected = priority == p
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) pColor.copy(alpha = 0.22f) else palette.glassFill)
                            .border(
                                1.dp,
                                if (selected) pColor else palette.glassBorderTop.copy(alpha = 0.35f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { priority = p }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = p.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) pColor else palette.textSecondary
                        )
                    }
                }
            }

            // Schedule & Reminder toggle
            GlassCard(shape = RoundedCornerShape(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (hasSchedule && reminderEnabled) palette.primary else palette.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Notify me on time",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Offline device alarm at your chosen time",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                    Switch(
                        checked = hasSchedule && reminderEnabled,
                        onCheckedChange = { enabled ->
                            hasSchedule = enabled
                            reminderEnabled = enabled
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !ReminderScheduler.hasNotificationPermission(context)
                            ) {
                                notificationLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.onPrimary,
                            checkedTrackColor = palette.primary
                        ),
                        modifier = Modifier.testTag("task_reminder_switch")
                    )
                }
            }

            // Custom original sliding Date & Time Picker!
            if (hasSchedule) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Repeat",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    TaskRepeat.entries.forEach { option ->
                        GlassFilterChip(
                            label = option.label,
                            selected = repeatRule == option,
                            onClick = { repeatRule = option }
                        )
                    }
                }
                SlidingDateTimePicker(
                    selectedMillis = selectedMillis,
                    use24Hour = use24HourTime,
                    onDateTimeChange = { selectedMillis = it }
                )
            }
        }
    }
}
