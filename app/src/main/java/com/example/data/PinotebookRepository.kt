package com.example.data

import android.content.Context
import com.example.util.BackupHelper
import com.example.util.ImageStorageManager
import com.example.util.ThumbnailCache
import kotlinx.coroutines.flow.Flow

class PinotebookRepository(
    private val context: Context,
    private val db: PinotebookDatabase
) {
    private val noteDao = db.noteDao()
    private val taskDao = db.taskDao()
    private val categoryDao = db.categoryDao()

    val activeNotes: Flow<List<NoteEntity>> = noteDao.observeActiveNotes()
    val completedNotes: Flow<List<NoteEntity>> = noteDao.observeCompletedNotes()
    val activeTasks: Flow<List<TaskEntity>> = taskDao.observeActiveTasks()
    val completedTasks: Flow<List<TaskEntity>> = taskDao.observeCompletedTasks()
    val categories: Flow<List<CategoryEntity>> = categoryDao.observeCategories()
    val totalNoteCount: Flow<Int> = noteDao.observeTotalNoteCount()
    val totalTaskCount: Flow<Int> = taskDao.observeTotalTaskCount()

    suspend fun getNoteById(id: Long): NoteEntity? = noteDao.getNoteById(id)

    suspend fun saveNote(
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
        val now = System.currentTimeMillis()
        val normalized = NoteBlockSerializer.normalize(blocks)
        val encoded = NoteBlockSerializer.encode(normalized)
        val preview = NoteBlockSerializer.plainPreview(normalized)
        val imageCount = normalized.count { it.type == BlockType.IMAGE && it.imagePath.isNotBlank() }
        val charCount = NoteBlockSerializer.totalTextChars(normalized)

        val entity = NoteEntity(
            id = existingId,
            title = title.trim(),
            contentJson = encoded,
            plainPreview = preview,
            imageCount = imageCount,
            charCount = charCount,
            category = category.ifBlank { "Personal" },
            isPinned = isPinned,
            isCompleted = isCompleted,
            completedAtMillis = completedAtMillis,
            useMonospace = useMonospace,
            createdAtMillis = if (existingId == 0L) now else createdAtMillis,
            updatedAtMillis = now
        )
        return if (existingId == 0L) {
            noteDao.insertNote(entity)
        } else {
            noteDao.updateNote(entity)
            existingId
        }
    }

    suspend fun setNoteCompleted(id: Long, completed: Boolean) {
        val now = System.currentTimeMillis()
        noteDao.setCompleted(id, completed, if (completed) now else null, now)
    }

    suspend fun setNotePinned(id: Long, pinned: Boolean) {
        noteDao.setPinned(id, pinned, System.currentTimeMillis())
    }

    suspend fun deleteNote(note: NoteEntity) {
        val paths = NoteBlockSerializer.imagePaths(NoteBlockSerializer.decode(note.contentJson))
        noteDao.deleteNoteById(note.id)
        ThumbnailCache.clear()
        paths.forEach { ImageStorageManager.deleteFile(it) }
    }

    suspend fun deleteCompletedNotes(notes: List<NoteEntity>) {
        val paths = notes.flatMap {
            NoteBlockSerializer.imagePaths(NoteBlockSerializer.decode(it.contentJson))
        }
        noteDao.deleteAllCompletedNotes()
        ThumbnailCache.clear()
        paths.forEach { ImageStorageManager.deleteFile(it) }
    }

    suspend fun saveTask(task: TaskEntity): Long {
        val now = System.currentTimeMillis()
        val updated = task.copy(
            title = task.title.trim(),
            details = task.details.trim(),
            category = task.category.ifBlank { "Personal" },
            createdAtMillis = if (task.id == 0L) now else task.createdAtMillis,
            updatedAtMillis = now
        )
        return if (task.id == 0L) {
            taskDao.insertTask(updated)
        } else {
            taskDao.updateTask(updated)
            task.id
        }
    }

    suspend fun setTaskCompleted(id: Long, completed: Boolean) {
        val now = System.currentTimeMillis()
        taskDao.setCompleted(id, completed, if (completed) now else null, now)
    }

    suspend fun deleteTask(id: Long) {
        taskDao.deleteTaskById(id)
    }

    suspend fun deleteAllCompletedTasks() {
        taskDao.deleteAllCompletedTasks()
    }

    suspend fun getTaskById(id: Long): TaskEntity? = taskDao.getTaskById(id)

    suspend fun getUpcomingReminders(nowMillis: Long): List<TaskEntity> =
        taskDao.getUpcomingReminders(nowMillis)

    suspend fun addCategory(name: String, colorHex: Long) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val nextOrder = categoryDao.getMaxSortOrder() + 1
        categoryDao.insertCategory(
            CategoryEntity(name = trimmed, colorHex = colorHex, sortOrder = nextOrder)
        )
    }

    suspend fun updateCategoryColor(name: String, colorHex: Long) {
        categoryDao.updateColor(name, colorHex)
    }

    suspend fun reorderCategories(orderedList: List<CategoryEntity>) {
        orderedList.forEachIndexed { index, cat ->
            categoryDao.updateSortOrder(cat.name, index)
        }
    }

    suspend fun renameCategory(oldName: String, newName: String, colorHex: Long): Boolean {
        val trimmed = newName.trim()
        if (trimmed.isEmpty() || oldName == "Personal") return false
        val existingAll = categoryDao.getAllCategoriesOnce()
        val oldEntry = existingAll.firstOrNull { it.name == oldName } ?: return false
        if (trimmed != oldName && existingAll.any { it.name.equals(trimmed, ignoreCase = true) }) {
            return false
        }
        if (trimmed == oldName) {
            categoryDao.updateColor(oldName, colorHex)
            return true
        }
        categoryDao.insertCategory(
            CategoryEntity(name = trimmed, colorHex = colorHex, sortOrder = oldEntry.sortOrder)
        )
        noteDao.reassignCategory(oldName, trimmed)
        taskDao.reassignCategory(oldName, trimmed)
        categoryDao.deleteCategory(oldName)
        return true
    }

    suspend fun deleteCategorySafely(name: String) {
        if (name == "Personal") return
        noteDao.reassignCategory(name, "Personal")
        taskDao.reassignCategory(name, "Personal")
        categoryDao.deleteCategory(name)
    }

    suspend fun cleanupUnusedImages(): Int {
        val allNotes = noteDao.getAllNotesOnce()
        val used = allNotes.flatMap {
            NoteBlockSerializer.imagePaths(NoteBlockSerializer.decode(it.contentJson))
        }.toSet()
        return ImageStorageManager.cleanupOrphanedImages(context, used)
    }

    suspend fun exportBackupJson(): String {
        val notes = noteDao.getAllNotesOnce()
        val tasks = taskDao.getAllTasksOnce()
        val cats = categoryDao.getAllCategoriesOnce()
        return BackupHelper.encodeBackup(notes, tasks, cats)
    }

    suspend fun importBackupJson(json: String): Pair<Int, Int> {
        val (cats, notes, tasks) = BackupHelper.decodeBackup(json)
        if (cats.isNotEmpty()) categoryDao.upsertAll(cats)
        var noteCount = 0
        notes.forEach { n ->
            noteDao.insertNote(n.copy(id = 0L))
            noteCount++
        }
        var taskCount = 0
        tasks.forEach { t ->
            taskDao.insertTask(t.copy(id = 0L))
            taskCount++
        }
        ThumbnailCache.clear()
        return noteCount to taskCount
    }
}
