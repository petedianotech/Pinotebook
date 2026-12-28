package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.BlockType
import com.example.data.NoteBlock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(val extension: String, val mimeType: String, val label: String) {
    PDF("pdf", "application/pdf", "PDF with Photos"),
    HTML("html", "text/html", "HTML Document (Embedded Photos)"),
    MARKDOWN("md", "text/markdown", "Markdown (.md)")
}

object NoteExportHelper {
    private const val PAGE_WIDTH = 595 // A4 at 72 dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 44f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2)

    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun sanitizeFileName(title: String, ext: String): String {
        val clean = title.trim()
            .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
            .trim('_')
            .take(48)
            .ifEmpty { "pinotebook_note" }
        return "$clean.$ext"
    }

    /**
     * Copies full note text AND embedded image references into Android's clipboard
     * (plain text + rich HTML + granted FileProvider URIs for each photo).
     */
    fun copyNoteToClipboard(
        context: Context,
        title: String,
        blocks: List<NoteBlock>
    ): Int {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return 0
        val plainSb = StringBuilder()
        val htmlSb = StringBuilder()

        if (title.isNotBlank()) {
            plainSb.appendLine(title.trim())
            plainSb.appendLine()
            htmlSb.append("<h1>").append(escapeHtml(title.trim())).append("</h1>")
        }

        val imageUris = mutableListOf<Uri>()
        for (block in blocks) {
            when (block.type) {
                BlockType.TEXT -> {
                    if (block.text.isNotBlank()) {
                        plainSb.appendLine(block.text)
                        plainSb.appendLine()
                        htmlSb.append("<p>")
                            .append(escapeHtml(block.text).replace("\n", "<br/>"))
                            .append("</p>")
                    }
                }

                BlockType.IMAGE -> {
                    val uri = ImageStorageManager.getContentUri(context, block.imagePath)
                    if (uri != null) {
                        imageUris.add(uri)
                        val label = block.caption.ifBlank { "Attached Photo ${imageUris.size}" }
                        plainSb.appendLine("[$label]")
                        plainSb.appendLine()
                        htmlSb.append("<p><img src=\"").append(uri.toString()).append("\" alt=\"")
                            .append(escapeHtml(label)).append("\" style=\"max-width:100%;border-radius:8px;\"/>")
                        if (block.caption.isNotBlank()) {
                            htmlSb.append("<br/><em>").append(escapeHtml(block.caption)).append("</em>")
                        }
                        htmlSb.append("</p>")
                    }
                }
            }
        }

        val plainText = plainSb.toString().trim()
        val htmlText = htmlSb.toString()
        val clip = ClipData.newHtmlText(
            title.ifBlank { "Pinotebook Note" },
            plainText,
            htmlText
        )

        // Attach every image URI as an item so photo-aware clipboard targets receive the actual images
        for (uri in imageUris) {
            clip.addItem(ClipData.Item(uri))
        }
        clipboard.setPrimaryClip(clip)
        return imageUris.size
    }

