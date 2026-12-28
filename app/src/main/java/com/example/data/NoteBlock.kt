package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

const val NOTE_MAX_CHARS = 50_000
const val NOTE_COUNTER_REVEAL_THRESHOLD = 40_000
const val NOTE_COUNTER_WARNING_THRESHOLD = 46_000

enum class BlockType { TEXT, IMAGE }

/**
 * Represents one ordered block inside a note body so users can insert photos
 * right where they are typing and move/export text and images in exact order.
 */
data class NoteBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: BlockType,
    val text: String = "",
    val imagePath: String = "",
    val caption: String = ""
) {
    companion object {
        fun text(content: String = ""): NoteBlock = NoteBlock(
            type = BlockType.TEXT,
            text = content
        )

        fun image(path: String, caption: String = ""): NoteBlock = NoteBlock(
            type = BlockType.IMAGE,
            imagePath = path,
            caption = caption
        )
    }
}

object NoteBlockSerializer {
    fun encode(blocks: List<NoteBlock>): String {
        val array = JSONArray()
        for (block in blocks) {
            val obj = JSONObject()
            obj.put("id", block.id)
            obj.put("type", block.type.name)
            when (block.type) {
                BlockType.TEXT -> obj.put("text", block.text)
                BlockType.IMAGE -> {
                    obj.put("imagePath", block.imagePath)
                    obj.put("caption", block.caption)
                }
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun decode(json: String): List<NoteBlock> {
        if (json.isBlank()) return listOf(NoteBlock.text())
        return try {
            val array = JSONArray(json)
            val result = mutableListOf<NoteBlock>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id", UUID.randomUUID().toString())
                val typeName = obj.optString("type", BlockType.TEXT.name)
                val type = runCatching { BlockType.valueOf(typeName) }.getOrDefault(BlockType.TEXT)
                result.add(
                    NoteBlock(
                        id = id,
                        type = type,
                        text = obj.optString("text", ""),
                        imagePath = obj.optString("imagePath", ""),
                        caption = obj.optString("caption", "")
                    )
                )
            }
            if (result.isEmpty()) listOf(NoteBlock.text()) else result
        } catch (_: Exception) {
            // Gracefully recover any plain text content
            listOf(NoteBlock.text(json))
        }
    }

    fun totalTextChars(blocks: List<NoteBlock>): Int =
        blocks.sumOf { if (it.type == BlockType.TEXT) it.text.length else 0 }

    fun imagePaths(blocks: List<NoteBlock>): List<String> =
        blocks.filter { it.type == BlockType.IMAGE && it.imagePath.isNotBlank() }
            .map { it.imagePath }

    fun plainPreview(blocks: List<NoteBlock>, maxChars: Int = 220): String {
        val sb = StringBuilder()
        for (block in blocks) {
            if (block.type == BlockType.TEXT && block.text.isNotBlank()) {
                if (sb.isNotEmpty()) sb.append(' ')
                sb.append(block.text.trim().replace(Regex("\\s+"), " "))
            }
            if (sb.length >= maxChars) break
        }
        val text = sb.toString()
        return if (text.length > maxChars) text.take(maxChars - 1) + "…" else text
    }

    /**
     * Normalizes blocks so there is always a TEXT block ready to type in at the end
     * and consecutive empty gaps never trap the cursor.
     */
    fun normalize(blocks: List<NoteBlock>): List<NoteBlock> {
        if (blocks.isEmpty()) return listOf(NoteBlock.text())
        val out = blocks.toMutableList()
        if (out.last().type != BlockType.TEXT) {
            out.add(NoteBlock.text())
        }
        return out
    }

    /**
     * Splits the targeted text block right at [cursorIndex] and places an IMAGE block
     * directly inline where the user is typing.
     */
    fun insertImageAtCursor(
        blocks: List<NoteBlock>,
        targetBlockId: String?,
        cursorIndex: Int,
        imagePath: String
    ): Pair<List<NoteBlock>, String> {
        val mutable = blocks.toMutableList()
        val index = if (targetBlockId != null) {
            mutable.indexOfFirst { it.id == targetBlockId && it.type == BlockType.TEXT }
        } else {
            mutable.indexOfLast { it.type == BlockType.TEXT }
        }

        if (index == -1) {
            val newImg = NoteBlock.image(imagePath)
            val trailingText = NoteBlock.text()
            mutable.add(newImg)
            mutable.add(trailingText)
            return mutable to trailingText.id
        }

        val current = mutable[index]
        val safeCursor = cursorIndex.coerceIn(0, current.text.length)
        val before = current.text.substring(0, safeCursor)
        val after = current.text.substring(safeCursor)
        val imgBlock = NoteBlock.image(imagePath)
        val afterBlock = NoteBlock.text(after)

        if (before.isEmpty() && index > 0) {
            mutable.add(index, imgBlock)
            val focusId = current.id
            return normalize(mutable) to focusId
        } else {
            mutable[index] = current.copy(text = before)
            mutable.add(index + 1, imgBlock)
            mutable.add(index + 2, afterBlock)
            return normalize(mutable) to afterBlock.id
        }
    }
}
