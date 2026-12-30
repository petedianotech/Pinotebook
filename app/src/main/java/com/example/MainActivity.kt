package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.content.IntentCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.TaskEntity
import com.example.ui.MainTab
import com.example.ui.PinotebookViewModel
import com.example.ui.components.GlassBackground
import com.example.ui.screens.CompletedScreen
import com.example.ui.screens.NoteEditorScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.ThemesSettingsScreen
import com.example.ui.theme.LocalPinotebookPalette
import com.example.ui.theme.PinotebookTheme
import com.example.ui.theme.PinotebookThemes

class MainActivity : ComponentActivity() {
    private val viewModel: PinotebookViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        handleIncomingIntent(intent, isFreshLaunch = savedInstanceState == null)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val palette = remember(settings.themeId) { PinotebookThemes.byId(settings.themeId) }

            PinotebookTheme(
                palette = palette,
                batterySaver = settings.batterySaver
            ) {
                PinotebookRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent, isFreshLaunch = true)
    }

    private fun handleIncomingIntent(intent: Intent?, isFreshLaunch: Boolean) {
        if (intent == null) return
        if (intent.getStringExtra("open_tab") == "tasks") {
            viewModel.selectTab(MainTab.TASKS)
            return
        }
        if (isFreshLaunch && intent.action == Intent.ACTION_SEND) {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            val sharedTitle = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
            val sharedImage = if (intent.type?.startsWith("image/") == true) {
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                null
            }
            if (sharedText.isNotBlank() || sharedImage != null) {
                viewModel.createNoteFromSharedContent(
                    title = sharedTitle,
                    sharedText = sharedText,
                    imageUri = sharedImage
                )
            }
        }
    }
}