    /**
     * Shares note text and all attached photos together via Android's native share sheet.
     */
    fun shareNoteWithImages(
        context: Context,
        title: String,
        blocks: List<NoteBlock>
    ) {
        val textParts = mutableListOf<String>()
        if (title.isNotBlank()) textParts.add(title.trim())
        val uris = ArrayList<Uri>()
        blocks.forEach { block ->
            if (block.type == BlockType.TEXT && block.text.isNotBlank()) {
                textParts.add(block.text.trim())
            } else if (block.type == BlockType.IMAGE) {
                val uri = ImageStorageManager.getContentUri(context, block.imagePath)
                if (uri != null) {
                    uris.add(uri)
                    if (block.caption.isNotBlank()) textParts.add("[Photo: ${block.caption}]")
                }
            }
        }
        val combinedText = textParts.joinToString("\n\n")
        val intent = if (uris.isEmpty()) {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "Pinotebook Note" })
                putExtra(Intent.EXTRA_TEXT, combinedText)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "Pinotebook Note" })
                putExtra(Intent.EXTRA_TEXT, combinedText)
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(intent, "Share Note"))
    }

    /**
     * Exports a rich multi-page A4 PDF containing all text and embedded inline photos.
     */
    suspend fun generatePdfFile(
        context: Context,
        title: String,
        category: String,
        updatedAtMillis: Long,
        isCompleted: Boolean,
        useMonospace: Boolean,
        blocks: List<NoteBlock>
    ): File = withContext(Dispatchers.IO) {
        val pdf = PdfDocument()
        val file = File(exportsDir(context), sanitizeFileName(title, "pdf"))

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#0F172A")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#475569")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#1E293B")
            textSize = if (useMonospace) 10.5f else 11.5f
            typeface = if (useMonospace) Typeface.MONOSPACE else Typeface.DEFAULT
        }
        val captionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#64748B")
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#CBD5E1")
            strokeWidth = 1f
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#94A3B8")
            textSize = 8.5f
        }

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN

        fun finishCurrentPage() {
            canvas.drawText(
                "Pinotebook · Page $pageNumber",
                MARGIN,
                PAGE_HEIGHT - 22f,
                footerPaint
            )
            pdf.finishPage(page)
        }

        fun startNewPage() {
            finishCurrentPage()
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = MARGIN
        }

        // Header
        val displayTitle = title.ifBlank { "Untitled Note" }
        val titleLayout = StaticLayout.Builder.obtain(
            displayTitle, 0, displayTitle.length, titlePaint, CONTENT_WIDTH.toInt()
        ).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
        canvas.save()
        canvas.translate(MARGIN, y)
        titleLayout.draw(canvas)
        canvas.restore()
        y += titleLayout.height + 6f

        val dateText = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
            .format(Date(updatedAtMillis))
        val statusText = if (isCompleted) " · Completed" else ""
        canvas.drawText("$category · $dateText$statusText", MARGIN, y + 10f, metaPaint)
        y += 22f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
        y += 18f

        val bottomLimit = PAGE_HEIGHT - MARGIN - 16f

        for (block in blocks) {
            when (block.type) {
                BlockType.TEXT -> {
                    if (block.text.isEmpty()) continue
                    val paragraphs = block.text.split("\n")
                    for (paragraph in paragraphs) {
                        val lineText = if (paragraph.isEmpty()) " " else paragraph
                        val layout = StaticLayout.Builder.obtain(
                            lineText, 0, lineText.length, bodyPaint, CONTENT_WIDTH.toInt()
                        )
                            .setLineSpacing(2.5f, 1.15f)
                            .build()

                        if (y + layout.height > bottomLimit && y > MARGIN + 40f) {
                            startNewPage()
                        }

                        // If a single huge paragraph exceeds one page, draw line-by-line
                        if (layout.height > (bottomLimit - MARGIN)) {
                            for (lineIdx in 0 until layout.lineCount) {
                                val lineTop = layout.getLineTop(lineIdx)
                                val lineBottom = layout.getLineBottom(lineIdx)
                                val lineH = (lineBottom - lineTop).toFloat()
                                if (y + lineH > bottomLimit) {
                                    startNewPage()
                                }
                                val start = layout.getLineStart(lineIdx)
                                val end = layout.getLineEnd(lineIdx)
                                canvas.drawText(
                                    lineText.substring(start, end).trimEnd('\n'),
                                    MARGIN,
                                    y + layout.getLineBaseline(lineIdx) - lineTop,
                                    bodyPaint
                                )
                                y += lineH + 2f
                            }
                        } else {
                            canvas.save()
                            canvas.translate(MARGIN, y)
                            layout.draw(canvas)
                            canvas.restore()
                            y += layout.height + 4f
                        }
                    }
                    y += 8f
                }

                BlockType.IMAGE -> {
                    val bmp = ImageStorageManager.decodeScaledBitmap(block.imagePath, 1100)
                    if (bmp != null) {
                        val maxImgHeight = 320f
                        val scale = minOf(
                            CONTENT_WIDTH / bmp.width.toFloat(),
                            maxImgHeight / bmp.height.toFloat()
                        )
                        val drawW = bmp.width * scale
                        val drawH = bmp.height * scale
                        val captionExtra = if (block.caption.isNotBlank()) 18f else 0f

                        if (y + drawH + captionExtra > bottomLimit && y > MARGIN + 20f) {
                            startNewPage()
                        }

                        val destLeft = MARGIN + (CONTENT_WIDTH - drawW) / 2f
                        val destRect = RectF(destLeft, y, destLeft + drawW, y + drawH)
                        canvas.drawBitmap(bmp, null, destRect, null)
                        bmp.recycle()
                        y += drawH + 6f

                        if (block.caption.isNotBlank()) {
                            canvas.drawText(block.caption, destLeft, y + 8f, captionPaint)
                            y += 16f
                        }
                        y += 12f
                    }
                }
            }
        }

        finishCurrentPage()
        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()
        file
    }

    /**
     * Generates a self-contained offline HTML document with all inline photos Base64-embedded.
     */
    suspend fun generateHtmlFile(
        context: Context,
        title: String,
        category: String,
        updatedAtMillis: Long,
        useMonospace: Boolean,
        blocks: List<NoteBlock>
    ): File = withContext(Dispatchers.IO) {
        val file = File(exportsDir(context), sanitizeFileName(title, "html"))
        val dateText = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
            .format(Date(updatedAtMillis))
        val fontFamily = if (useMonospace) "monospace" else "system-ui, -apple-system, sans-serif"

        val sb = StringBuilder()
        sb.append(
            """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>${escapeHtml(title.ifBlank { "Untitled Note" })}</title>
              <style>
                body { font-family: $fontFamily; background: #0A0F1A; color: #F1F5F9; max-width: 780px; margin: 0 auto; padding: 32px 20px; line-height: 1.65; }
                .meta { color: #94A3B8; font-size: 13px; margin-bottom: 24px; border-bottom: 1px solid #1E293B; padding-bottom: 12px; }
                p { white-space: pre-wrap; margin: 0 0 16px; }
                figure { margin: 20px 0; text-align: center; }
                img { max-width: 100%; border-radius: 12px; border: 1px solid #1E293B; }
                figcaption { color: #94A3B8; font-size: 12px; margin-top: 6px; font-style: italic; }
              </style>
            </head>
            <body>
              <h1>${escapeHtml(title.ifBlank { "Untitled Note" })}</h1>
              <div class="meta">${escapeHtml(category)} · ${escapeHtml(dateText)} · Exported from Pinotebook</div>
            """.trimIndent()
        )

        for (block in blocks) {
            when (block.type) {
                BlockType.TEXT -> {
                    if (block.text.isNotBlank()) {
                        sb.append("<p>").append(escapeHtml(block.text)).append("</p>\n")
                    }
                }

                BlockType.IMAGE -> {
                    val imgFile = File(block.imagePath)
                    if (imgFile.exists()) {
                        val bytes = runCatching { imgFile.readBytes() }.getOrNull()
                        if (bytes != null) {
                            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                            sb.append("<figure><img src=\"data:image/jpeg;base64,").append(b64)
                                .append("\" alt=\"").append(escapeHtml(block.caption.ifBlank { "Photo" }))
                                .append("\" />")
                            if (block.caption.isNotBlank()) {
                                sb.append("<figcaption>").append(escapeHtml(block.caption)).append("</figcaption>")
                            }
                            sb.append("</figure>\n")
                        }
                    }
                }
            }
        }

        sb.append("</body></html>")
        file.writeText(sb.toString(), Charsets.UTF_8)
        file
    }

    suspend fun generateMarkdownFile(
        context: Context,
        title: String,
        category: String,
        blocks: List<NoteBlock>
    ): File = withContext(Dispatchers.IO) {
        val file = File(exportsDir(context), sanitizeFileName(title, "md"))
        val sb = StringBuilder()
        sb.append("# ").append(title.ifBlank { "Untitled Note" }).append("\n\n")
        sb.append("_Category: ").append(category).append("_\n\n")
        var imgIndex = 1
        for (block in blocks) {
            when (block.type) {
                BlockType.TEXT -> if (block.text.isNotBlank()) {
                    sb.append(block.text).append("\n\n")
                }

                BlockType.IMAGE -> {
                    val caption = block.caption.ifBlank { "Photo $imgIndex" }
                    val fileName = File(block.imagePath).name
                    sb.append("![").append(caption).append("](").append(fileName).append(")\n\n")
                    imgIndex++
                }
            }
        }
        file.writeText(sb.toString().trim(), Charsets.UTF_8)
        file
    }

    fun shareExportedFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export ${file.name}"))
    }

    private fun escapeHtml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
