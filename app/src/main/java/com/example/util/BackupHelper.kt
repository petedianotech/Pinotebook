package com.example.util

import com.example.data.CategoryEntity
import com.example.data.NoteEntity
import com.example.data.TaskEntity
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight zero-dependency offline JSON backup/restore encoder using Android org.json.
 */
object BackupHelper {
    fun encodeBackup(
        notes: List<NoteEntity>,
        tasks: List<TaskEntity>,
        categories: List<CategoryEntity>
    ): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val catArr = JSONArray()
        categories.forEach { c ->
            catArr.put(
                JSONObject()
                    .put("name", c.name)
                    .put("colorHex", c.colorHex)
                    .put("sortOrder", c.sortOrder)
            )
        }
        root.put("categories", catArr)

        val noteArr = JSONArray()
        notes.forEach { n ->
            noteArr.put(
                JSONObject()
                    .put("title", n.title)
                    .put("contentJson", n.contentJson)
                    .put("plainPreview", n.plainPreview)
                    .put("imageCount", n.imageCount)
                    .put("charCount", n.charCount)
                    .put("category", n.category)
                    .put("isPinned", n.isPinned)
                    .put("isCompleted", n.isCompleted)
                    .put("completedAtMillis", n.completedAtMillis ?: JSONObject.NULL)
                    .put("useMonospace", n.useMonospace)
                    .put("createdAtMillis", n.createdAtMillis)
                    .put("updatedAtMillis", n.updatedAtMillis)
            )
        }
        root.put("notes", noteArr)

        val taskArr = JSONArray()
        tasks.forEach { t ->
            taskArr.put(
                JSONObject()
                    .put("title", t.title)
                    .put("details", t.details)
                    .put("category", t.category)
                    .put("priority", t.priority)
                    .put("dueAtMillis", t.dueAtMillis ?: JSONObject.NULL)
                    .put("reminderEnabled", t.reminderEnabled)
                    .put("repeatRule", t.repeatRule)
                    .put("isCompleted", t.isCompleted)
                    .put("completedAtMillis", t.completedAtMillis ?: JSONObject.NULL)
                    .put("createdAtMillis", t.createdAtMillis)
                    .put("updatedAtMillis", t.updatedAtMillis)
            )
        }
        root.put("tasks", taskArr)
        return root.toString()
    }

    fun decodeBackup(json: String): Triple<List<CategoryEntity>, List<NoteEntity>, List<TaskEntity>> {
        val root = JSONObject(json)
        val cats = mutableListOf<CategoryEntity>()
        val catArr = root.optJSONArray("categories")
        if (catArr != null) {
            for (i in 0 until catArr.length()) {
                val o = catArr.optJSONObject(i) ?: continue
                cats.add(
                    CategoryEntity(
                        name = o.optString("name", "Personal"),
                        colorHex = o.optLong("colorHex", 0xFF38BDF8L),
                        sortOrder = o.optInt("sortOrder", i)
                    )
                )
            }
        }

        val notes = mutableListOf<NoteEntity>()
        val noteArr = root.optJSONArray("notes")
        if (noteArr != null) {
            for (i in 0 until noteArr.length()) {
                val o = noteArr.optJSONObject(i) ?: continue
                val completedAt = if (o.isNull("completedAtMillis")) null else o.optLong("completedAtMillis")
                notes.add(
                    NoteEntity(
                        title = o.optString("title", ""),
                        contentJson = o.optString("contentJson", ""),
                        plainPreview = o.optString("plainPreview", ""),
                        imageCount = o.optInt("imageCount", 0),
                        charCount = o.optInt("charCount", 0),
                        category = o.optString("category", "Personal"),
                        isPinned = o.optBoolean("isPinned", false),
                        isCompleted = o.optBoolean("isCompleted", false),
                        completedAtMillis = completedAt,
                        useMonospace = o.optBoolean("useMonospace", false),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val tasks = mutableListOf<TaskEntity>()
        val taskArr = root.optJSONArray("tasks")
        if (taskArr != null) {
            for (i in 0 until taskArr.length()) {
                val o = taskArr.optJSONObject(i) ?: continue
                val dueAt = if (o.isNull("dueAtMillis")) null else o.optLong("dueAtMillis")
                val completedAt = if (o.isNull("completedAtMillis")) null else o.optLong("completedAtMillis")
                tasks.add(
                    TaskEntity(
                        title = o.optString("title", ""),
                        details = o.optString("details", ""),
                        category = o.optString("category", "Personal"),
                        priority = o.optString("priority", "MEDIUM"),
                        dueAtMillis = dueAt,
                        reminderEnabled = o.optBoolean("reminderEnabled", false),
                        repeatRule = o.optString("repeatRule", "NONE"),
                        isCompleted = o.optBoolean("isCompleted", false),
                        completedAtMillis = completedAt,
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        return Triple(cats, notes, tasks)
    }
}
