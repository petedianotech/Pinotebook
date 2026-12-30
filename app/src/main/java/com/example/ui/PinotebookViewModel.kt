package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.example.PinotebookApp
import com.example.data.AppSettings
import com.example.data.CategoryEntity
import com.example.data.ImageQualityPreset
import com.example.data.NoteBlock
import com.example.data.NoteEntity
import com.example.data.TaskEntity
import com.example.data.TaskPriority
import com.example.data.TaskRepeat
import com.example.notifications.ReminderScheduler
import com.example.notifications.TaskReminderReceiver
import com.example.util.DateTimeFormatters
import com.example.util.ImageStorageManager
import com.example.util.ThumbnailCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab(val label: String) {
    NOTES("Notes"),
    TASKS("Tasks"),
    COMPLETED("Done"),
    THEMES("Settings")
}

class PinotebookViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PinotebookApp
    private val repository = app.repository
    private val preferences = app.preferences

    val activeNotes: StateFlow<List<NoteEntity>> = repository.activeNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val completedNotes: StateFlow<List<NoteEntity>> = repository.completedNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeTasks: StateFlow<List<TaskEntity>> = repository.activeTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val completedTasks: StateFlow<List<TaskEntity>> = repository.completedTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val totalNoteCount: StateFlow<Int> = repository.totalNoteCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val totalTaskCount: StateFlow<Int> = repository.totalTaskCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val settings: StateFlow<AppSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _selectedTab = MutableStateFlow(MainTab.NOTES)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _noteSearch = MutableStateFlow("")
    val noteSearch: StateFlow<String> = _noteSearch.asStateFlow()

    // Special values: "All", "Starred", or exact category name
    private val _selectedNoteCategory = MutableStateFlow("All")
    val selectedNoteCategory: StateFlow<String> = _selectedNoteCategory.asStateFlow()

    private val _taskSearch = MutableStateFlow("")
    val taskSearch: StateFlow<String> = _taskSearch.asStateFlow()

    private val _selectedTaskCategory = MutableStateFlow("All")
    val selectedTaskCategory: StateFlow<String> = _selectedTaskCategory.asStateFlow()

    private val _editingNoteId = MutableStateFlow<Long?>(null)
    val editingNoteId: StateFlow<Long?> = _editingNoteId.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage = _toastMessage.asSharedFlow()

    init {
        refreshCacheSize()
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun updateNoteSearch(query: String) {
        _noteSearch.value = query
    }

    fun selectNoteCategory(category: String) {
        _selectedNoteCategory.value = category
    }

    fun updateTaskSearch(query: String) {
        _taskSearch.value = query
    }

    fun selectTaskCategory(category: String) {
        _selectedTaskCategory.value = category
    }

    fun openNewNote() {
        _editingNoteId.value = 0L
    }

    fun openNote(noteId: Long) {
        _editingNoteId.value = noteId
    }

    fun closeNoteEditor() {
        _editingNoteId.value = null
        refreshCacheSize()
    }

    suspend fun loadNote(noteId: Long): NoteEntity? =
        if (noteId <= 0L) null else repository.getNoteById(noteId)

    suspend fun saveNoteSuspend(
        existingId: Long,
        title: String,
        blocks: List<NoteBlock>,
        category: String,
        isPinned: Boolean,
        isCompleted: Boolean,
        completedAtMillis: Long?,
        useMonospace: Boolean,
        createdAtMillis: Long
    ): Long {
        return repository.saveNote(
            existingId = existingId,
            title = title,
            blocks = blocks,
            category = category,
            isPinned = isPinned,
            isCompleted = isCompleted,
            completedAtMillis = completedAtMillis,
            useMonospace = useMonospace,
            createdAtMillis = createdAtMillis
        )
    }

    suspend fun importPickedPhoto(uri: Uri): String? {
        val preset = ImageQualityPreset.fromName(settings.value.imageQualityPreset)
        return ImageStorageManager.importImageFromUri(app, uri, preset)
    }

    fun toggleNoteComplete(note: NoteEntity) {
        viewModelScope.launch {
            val next = !note.isCompleted
            repository.setNoteCompleted(note.id, next)
            _toastMessage.tryEmit(
                if (next) "Moved note to Done (${note.category})" else "Note restored"
            )
        }
    }

    fun toggleNotePinned(note: NoteEntity) {
        viewModelScope.launch {
            repository.setNotePinned(note.id, !note.isPinned)
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.deleteNote(note)
            refreshCacheSize()
            _toastMessage.tryEmit("Note deleted")
        }
    }

    fun saveTask(
        existingId: Long,
        title: String,
        details: String,
        category: String,
        priority: TaskPriority,
        dueAtMillis: Long?,
        reminderEnabled: Boolean,
        repeatRule: TaskRepeat = TaskRepeat.NONE
    ) {
        if (title.isBlank()) {
            _toastMessage.tryEmit("Please enter a task title")
            return
        }
        viewModelScope.launch {
            val existing = if (existingId > 0L) repository.getTaskById(existingId) else null
            val task = TaskEntity(
                id = existingId,
                title = title,
                details = details,
                category = category,
                priority = priority.name,
                dueAtMillis = dueAtMillis,
                reminderEnabled = reminderEnabled && dueAtMillis != null,
                repeatRule = repeatRule.name,
                isCompleted = existing?.isCompleted ?: false,
                completedAtMillis = existing?.completedAtMillis,
                createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
            )
            val savedId = repository.saveTask(task)
            val savedTask = task.copy(id = savedId)
            val currentSettings = settings.value
            // Always schedule/cancel alarms on IO thread so UI never freezes
            val now = System.currentTimeMillis()
            withContext(Dispatchers.IO) {
                if (savedTask.reminderEnabled && savedTask.dueAtMillis != null) {
                    ReminderScheduler.schedule(
                        app,
                        savedTask,
                        soundEnabled = currentSettings.notificationSound,
                        vibrateEnabled = currentSettings.notificationVibrate
                    )
                } else {
                    ReminderScheduler.cancel(app, savedId)
                }
            }
            val msg = when {
                savedTask.reminderEnabled && savedTask.dueAtMillis != null && savedTask.dueAtMillis > now ->
                    "Reminder set · ${DateTimeFormatters.formatRelativeRemaining(savedTask.dueAtMillis, now)}"
                savedTask.reminderEnabled && savedTask.dueAtMillis != null ->
                    "Task saved (pick a future time for alert)"
                existingId == 0L -> "Task saved"
                else -> "Task updated"
            }
            _toastMessage.tryEmit(msg)
        }
    }

    fun toggleTaskComplete(task: TaskEntity) {
        viewModelScope.launch {
            val currentSettings = settings.value
            val repeat = TaskRepeat.fromName(task.repeatRule)
            if (!task.isCompleted && repeat != TaskRepeat.NONE) {
                val now = System.currentTimeMillis()
                val nextDue = ReminderScheduler.nextRecurringDueMillis(task.dueAtMillis ?: now, task.repeatRule)
                val nextTask = task.copy(
                    dueAtMillis = nextDue,
                    reminderEnabled = nextDue != null,
                    isCompleted = false,
                    completedAtMillis = null,
                    updatedAtMillis = now
                )
                repository.saveTask(nextTask)
                withContext(Dispatchers.IO) {
                    ReminderScheduler.schedule(
                        app,
                        nextTask,
                        soundEnabled = currentSettings.notificationSound,
                        vibrateEnabled = currentSettings.notificationVibrate
                    )
                }
                val whenText = nextDue?.let { DateTimeFormatters.formatShortDate(it) } ?: "next cycle"
                _toastMessage.tryEmit("Scheduled next ${repeat.label.lowercase()} alert for $whenText")
                return@launch
            }

            val next = !task.isCompleted
            repository.setTaskCompleted(task.id, next)
            withContext(Dispatchers.IO) {
                if (next) {
                    ReminderScheduler.cancel(app, task.id)
                } else {
                    val restored = task.copy(isCompleted = false, completedAtMillis = null)
                    if (restored.reminderEnabled && restored.dueAtMillis != null) {
                        ReminderScheduler.schedule(
                            app,
                            restored,
                            soundEnabled = currentSettings.notificationSound,
                            vibrateEnabled = currentSettings.notificationVibrate
                        )
                    }
                }
            }
            _toastMessage.tryEmit(
                if (next) "Completed: ${task.title}" else "Task restored"
            )
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                ReminderScheduler.cancel(app, task.id)
            }
            repository.deleteTask(task.id)
            _toastMessage.tryEmit("Task deleted")
        }
    }

    fun clearAllCompleted(notes: List<NoteEntity>) {
        viewModelScope.launch {
            repository.deleteCompletedNotes(notes)
            repository.deleteAllCompletedTasks()
            refreshCacheSize()
            _toastMessage.tryEmit("Completed items cleared")
        }
    }

    // Category / Google-Tasks-style top bar list management
    fun addCategory(name: String, colorHex: Long) {
        viewModelScope.launch {
            repository.addCategory(name, colorHex)
            _toastMessage.tryEmit("Added list \"$name\"")
        }
    }

    fun reorderCategories(ordered: List<CategoryEntity>) {
        viewModelScope.launch {
            repository.reorderCategories(ordered)
        }
    }

    fun updateCategoryColor(name: String, colorHex: Long) {
        viewModelScope.launch {
            repository.updateCategoryColor(name, colorHex)
        }
    }

    fun renameCategory(oldName: String, newName: String, colorHex: Long) {
        viewModelScope.launch {
            val ok = repository.renameCategory(oldName, newName, colorHex)
            if (ok) {
                if (_selectedNoteCategory.value == oldName) {
                    _selectedNoteCategory.value = newName.trim()
                }
                if (_selectedTaskCategory.value == oldName) {
                    _selectedTaskCategory.value = newName.trim()
                }
                if (settings.value.defaultCategory == oldName) {
                    preferences.setDefaultCategory(newName.trim())
                }
                _toastMessage.tryEmit("Updated list \"$newName\"")
            } else {
                _toastMessage.tryEmit("Could not rename list (name may already exist)")
            }
        }
    }

    fun deleteCategory(name: String) {
        viewModelScope.launch {
            repository.deleteCategorySafely(name)
            if (_selectedNoteCategory.value == name) {
                _selectedNoteCategory.value = "All"
            }
            if (_selectedTaskCategory.value == name) {
                _selectedTaskCategory.value = "All"
            }
            if (settings.value.defaultCategory == name) {
                preferences.setDefaultCategory("Personal")
            }
            _toastMessage.tryEmit("Removed \"$name\" (items moved to Personal)")
        }
    }

    // Preferences setters
    fun setTheme(themeId: String) {
        viewModelScope.launch { preferences.setThemeId(themeId) }
    }

    fun setBatterySaver(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setBatterySaver(enabled)
            _toastMessage.tryEmit(
                if (enabled) "Battery Saver enabled" else "Full Glass effects enabled"
            )
        }
    }

    fun setCompactCards(enabled: Boolean) {
        viewModelScope.launch { preferences.setCompactCards(enabled) }
    }

    fun setShowNotePreview(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowNotePreview(enabled) }
    }

    fun setEditorFontSizeSp(sizeSp: Int) {
        viewModelScope.launch { preferences.setEditorFontSizeSp(sizeSp) }
    }

    fun setDefaultMonospace(enabled: Boolean) {
        viewModelScope.launch { preferences.setDefaultMonospace(enabled) }
    }

    fun setUse24HourTime(enabled: Boolean) {
        viewModelScope.launch { preferences.setUse24HourTime(enabled) }
    }

    fun setAutoSaveDelayMs(delayMs: Long) {
        viewModelScope.launch { preferences.setAutoSaveDelayMs(delayMs) }
    }

    fun setConfirmBeforeDelete(enabled: Boolean) {
        viewModelScope.launch { preferences.setConfirmBeforeDelete(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setHapticsEnabled(enabled) }
    }

    fun setDefaultCategory(category: String) {
        viewModelScope.launch { preferences.setDefaultCategory(category) }
    }

    fun setDefaultTaskPriority(priority: String) {
        viewModelScope.launch { preferences.setDefaultTaskPriority(priority) }
    }

    fun setImageQualityPreset(preset: String) {
        viewModelScope.launch { preferences.setImageQualityPreset(preset) }
    }

    fun setNotificationSound(enabled: Boolean) {
        viewModelScope.launch { preferences.setNotificationSound(enabled) }
    }

    fun setNotificationVibrate(enabled: Boolean) {
        viewModelScope.launch { preferences.setNotificationVibrate(enabled) }
    }

    fun rescheduleAllReminders() {
        viewModelScope.launch {
            val currentSettings = settings.value
            val count = withContext(Dispatchers.IO) {
                val upcoming = repository.getUpcomingReminders(System.currentTimeMillis())
                upcoming.forEach { task ->
                    ReminderScheduler.schedule(
                        app,
                        task,
                        soundEnabled = currentSettings.notificationSound,
                        vibrateEnabled = currentSettings.notificationVibrate
                    )
                }
                upcoming.size
            }
            _toastMessage.tryEmit(
                if (count > 0) "Synced $count upcoming reminder${if (count == 1) "" else "s"}"
                else "No upcoming reminders to sync"
            )
        }
    }

    fun cleanupUnusedImages() {
        viewModelScope.launch {
            val count = repository.cleanupUnusedImages()
            refreshCacheSize()
            _toastMessage.tryEmit(
                if (count > 0) "Freed $count unused photo${if (count == 1) "" else "s"}"
                else "Storage is already clean"
            )
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearThumbnailCache() {
        viewModelScope.launch {
            ThumbnailCache.clear()
            withContext(Dispatchers.IO) {
                runCatching {
                    val loader = Coil.imageLoader(app)
                    loader.memoryCache?.clear()
                    loader.diskCache?.clear()
                }
            }
            _toastMessage.tryEmit("RAM & thumbnail cache cleared")
        }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            runCatching {
                repository.importBackupJson(json)
            }.onSuccess { (notesCount, tasksCount) ->
                refreshCacheSize()
                _toastMessage.tryEmit("Imported $notesCount notes & $tasksCount tasks")
            }.onFailure {
                _toastMessage.tryEmit("Invalid backup file")
            }
        }
    }

    fun createNoteFromSharedContent(title: String, sharedText: String, imageUri: Uri?) {
        viewModelScope.launch {
            val blocks = mutableListOf<NoteBlock>()
            if (sharedText.isNotBlank()) {
                blocks.add(NoteBlock.text(sharedText.take(50_000)))
            }
            if (imageUri != null) {
                val path = importPickedPhoto(imageUri)
                if (path != null) {
                    blocks.add(NoteBlock.image(path))
                }
            }
            if (blocks.isEmpty()) return@launch
            val savedId = repository.saveNote(
                existingId = 0L,
                title = title.ifBlank { "Shared Note" },
                blocks = blocks,
                category = settings.value.defaultCategory,
                isPinned = false,
                isCompleted = false,
                completedAtMillis = null,
                useMonospace = settings.value.defaultMonospace,
                createdAtMillis = System.currentTimeMillis()
            )
            _editingNoteId.value = savedId
            _toastMessage.tryEmit("Saved shared content to Pinotebook")
        }
    }

    fun sendTestNotification() {
        if (!ReminderScheduler.hasNotificationPermission(app)) {
            _toastMessage.tryEmit("Please allow notifications first")
            return
        }
        val currentSettings = settings.value
        viewModelScope.launch(Dispatchers.IO) {
            TaskReminderReceiver.showNotification(
                context = app,
                notificationId = 999_001,
                taskId = -1L,
                title = "Pinotebook reminder ready",
                category = "System",
                details = "Your offline task alerts are fast and smooth.",
                soundEnabled = currentSettings.notificationSound,
                vibrateEnabled = currentSettings.notificationVibrate
            )
        }
        _toastMessage.tryEmit("Test reminder sent")
    }

    fun sendDelayedTestNotification() {
        if (!ReminderScheduler.hasNotificationPermission(app)) {
            _toastMessage.tryEmit("Please allow notifications first")
            return
        }
        val currentSettings = settings.value
        viewModelScope.launch(Dispatchers.IO) {
            ReminderScheduler.scheduleDelayedTest(
                context = app,
                delaySeconds = 10,
                soundEnabled = currentSettings.notificationSound,
                vibrateEnabled = currentSettings.notificationVibrate
            )
        }
        _toastMessage.tryEmit("Alarm scheduled! Minimize app — fires in 10s")
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            _cacheSizeBytes.value = ImageStorageManager.getCacheSizeBytes(app)
        }
    }

    fun showToast(message: String) {
        _toastMessage.tryEmit(message)
    }
}
