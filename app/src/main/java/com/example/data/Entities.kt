package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TaskPriority(val label: String, val sortRank: Int) {
    HIGH("High", 0),
    MEDIUM("Medium", 1),
    LOW("Low", 2);

    companion object {
        fun fromName(value: String): TaskPriority =
            entries.firstOrNull { it.name == value } ?: MEDIUM
    }
}

enum class TaskRepeat(val label: String) {
    NONE("Once"),
    DAILY("Daily"),
    WEEKLY("Weekly");

    companion object {
        fun fromName(value: String): TaskRepeat =
            entries.firstOrNull { it.name == value } ?: NONE
    }
}

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val contentJson: String = "",
    val plainPreview: String = "",
    val imageCount: Int = 0,
    val charCount: Int = 0,
    val category: String = "Personal",
    val isPinned: Boolean = false,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val useMonospace: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val details: String = "",
    val category: String = "Personal",
    val priority: String = TaskPriority.MEDIUM.name,
    val dueAtMillis: Long? = null,
    val reminderEnabled: Boolean = false,
    val repeatRule: String = TaskRepeat.NONE.name,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val name: String,
    val colorHex: Long = 0xFF38BDF8L,
    val sortOrder: Int = 0
)
