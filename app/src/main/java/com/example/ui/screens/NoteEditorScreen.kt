package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.BlockType
import com.example.data.CategoryEntity
import com.example.data.NOTE_COUNTER_REVEAL_THRESHOLD
import com.example.data.NOTE_COUNTER_WARNING_THRESHOLD
import com.example.data.NOTE_MAX_CHARS
import com.example.data.NoteBlock
import com.example.data.NoteBlockSerializer
import com.example.data.NoteEntity
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassFilterChip
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPinotebookPalette
import com.example.util.ExportFormat
import com.example.util.NoteExportHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    noteId: Long,
    defaultMonospace: Boolean,
    defaultCategory: String = "Personal",
    editorFontSizeSp: Int = 15,
    autoSaveDelayMs: Long = 650L,
    categories: List<CategoryEntity>,
    onLoadNote: suspend (Long) -> NoteEntity?,
    onSaveNote: suspend (
        existingId: Long,
        title: String,
        blocks: List<NoteBlock>,
        category: String,
        isPinned: Boolean,
        isCompleted: Boolean,
        completedAtMillis: Long?,
        useMonospace: Boolean,
        createdAtMillis: Long
    ) -> Long,
    onImportPhoto: suspend (Uri) -> String?,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalPinotebookPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentId by remember { mutableLongStateOf(noteId) }
    var isLoaded by remember { mutableStateOf(noteId == 0L) }
    var title by remember { mutableStateOf("") }
    var blocks by remember { mutableStateOf(listOf(NoteBlock.text())) }
    var category by remember {
        mutableStateOf(
            categories.firstOrNull { it.name == defaultCategory }?.name
                ?: categories.firstOrNull()?.name
                ?: "Personal"
        )
    }
    var isPinned by remember { mutableStateOf(false) }
    var isCompleted by remember { mutableStateOf(false) }
    var completedAtMillis by remember { mutableStateOf<Long?>(null) }
    var useMonospace by remember { mutableStateOf(defaultMonospace) }
    var createdAtMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Track exact TextFieldValue per text block so cursor stays smooth & inline photo inserts right where typing
    val textValues = remember { mutableStateMapOf<String, TextFieldValue>() }
    var activeBlockId by remember { mutableStateOf<String?>(null) }
    var isImportingPhoto by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var zoomImagePath by remember { mutableStateOf<String?>(null) }
    var pendingSaveFile by remember { mutableStateOf<Pair<File, ExportFormat>?>(null) }
    var saveDirtyCounter by remember { mutableStateOf(0) }
    var hasUserEdited by remember { mutableStateOf(false) }
    val undoStack = remember { mutableStateListOf<List<NoteBlock>>() }
    var lastUndoSnapshotChars by remember { mutableStateOf(0) }

    val totalChars by remember {
        derivedStateOf { NoteBlockSerializer.totalTextChars(blocks) }
    }
    val showCharLimit by remember {
        derivedStateOf { totalChars >= NOTE_COUNTER_REVEAL_THRESHOLD }
    }
    val isBlankNewNote by remember {
        derivedStateOf {
            title.isEmpty() && blocks.size == 1 &&
                blocks.first().type == BlockType.TEXT &&
                blocks.first().text.isEmpty()
        }
    }
    val noteStats by remember {
        derivedStateOf {
            val allText = blocks.filter { it.type == BlockType.TEXT }.joinToString(" ") { it.text }.trim()
            val words = if (allText.isEmpty()) 0 else allText.split(Regex("\\s+")).count { it.isNotBlank() }
            val photos = blocks.count { it.type == BlockType.IMAGE }
            val readMinutes = ((words + 199) / 200).coerceAtLeast(if (words > 0) 1 else 0)
            Triple(words, photos, readMinutes)
        }
    }

    // Load existing note safely once
    LaunchedEffect(noteId) {
        if (noteId > 0L) {
            val loaded = onLoadNote(noteId)
            if (loaded != null) {
                currentId = loaded.id
                title = loaded.title
                val decoded = NoteBlockSerializer.normalize(NoteBlockSerializer.decode(loaded.contentJson))
                blocks = decoded
                decoded.forEach { b ->
                    if (b.type == BlockType.TEXT) {
                        textValues[b.id] = TextFieldValue(b.text, TextRange(b.text.length))
                    }
                }
                activeBlockId = decoded.lastOrNull { it.type == BlockType.TEXT }?.id
                category = loaded.category
                isPinned = loaded.isPinned
                isCompleted = loaded.isCompleted
                completedAtMillis = loaded.completedAtMillis
                useMonospace = loaded.useMonospace
                createdAtMillis = loaded.createdAtMillis
            }
            isLoaded = true
        } else {
            val first = blocks.first()
            textValues[first.id] = TextFieldValue("")
            activeBlockId = first.id
            isLoaded = true
        }
    }

    suspend fun persistNow(force: Boolean = false) {
        if (!isLoaded) return
        val hasContent = title.isNotBlank() || blocks.any {
            (it.type == BlockType.TEXT && it.text.isNotBlank()) ||
                (it.type == BlockType.IMAGE && it.imagePath.isNotBlank())
        }
        if (!hasContent && currentId == 0L && !force) return
        if (!hasUserEdited && !force && currentId == 0L) return

        val savedId = onSaveNote(
            currentId,
            title,
            blocks,
            category,
            isPinned,
            isCompleted,
            completedAtMillis,
            useMonospace,
            createdAtMillis
        )
        currentId = savedId
    }

    // Debounced auto-save so typing stays fast and battery-friendly
    LaunchedEffect(saveDirtyCounter, autoSaveDelayMs) {
        if (saveDirtyCounter > 0) {
            delay(autoSaveDelayMs)
            persistNow()
        }
    }

    fun markDirty() {
        hasUserEdited = true
        saveDirtyCounter++
    }

    fun pushUndoSnapshot(snapshot: List<NoteBlock> = blocks) {
        if (undoStack.lastOrNull() == snapshot) return
        if (undoStack.size >= 20) undoStack.removeAt(0)
        undoStack.add(snapshot)
        lastUndoSnapshotChars = NoteBlockSerializer.totalTextChars(snapshot)
    }

    fun performUndo() {
        if (undoStack.isEmpty()) return
        val prev = undoStack.removeAt(undoStack.lastIndex)
        blocks = prev
        textValues.clear()
        prev.forEach { b ->
            if (b.type == BlockType.TEXT) {
                textValues[b.id] = TextFieldValue(b.text, TextRange(b.text.length))
            }
        }
        activeBlockId = prev.lastOrNull { it.type == BlockType.TEXT }?.id
        lastUndoSnapshotChars = NoteBlockSerializer.totalTextChars(prev)
        markDirty()
    }

    fun applyTemplate(templateTitle: String, templateBody: String) {
        pushUndoSnapshot()
        val trimmedBody = templateBody.take(NOTE_MAX_CHARS)
        val firstBlock = blocks.firstOrNull { it.type == BlockType.TEXT } ?: NoteBlock.text()
        title = templateTitle
        val updatedBlock = firstBlock.copy(text = trimmedBody)
        blocks = listOf(updatedBlock)
        textValues.clear()
        textValues[updatedBlock.id] = TextFieldValue(trimmedBody, TextRange(trimmedBody.length))
        activeBlockId = updatedBlock.id
        markDirty()
    }

    fun insertChecklistAtCursor() {
        val targetBlock = activeBlockId?.let { id -> blocks.firstOrNull { it.id == id && it.type == BlockType.TEXT } }
            ?: blocks.lastOrNull { it.type == BlockType.TEXT }
            ?: return
        val otherChars = totalChars - targetBlock.text.length
        val allowed = (NOTE_MAX_CHARS - otherChars).coerceAtLeast(0)
        val currentValue = textValues[targetBlock.id] ?: TextFieldValue(targetBlock.text, TextRange(targetBlock.text.length))
        val cursor = currentValue.selection.start.coerceIn(0, targetBlock.text.length)
        val needsNewline = cursor > 0 && targetBlock.text[cursor - 1] != '\n'
        val insertion = if (needsNewline) "\n- [ ] " else "- [ ] "
        if (targetBlock.text.length + insertion.length > allowed) {
            onToast("Reached 50,000 character note limit")
            return
        }
        pushUndoSnapshot()
        val newText = targetBlock.text.substring(0, cursor) + insertion + targetBlock.text.substring(cursor)
        val nextCursor = cursor + insertion.length
        textValues[targetBlock.id] = TextFieldValue(newText, TextRange(nextCursor))
        blocks = blocks.map { if (it.id == targetBlock.id) it.copy(text = newText) else it }
        activeBlockId = targetBlock.id
        markDirty()
    }

    // Zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isImportingPhoto = true
            scope.launch {
                val path = onImportPhoto(uri)
                isImportingPhoto = false
                if (path != null) {
                    pushUndoSnapshot()
                    val targetId = activeBlockId
                        ?: blocks.lastOrNull { it.type == BlockType.TEXT }?.id
                    val cursorPos = targetId?.let { textValues[it]?.selection?.start } ?: 0
                    val (updatedBlocks, nextFocusId) = NoteBlockSerializer.insertImageAtCursor(
                        blocks = blocks,
                        targetBlockId = targetId,
                        cursorIndex = cursorPos,
                        imagePath = path
                    )
                    // Sync TextFieldValue map cleanly for split & new blocks
                    updatedBlocks.forEach { b ->
                        if (b.type == BlockType.TEXT) {
                            val existing = textValues[b.id]
                            if (existing == null || existing.text != b.text) {
                                textValues[b.id] = TextFieldValue(b.text, TextRange(0))
                            }
                        }
                    }
                    blocks = updatedBlocks
                    activeBlockId = nextFocusId
                    markDirty()
                    persistNow(force = true)
                    onToast("Photo attached inline")
                } else {
                    onToast("Could not load that image")
                }
            }
        }
    }

    // Save-to-device document creator (zero storage permissions needed!)
    val createPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri ->
        val pair = pendingSaveFile
        pendingSaveFile = null
        if (destUri != null && pair != null) {
            scope.launch {
                val ok = runCatching {
                    context.contentResolver.openOutputStream(destUri)?.use { out ->
                        pair.first.inputStream().use { inp -> inp.copyTo(out) }
                    }
                }.isSuccess
                onToast(if (ok) "PDF saved with photos" else "Could not save PDF")
            }
        }
    }

    val createHtmlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/html")
    ) { destUri ->
        val pair = pendingSaveFile
        pendingSaveFile = null
        if (destUri != null && pair != null) {
            scope.launch {
                val ok = runCatching {
                    context.contentResolver.openOutputStream(destUri)?.use { out ->
                        pair.first.inputStream().use { inp -> inp.copyTo(out) }
                    }
                }.isSuccess
                onToast(if (ok) "HTML saved with embedded photos" else "Could not save HTML")
            }
        }
    }

    val createMdLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { destUri ->
        val pair = pendingSaveFile
        pendingSaveFile = null
        if (destUri != null && pair != null) {
            scope.launch {
                val ok = runCatching {
                    context.contentResolver.openOutputStream(destUri)?.use { out ->
                        pair.first.inputStream().use { inp -> inp.copyTo(out) }
                    }
                }.isSuccess
                onToast(if (ok) "Markdown saved" else "Could not save Markdown")
            }
        }
    }

    fun exitEditor() {
        scope.launch {
            persistNow()
            onBack()
        }
    }

    BackHandler(onBack = { exitEditor() })

    val activeFontFamily = if (useMonospace) JetBrainsMonoFontFamily else InterFontFamily

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding()
    ) {
        // Top glass header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { exitEditor() },
                    modifier = Modifier.testTag("editor_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.textPrimary
                    )
                }
                Text(
                    text = if (isCompleted) "Completed Note" else "Note",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Hidden limit pill — only revealed when getting close to 50,000 chars!
                AnimatedVisibility(
                    visible = showCharLimit,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    val limitColor = when {
                        totalChars >= NOTE_MAX_CHARS -> palette.danger
                        totalChars >= NOTE_COUNTER_WARNING_THRESHOLD -> palette.warning
                        else -> palette.primary
                    }
                    val formattedCurrent = remember(totalChars) {
                        NumberFormat.getIntegerInstance(Locale.getDefault()).format(totalChars)
                    }
                    GlassBadge(
                        text = "$formattedCurrent / 50,000",
                        color = limitColor,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .testTag("note_limit_badge")
                    )
                }

                if (undoStack.isNotEmpty()) {
                    IconButton(
                        onClick = { performUndo() },
                        modifier = Modifier.testTag("editor_undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Undo last change",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        isPinned = !isPinned
                        markDirty()
                    },
                    modifier = Modifier.testTag("editor_pin_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = if (isPinned) "Unpin note" else "Pin note",
                        tint = if (isPinned) palette.primary else palette.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = {
                        val next = !isCompleted
                        isCompleted = next
                        completedAtMillis = if (next) System.currentTimeMillis() else null
                        markDirty()
                        scope.launch {
                            persistNow(force = true)
                            onToast(
                                if (next) "Marked complete · Moved to Done" else "Note restored"
                            )
                        }
                    },
                    modifier = Modifier.testTag("editor_complete_button")
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Rounded.CheckCircle
                        else Icons.Rounded.CheckCircleOutline,
                        contentDescription = if (isCompleted) "Mark active" else "Mark complete",
                        tint = if (isCompleted) palette.success else palette.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        if (!isLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = palette.primary)
            }
        } else {
            // Scrollable Title, Category Chips, and ordered Text + Inline Photo blocks
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Title input
                item(key = "title_field") {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (title.isEmpty()) {
                            Text(
                                text = "Title",
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.textMuted.copy(alpha = 0.7f)
                            )
                        }
                        BasicTextField(
                            value = title,
                            onValueChange = { incoming ->
                                title = incoming.take(180)
                                markDirty()
                            },
                            textStyle = MaterialTheme.typography.headlineMedium.copy(
                                color = palette.textPrimary,
                                fontFamily = InterFontFamily
                            ),
                            cursorBrush = SolidColor(palette.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_title_input")
                        )
                    }
                }

                // Category selection pills
                item(key = "category_row") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(categories, key = { it.name }) { cat ->
                            GlassFilterChip(
                                label = cat.name,
                                selected = category == cat.name,
                                dotColor = Color(cat.colorHex),
                                onClick = {
                                    category = cat.name
                                    markDirty()
                                }
                            )
                        }
                    }
                }

                item(key = "divider_spacer") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(palette.glassBorderTop.copy(alpha = 0.25f))
                    )
                }

                // Quick templates for brand-new blank notes
                if (isBlankNewNote) {
                    item(key = "quick_templates") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(NOTE_QUICK_TEMPLATES, key = { it.label }) { tpl ->
                                GlassFilterChip(
                                    label = tpl.label,
                                    selected = false,
                                    onClick = { applyTemplate(tpl.title, tpl.body) }
                                )
                            }
                        }
                    }
                }

                // Ordered content blocks (text + inline photos!)
                itemsIndexed(blocks, key = { _, block -> block.id }) { idx, block ->
                    when (block.type) {
                        BlockType.TEXT -> {
                            val currentValue = textValues[block.id] ?: TextFieldValue(block.text)
                            val showPlaceholder = blocks.size == 1 && currentValue.text.isEmpty()

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = if (idx == blocks.lastIndex) 220.dp else 48.dp)
                            ) {
                                if (showPlaceholder) {
                                    Text(
                                        text = "Start typing… Tap the photo icon below to drop an image right where your cursor is.",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = activeFontFamily
                                        ),
                                        color = palette.textMuted.copy(alpha = 0.65f)
                                    )
                                }
                                BasicTextField(
                                    value = currentValue,
                                    onValueChange = { incoming ->
                                        val otherChars = totalChars - block.text.length
                                        val allowed = (NOTE_MAX_CHARS - otherChars).coerceAtLeast(0)
                                        val clipped = if (incoming.text.length > allowed) {
                                            onToast("Reached 50,000 character note limit")
                                            incoming.copy(
                                                text = incoming.text.take(allowed),
                                                selection = TextRange(
                                                    incoming.selection.start.coerceAtMost(allowed),
                                                    incoming.selection.end.coerceAtMost(allowed)
                                                )
                                            )
                                        } else {
                                            incoming
                                        }
                                        textValues[block.id] = clipped
                                        if (clipped.text != block.text) {
                                            val delta = kotlin.math.abs(clipped.text.length - lastUndoSnapshotChars)
                                            val typedNewline = clipped.text.length == block.text.length + 1 &&
                                                clipped.selection.start > 0 &&
                                                clipped.text[clipped.selection.start - 1] == '\n'
                                            if (undoStack.isEmpty() || typedNewline || delta >= 16) {
                                                pushUndoSnapshot(blocks)
                                            }
                                            blocks = blocks.map {
                                                if (it.id == block.id) it.copy(text = clipped.text) else it
                                            }
                                            markDirty()
                                        }
                                    },
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        color = palette.textPrimary,
                                        fontFamily = activeFontFamily,
                                        fontSize = editorFontSizeSp.sp,
                                        lineHeight = (editorFontSizeSp + 9).sp
                                    ),
                                    cursorBrush = SolidColor(palette.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = if (idx == blocks.lastIndex) 220.dp else 48.dp)
                                        .onFocusChanged { state ->
                                            if (state.isFocused) activeBlockId = block.id
                                        }
                                        .testTag("editor_body_input_$idx")
                                )
                            }
                        }

                        BlockType.IMAGE -> {
                            InlinePhotoBlockCard(
                                block = block,
                                canMoveUp = idx > 0,
                                canMoveDown = idx < blocks.lastIndex,
                                onTapImage = { zoomImagePath = block.imagePath },
                                onCaptionChange = { newCaption ->
                                    blocks = blocks.map {
                                        if (it.id == block.id) it.copy(caption = newCaption.take(120)) else it
                                    }
                                    markDirty()
                                },
                                onMoveUp = {
                                    if (idx > 0) {
                                        pushUndoSnapshot()
                                        val m = blocks.toMutableList()
                                        val item = m.removeAt(idx)
                                        m.add(idx - 1, item)
                                        blocks = NoteBlockSerializer.normalize(m)
                                        markDirty()
                                    }
                                },
                                onMoveDown = {
                                    if (idx < blocks.lastIndex) {
                                        pushUndoSnapshot()
                                        val m = blocks.toMutableList()
                                        val item = m.removeAt(idx)
                                        m.add(idx + 1, item)
                                        blocks = NoteBlockSerializer.normalize(m)
                                        markDirty()
                                    }
                                },
                                onDelete = {
                                    pushUndoSnapshot()
                                    blocks = NoteBlockSerializer.normalize(
                                        blocks.filterNot { it.id == block.id }
                                    )
                                    markDirty()
                                    scope.launch { persistNow(force = true) }
                                }
                            )
                        }
                    }
                }

                item(key = "bottom_space") {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        // Importing / exporting slim indicator bar
        if (isImportingPhoto || isExporting) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.primaryContainer.copy(alpha = 0.8f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    color = palette.primary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isImportingPhoto) "Optimizing & attaching photo…" else "Building export file…",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary
                )
            }
        }

        // Glass bottom editor action dock
        GlassCard(
            strong = true,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("editor_add_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = "Add inline photo",
                        tint = palette.primary
                    )
                }

                IconButton(
                    onClick = { insertChecklistAtCursor() },
                    modifier = Modifier.testTag("editor_checklist_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Checklist,
                        contentDescription = "Insert checklist item",
                        tint = palette.textPrimary
                    )
                }

                IconButton(
                    onClick = {
                        useMonospace = !useMonospace
                        markDirty()
                    },
                    modifier = Modifier.testTag("editor_monospace_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = "Toggle developer monospace font",
                        tint = if (useMonospace) palette.secondary else palette.textSecondary
                    )
                }

                IconButton(
                    onClick = {
                        val photoCount = NoteExportHelper.copyNoteToClipboard(context, title, blocks)
                        onToast(
                            if (photoCount > 0) "Copied text & $photoCount photo${if (photoCount == 1) "" else "s"} to clipboard"
                            else "Copied note to clipboard"
                        )
                    },
                    modifier = Modifier.testTag("editor_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy text and photos",
                        tint = palette.textPrimary
                    )
                }

                IconButton(
                    onClick = {
                        scope.launch {
                            persistNow(force = true)
                            NoteExportHelper.shareNoteWithImages(context, title, blocks)
                        }
                    },
                    modifier = Modifier.testTag("editor_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share note with images",
                        tint = palette.textPrimary
                    )
                }

                IconButton(
                    onClick = {
                        scope.launch {
                            persistNow(force = true)
                            showExportSheet = true
                        }
                    },
                    modifier = Modifier.testTag("editor_export_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileDownload,
                        contentDescription = "Export as PDF or file",
                        tint = palette.tertiary
                    )
                }
            }
        }
    }

    // Export bottom sheet
    if (showExportSheet) {
        ModalBottomSheet(
            onDismissRequest = { showExportSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surfaceElevated,
            contentColor = palette.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Export Note",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                val (wordCount, photoCount, readMinutes) = noteStats
                GlassBadge(
                    text = buildString {
                        append("$wordCount ${if (wordCount == 1) "word" else "words"}")
                        if (photoCount > 0) append(" · $photoCount ${if (photoCount == 1) "photo" else "photos"}")
                        if (readMinutes > 0) append(" · ~$readMinutes min read")
                    },
                    color = palette.primary
                )
                Text(
                    text = "All attached photos stay embedded inside your PDF or HTML document.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )

                ExportOptionRow(
                    icon = Icons.Rounded.PictureAsPdf,
                    iconTint = palette.danger,
                    title = "PDF with Embedded Photos",
                    subtitle = "Multi-page A4 PDF ready to print or share",
                    onSave = {
                        showExportSheet = false
                        isExporting = true
                        scope.launch {
                            val file = NoteExportHelper.generatePdfFile(
                                context, title, category, System.currentTimeMillis(),
                                isCompleted, useMonospace, blocks
                            )
                            isExporting = false
                            pendingSaveFile = file to ExportFormat.PDF
                            createPdfLauncher.launch(file.name)
                        }
                    },
                    onShare = {
                        showExportSheet = false
                        isExporting = true
                        scope.launch {
                            val file = NoteExportHelper.generatePdfFile(
                                context, title, category, System.currentTimeMillis(),
                                isCompleted, useMonospace, blocks
                            )
                            isExporting = false
                            NoteExportHelper.shareExportedFile(context, file, ExportFormat.PDF.mimeType)
                        }
                    }
                )

                ExportOptionRow(
                    icon = Icons.Rounded.Code,
                    iconTint = palette.primary,
                    title = "Offline HTML Document",
                    subtitle = "Single .html file with inline Base64 photos",
                    onSave = {
                        showExportSheet = false
                        isExporting = true
                        scope.launch {
                            val file = NoteExportHelper.generateHtmlFile(
                                context, title, category, System.currentTimeMillis(),
                                useMonospace, blocks
                            )
                            isExporting = false
                            pendingSaveFile = file to ExportFormat.HTML
                            createHtmlLauncher.launch(file.name)
                        }
                    },
                    onShare = {
                        showExportSheet = false
                        isExporting = true
                        scope.launch {
                            val file = NoteExportHelper.generateHtmlFile(
                                context, title, category, System.currentTimeMillis(),
                                useMonospace, blocks
                            )
                            isExporting = false
                            NoteExportHelper.shareExportedFile(context, file, ExportFormat.HTML.mimeType)
                        }
                    }
                )

                ExportOptionRow(
                    icon = Icons.Rounded.Description,
                    iconTint = palette.secondary,
                    title = "Markdown (.md)",
                    subtitle = "Lightweight plain text format for developers",
                    onSave = {
                        showExportSheet = false
                        isExporting = true
                        scope.launch {
                            val file = NoteExportHelper.generateMarkdownFile(
                                context, title, category, blocks
                            )
                            isExporting = false
                            pendingSaveFile = file to ExportFormat.MARKDOWN
                            createMdLauncher.launch(file.name)
                        }
                    },
                    onShare = {
                        showExportSheet = false
                        isExporting = true
                        scope.launch {
                            val file = NoteExportHelper.generateMarkdownFile(
                                context, title, category, blocks
                            )
                            isExporting = false
                            NoteExportHelper.shareExportedFile(context, file, ExportFormat.MARKDOWN.mimeType)
                        }
                    }
                )
            }
        }
    }

    // Full-screen photo preview dialog
    zoomImagePath?.let { path ->
        Dialog(
            onDismissRequest = { zoomImagePath = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { zoomImagePath = null }
            ) {
                AsyncImage(
                    model = File(path),
                    contentDescription = "Full screen attached photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { zoomImagePath = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close preview",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun InlinePhotoBlockCard(
    block: NoteBlock,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onTapImage: () -> Unit,
    onCaptionChange: (String) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalPinotebookPalette.current

    GlassCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 300.dp)
                    .clickable(onClick = onTapImage)
            ) {
                AsyncImage(
                    model = File(block.imagePath),
                    contentDescription = block.caption.ifBlank { "Inline photo" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 280.dp)
                )

                // Top-right glass controls
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.backgroundDeep.copy(alpha = 0.72f))
                        .border(1.dp, palette.glassBorderTop.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canMoveUp) {
                        IconButton(onClick = onMoveUp) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "Move photo up",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (canMoveDown) {
                        IconButton(onClick = onMoveDown) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = "Move photo down",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove photo",
                            tint = palette.danger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Optional caption field
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                if (block.caption.isEmpty()) {
                    Text(
                        text = "Add caption (optional)…",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
                BasicTextField(
                    value = block.caption,
                    onValueChange = onCaptionChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        color = palette.textSecondary
                    ),
                    cursorBrush = SolidColor(palette.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ExportOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    val palette = LocalPinotebookPalette.current

    GlassCard(shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            IconButton(onClick = onSave) {
                Icon(
                    imageVector = Icons.Rounded.FileDownload,
                    contentDescription = "Save file",
                    tint = palette.primary
                )
            }
            IconButton(onClick = onShare) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "Share file",
                    tint = palette.textPrimary
                )
            }
        }
    }
}

private data class NoteTemplate(
    val label: String,
    val title: String,
    val body: String
)

private val NOTE_QUICK_TEMPLATES = listOf(
    NoteTemplate(
        label = "Meeting",
        title = "Meeting Notes",
        body = "Date:\nAttendees:\n\nAgenda\n- [ ] \n\nDecisions\n- \n\nAction Items\n- [ ] "
    ),
    NoteTemplate(
        label = "Checklist",
        title = "Checklist",
        body = "- [ ] \n- [ ] \n- [ ] "
    ),
    NoteTemplate(
        label = "Bug Log",
        title = "Bug Report",
        body = "Issue:\n\nSteps to Reproduce\n1. \n2. \n\nExpected:\nActual:\n\nFix / Notes\n- [ ] "
    ),
    NoteTemplate(
        label = "Journal",
        title = "Daily Journal",
        body = "Today's focus:\n- \n\nWins\n- \n\nIdeas & thoughts\n\n\nTomorrow\n- [ ] "
    )
)