private data class NavDestination(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(MainTab.NOTES, "Notes", Icons.Rounded.Description, Icons.Outlined.Description),
    NavDestination(MainTab.TASKS, "Tasks", Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt),
    NavDestination(MainTab.COMPLETED, "Done", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
    NavDestination(MainTab.THEMES, "Settings", Icons.Rounded.Palette, Icons.Outlined.Palette)
)

@Composable
private fun PinotebookRoot(viewModel: PinotebookViewModel) {
    val palette = LocalPinotebookPalette.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val activeNotes by viewModel.activeNotes.collectAsStateWithLifecycle()
    val completedNotes by viewModel.completedNotes.collectAsStateWithLifecycle()
    val activeTasks by viewModel.activeTasks.collectAsStateWithLifecycle()
    val completedTasks by viewModel.completedTasks.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val totalNoteCount by viewModel.totalNoteCount.collectAsStateWithLifecycle()
    val totalTaskCount by viewModel.totalTaskCount.collectAsStateWithLifecycle()
    val cacheSizeBytes by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()
    val noteSearch by viewModel.noteSearch.collectAsStateWithLifecycle()
    val selectedNoteCat by viewModel.selectedNoteCategory.collectAsStateWithLifecycle()
    val taskSearch by viewModel.taskSearch.collectAsStateWithLifecycle()
    val selectedTaskCat by viewModel.selectedTaskCategory.collectAsStateWithLifecycle()
    val editingNoteId by viewModel.editingNoteId.collectAsStateWithLifecycle()

    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    GlassBackground {
        val currentNoteId = editingNoteId
        if (currentNoteId != null) {
            NoteEditorScreen(
                noteId = currentNoteId,
                defaultMonospace = settings.defaultMonospace,
                defaultCategory = settings.defaultCategory,
                editorFontSizeSp = settings.editorFontSizeSp,
                autoSaveDelayMs = settings.autoSaveDelayMs,
                categories = categories,
                onLoadNote = viewModel::loadNote,
                onSaveNote = viewModel::saveNoteSuspend,
                onImportPhoto = viewModel::importPickedPhoto,
                onToast = viewModel::showToast,
                onBack = viewModel::closeNoteEditor
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 78.dp, start = 16.dp, end = 16.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = palette.surfaceElevated,
                    contentColor = palette.textPrimary,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 700.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        ) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = palette.surfaceElevated,
                                contentColor = palette.textPrimary,
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                    },
                    floatingActionButton = {
                        if (selectedTab == MainTab.NOTES || selectedTab == MainTab.TASKS) {
                            FloatingActionButton(
                                onClick = {
                                    if (selectedTab == MainTab.NOTES) {
                                        viewModel.openNewNote()
                                    } else {
                                        editingTask = TaskEntity(
                                            category = settings.defaultCategory.ifBlank {
                                                categories.firstOrNull()?.name ?: "Personal"
                                            },
                                            priority = settings.defaultTaskPriority
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary,
                                elevation = FloatingActionButtonDefaults.elevation(
                                    defaultElevation = if (settings.batterySaver) 0.dp else 6.dp
                                ),
                                modifier = Modifier
                                    .windowInsetsPadding(if (useRail) WindowInsets.navigationBars else WindowInsets(0))
                                    .border(
                                        1.dp,
                                        palette.textPrimary.copy(alpha = 0.25f),
                                        RoundedCornerShape(18.dp)
                                    )
                                    .testTag("main_fab")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = if (selectedTab == MainTab.NOTES) "New note" else "New task",
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = if (settings.batterySaver) palette.surface
                                else palette.background.copy(alpha = 0.90f),
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars,
                                modifier = Modifier.border(
                                    width = 0.5.dp,
                                    color = palette.glassBorderTop.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                                )
                            ) {
                                NAV_DESTINATIONS.forEach { dest ->
                                    val selected = selectedTab == dest.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(dest.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = dest.label,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = palette.primary,
                                            selectedTextColor = palette.primary,
                                            indicatorColor = palette.primaryContainer,
                                            unselectedIconColor = palette.textMuted,
                                            unselectedTextColor = palette.textMuted
                                        ),
                                        modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = if (settings.batterySaver) palette.surface
                                else palette.background.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .background(Color.Transparent)
                            ) {
                                Spacer(modifier = Modifier.weight(0.2f))
                                NAV_DESTINATIONS.forEach { dest ->
                                    val selected = selectedTab == dest.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(dest.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = palette.primary,
                                            selectedTextColor = palette.primary,
                                            indicatorColor = palette.primaryContainer,
                                            unselectedIconColor = palette.textMuted,
                                            unselectedTextColor = palette.textMuted
                                        ),
                                        modifier = Modifier.testTag("rail_${dest.tab.name.lowercase()}")
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }

                        Box(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = {
                                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                },
                                label = "tab_content",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 760.dp)
                            ) { tab ->
                                when (tab) {
                                    MainTab.NOTES -> NotesScreen(
                                        notes = activeNotes,
                                        categories = categories,
                                        searchQuery = noteSearch,
                                        selectedCategory = selectedNoteCat,
                                        settings = settings,
                                        onSearchChange = viewModel::updateNoteSearch,
                                        onCategorySelect = viewModel::selectNoteCategory,
                                        onNoteClick = viewModel::openNote,
                                        onNewNote = viewModel::openNewNote,
                                        onTogglePin = viewModel::toggleNotePinned,
                                        onMarkComplete = viewModel::toggleNoteComplete,
                                        onDeleteNote = viewModel::deleteNote,
                                        onAddCategory = viewModel::addCategory,
                                        onReorderCategories = viewModel::reorderCategories,
                                        onRenameOrRecolorCategory = viewModel::renameCategory,
                                        onUpdateCategoryColor = viewModel::updateCategoryColor,
                                        onDeleteCategory = viewModel::deleteCategory
                                    )

                                    MainTab.TASKS -> TasksScreen(
                                        tasks = activeTasks,
                                        categories = categories,
                                        searchQuery = taskSearch,
                                        selectedCategory = selectedTaskCat,
                                        use24HourTime = settings.use24HourTime,
                                        showEditorForTask = editingTask,
                                        onSearchChange = viewModel::updateTaskSearch,
                                        onCategorySelect = viewModel::selectTaskCategory,
                                        onOpenNewTask = {
                                            editingTask = TaskEntity(
                                                category = settings.defaultCategory.ifBlank {
                                                    categories.firstOrNull()?.name ?: "Personal"
                                                },
                                                priority = settings.defaultTaskPriority
                                            )
                                        },
                                        onEditTask = { editingTask = it },
                                        onDismissEditor = { editingTask = null },
                                        onSaveTask = viewModel::saveTask,
                                        onToggleComplete = viewModel::toggleTaskComplete,
                                        onDeleteTask = viewModel::deleteTask,
                                        onToast = viewModel::showToast
                                    )

                                    MainTab.COMPLETED -> CompletedScreen(
                                        completedNotes = completedNotes,
                                        completedTasks = completedTasks,
                                        categories = categories,
                                        onOpenNote = viewModel::openNote,
                                        onRestoreNote = viewModel::toggleNoteComplete,
                                        onDeleteNote = viewModel::deleteNote,
                                        onRestoreTask = viewModel::toggleTaskComplete,
                                        onDeleteTask = viewModel::deleteTask,
                                        onClearAllCompleted = viewModel::clearAllCompleted
                                    )

                                    MainTab.THEMES -> ThemesSettingsScreen(
                                        settings = settings,
                                        categories = categories,
                                        totalNotes = totalNoteCount,
                                        totalTasks = totalTaskCount,
                                        cacheSizeBytes = cacheSizeBytes,
                                        onSelectTheme = viewModel::setTheme,
                                        onToggleBatterySaver = viewModel::setBatterySaver,
                                        onToggleCompactCards = viewModel::setCompactCards,
                                        onToggleShowPreview = viewModel::setShowNotePreview,
                                        onEditorFontSizeChange = viewModel::setEditorFontSizeSp,
                                        onToggleMonospace = viewModel::setDefaultMonospace,
                                        onToggle24Hour = viewModel::setUse24HourTime,
                                        onAutoSaveDelayChange = viewModel::setAutoSaveDelayMs,
                                        onToggleConfirmDelete = viewModel::setConfirmBeforeDelete,
                                        onToggleHaptics = viewModel::setHapticsEnabled,
                                        onDefaultCategoryChange = viewModel::setDefaultCategory,
                                        onDefaultPriorityChange = viewModel::setDefaultTaskPriority,
                                        onImageQualityChange = viewModel::setImageQualityPreset,
                                        onToggleNotificationSound = viewModel::setNotificationSound,
                                        onToggleNotificationVibrate = viewModel::setNotificationVibrate,
                                        onRescheduleReminders = viewModel::rescheduleAllReminders,
                                        onAddCategory = viewModel::addCategory,
                                        onReorderCategories = viewModel::reorderCategories,
                                        onRenameOrRecolorCategory = viewModel::renameCategory,
                                        onUpdateCategoryColor = viewModel::updateCategoryColor,
                                        onDeleteCategory = viewModel::deleteCategory,
                                        onClearRamCache = viewModel::clearThumbnailCache,
                                        onCleanupImages = viewModel::cleanupUnusedImages,
                                        onExportBackupJson = viewModel::exportBackupJson,
                                        onImportBackupJson = viewModel::importBackupJson,
                                        onTestNotification = viewModel::sendTestNotification,
                                        onDelayedTestNotification = viewModel::sendDelayedTestNotification,
                                        onToast = viewModel::showToast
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
