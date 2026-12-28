package com.example.util

import android.util.LruCache
import com.example.data.NoteBlockSerializer
import com.example.data.NoteEntity
import java.io.File

/**
 * Tiny bounded cache mapping noteId -> (updatedAtMillis, firstImagePath)
 * so scrolling hundreds of note cards never re-parses JSON on the main thread.
 */
object ThumbnailCache {
    private const val MAX_ENTRIES = 128
    private val cache = LruCache<Long, Pair<Long, String?>>(MAX_ENTRIES)

    fun getFirstImagePath(note: NoteEntity): String? {
        if (note.imageCount <= 0) return null
        val cached = cache.get(note.id)
        if (cached != null && cached.first == note.updatedAtMillis) {
            return cached.second
        }
        val resolved = NoteBlockSerializer.imagePaths(NoteBlockSerializer.decode(note.contentJson))
            .firstOrNull { File(it).exists() }
        cache.put(note.id, note.updatedAtMillis to resolved)
        return resolved
    }

    fun clear() {
        cache.evictAll()
    }
}
