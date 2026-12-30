package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.RestorePage
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppSettings
import com.example.data.CategoryEntity
import com.example.data.ImageQualityPreset
import com.example.data.TaskPriority
import com.example.notifications.ReminderScheduler
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.ManageListsSheet
import com.example.ui.theme.LocalPinotebookPalette
import com.example.ui.theme.PinotebookPalette
import com.example.ui.theme.PinotebookThemes
import com.example.util.ImageStorageManager
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ThemesSettingsScreen(
    settings: AppSettings,
    categories: List<CategoryEntity>,
    totalNotes: Int,
    totalTasks: Int,
    cacheSizeBytes: Long,
    onSelectTheme: (String) -> Unit,
    onToggleBatterySaver: (Boolean) -> Unit,
    onToggleCompactCards: (Boolean) -> Unit,
    onToggleShowPreview: (Boolean) -> Unit,
    onEditorFontSizeChange: (Int) -> Unit,
    onToggleMonospace: (Boolean) -> Unit,
    onToggle24Hour: (Boolean) -> Unit,
    onAutoSaveDelayChange: (Long) -> Unit,
    onToggleConfirmDelete: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onDefaultCategoryChange: (String) -> Unit,
    onDefaultPriorityChange: (String) -> Unit,
    onImageQualityChange: (String) -> Unit,
    onToggleNotificationSound: (Boolean) -> Unit,
    onToggleNotificationVibrate: (Boolean) -> Unit,
    onRescheduleReminders: () -> Unit,
    onAddCategory: (String, Long) -> Unit,
    onReorderCategories: (List<CategoryEntity>) -> Unit,
    onRenameOrRecolorCategory: (String, String, Long) -> Unit,
    onUpdateCategoryColor: (String, Long) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onClearRamCache: () -> Unit,
    onCleanupImages: () -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: (String) -> Unit,
    onTestNotification: () -> Unit,
    onDelayedTestNotification: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPinotebookPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showManageLists by remember { mutableStateOf(false) }

    val hasNotifPermission = ReminderScheduler.hasNotificationPermission(context)

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onToast("Notifications enabled") else onToast("Permission denied")
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { destUri ->
        if (destUri != null) {
            scope.launch {
                val ok = runCatching {
                    val json = onExportBackupJson()
                    context.contentResolver.openOutputStream(destUri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.isSuccess
                onToast(if (ok) "Offline backup saved" else "Could not save backup")
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { srcUri ->
        if (srcUri != null) {
            scope.launch {
                val json = runCatching {
                    context.contentResolver.openInputStream(srcUri)?.use { inp ->
                        inp.bufferedReader(Charsets.UTF_8).readText()
                    }
                }.getOrNull()
                if (!json.isNullOrBlank()) {
                    onImportBackupJson(json)
                } else {
                    onToast("Could not read backup file")
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 110.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Settings & Themes",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "6 dark themes · fast & offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
                GlassBadge(
                    text = "0 KB Data",
                    color = palette.success,
                    icon = Icons.Rounded.WifiOff
                )
            }
        }

        // Offline Privacy Card
        item {
            GlassCard(
                shape = RoundedCornerShape(18.dp),
                accentBorder = palette.success.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.success.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = palette.success,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "100% Offline & Private",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "No cloud sync, no internet permission, zero background data. All notes stay on this phone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        // 6 Developer Dark Themes
        item {
            SectionHeader(Icons.Rounded.Palette, "Developer Dark Themes", palette.primary)
        }

        val themeRows = PinotebookThemes.all.chunked(2)
        items(themeRows) { rowThemes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowThemes.forEach { option ->
                    ThemePreviewCard(
                        themeOption = option,
                        selected = settings.themeId == option.id,
                        onClick = { onSelectTheme(option.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowThemes.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }

        // Appearance & Display
        item {
            SectionHeader(Icons.Rounded.FormatSize, "Appearance & Editor", palette.secondary)
        }

        item {
            GlassCard(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.BatterySaver,
                        iconTint = palette.warning,
                        title = "Battery Saver Mode",
                        subtitle = "Flattens glass glow layers for OLED power savings",
                        checked = settings.batterySaver,
                        onCheckedChange = onToggleBatterySaver,
                        testTag = "toggle_battery_saver"
                    )
                    ThinDivider()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.ViewAgenda,
                        iconTint = palette.primary,
                        title = "Compact Note Cards",
                        subtitle = "Fit more notes on screen with lighter layouts",
                        checked = settings.compactCards,
                        onCheckedChange = onToggleCompactCards,
                        testTag = "toggle_compact_cards"
                    )
                    ThinDivider()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Code,
                        iconTint = palette.secondary,
                        title = "Show Note Previews",
                        subtitle = "Display body snippet inside each note card",
                        checked = settings.showNotePreview,
                        onCheckedChange = onToggleShowPreview,
                        testTag = "toggle_show_preview"
                    )
                    ThinDivider()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Code,
                        iconTint = palette.tertiary,
                        title = "Default Monospace Font",
                        subtitle = "Open new notes in JetBrains Mono",
                        checked = settings.defaultMonospace,
                        onCheckedChange = onToggleMonospace,
                        testTag = "toggle_monospace"
                    )
                    ThinDivider()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Schedule,
                        iconTint = palette.primary,
                        title = "24-Hour Time Format",
                        subtitle = "Use 14:30 instead of 2:30 PM on sliding picker",
                        checked = settings.use24HourTime,
                        onCheckedChange = onToggle24Hour,
                        testTag = "toggle_24h_time"
                    )
                    ThinDivider()
                    // Editor font size slider
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Editor Font Size",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            GlassBadge(
                                text = "${settings.editorFontSizeSp} sp",
                                color = palette.primary
                            )
                        }
                        Slider(
                            value = settings.editorFontSizeSp.toFloat(),
                            onValueChange = { onEditorFontSizeChange(it.roundToInt().coerceIn(13, 20)) },
                            valueRange = 13f..20f,
                            steps = 6,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.primary,
                                activeTrackColor = palette.primary,
                                inactiveTrackColor = palette.surfaceElevated
                            ),
                            modifier = Modifier.testTag("editor_font_size_slider")
                        )
                    }
                }
            }
        }

        // Behavior & Defaults
        item {
            SectionHeader(Icons.Rounded.Tune, "Behavior & Defaults", palette.tertiary)
        }

        item {
            GlassCard(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.DeleteForever,
                        iconTint = palette.danger,
                        title = "Confirm Before Delete",
                        subtitle = "Ask once before removing notes or tasks",
                        checked = settings.confirmBeforeDelete,
                        onCheckedChange = onToggleConfirmDelete,
                        testTag = "toggle_confirm_delete"
                    )
                    ThinDivider()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.TouchApp,
                        iconTint = palette.secondary,
                        title = "Haptic Feedback",
                        subtitle = "Subtle vibration ticks on sliding time picker",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = onToggleHaptics,
                        testTag = "toggle_haptics"
                    )
                    ThinDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                tint = palette.success,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Auto-Save Speed",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                300L to "Fast",
                                650L to "Balanced",
                                1500L to "Battery"
                            ).forEach { (delayMs, label) ->
                                GlassFilterChip(
                                    label = label,
                                    selected = settings.autoSaveDelayMs == delayMs,
                                    onClick = { onAutoSaveDelayChange(delayMs) }
                                )
                            }
                        }
                    }
                    ThinDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Default List for New Notes",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories, key = { "def_${it.name}" }) { cat ->
                                GlassFilterChip(
                                    label = cat.name,
                                    selected = settings.defaultCategory == cat.name,
                                    dotColor = Color(cat.colorHex),
                                    onClick = { onDefaultCategoryChange(cat.name) }
                                )
                            }
                        }
                    }
                    ThinDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Default Priority for New Tasks",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TaskPriority.entries.forEach { p ->
                                GlassFilterChip(
                                    label = p.label,
                                    selected = settings.defaultTaskPriority == p.name,
                                    onClick = { onDefaultPriorityChange(p.name) }
                                )
                            }
                        }
                    }
                    ThinDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showManageLists = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Manage & Reorder Top Bar Lists",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.primary
                            )
                            Text(
                                text = "Reorder, highlight, rename, create, or delete lists",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Manage lists",
                            tint = palette.primary
                        )
                    }
                }
            }
        }

        // Notifications & Reliability
        item {
            SectionHeader(Icons.Rounded.NotificationsActive, "Notifications & Reliability", palette.warning)
        }

        item {
            GlassCard(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        iconTint = palette.primary,
                        title = "Reminder Sound",
                        subtitle = "Play notification chime on task alerts",
                        checked = settings.notificationSound,
                        onCheckedChange = onToggleNotificationSound,
                        testTag = "toggle_notif_sound"
                    )
                    ThinDivider()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Vibration,
                        iconTint = palette.secondary,
                        title = "Reminder Vibration",
                        subtitle = "Vibrate gently when a reminder fires",
                        checked = settings.notificationVibrate,
                        onCheckedChange = onToggleNotificationVibrate,
                        testTag = "toggle_notif_vibrate"
                    )
                    ThinDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (hasNotifPermission) "Alerts are active & run offline without freezing."
                            else "Allow notification permission to receive scheduled reminders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                item {
                                    Surface(
                                        onClick = {
                                            notificationLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.primary
                                    ) {
                                        Text(
                                            text = "Allow Alerts",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.onPrimary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            } else {
                                item {
                                    Surface(
                                        onClick = onTestNotification,
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.primaryContainer,
                                        modifier = Modifier.testTag("test_notification_button")
                                    ) {
                                        Text(
                                            text = "Test Alert",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.primary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                                item {
                                    Surface(
                                        onClick = onDelayedTestNotification,
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.surface,
                                        modifier = Modifier.testTag("delayed_test_notification_button")
                                    ) {
                                        Text(
                                            text = "Test in 10s",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.secondary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }

                            item {
                                Surface(
                                    onClick = onRescheduleReminders,
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.surface
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Sync,
                                            contentDescription = null,
                                            tint = palette.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Sync Alarms",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.textPrimary
                                        )
                                    }
                                }
                            }

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                !ReminderScheduler.canScheduleExactAlarms(context)
                            ) {
                                item {
                                    Surface(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.surface
                                    ) {
                                        Text(
                                            text = "Exact Timing",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.warning,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }

                            item {
                                Surface(
                                    onClick = {
                                        runCatching {
                                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = Uri.fromParts("package", context.packageName, null)
                                            }
                                            context.startActivity(intent)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.surface
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BatteryChargingFull,
                                            contentDescription = null,
                                            tint = palette.warning,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Battery Settings",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Low RAM, Storage & Local Backup
        item {
            SectionHeader(Icons.Rounded.Memory, "Performance, Storage & Backup", palette.success)
        }

        item {
            GlassCard(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoSizeSelectLarge,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Attached Photo Compression",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ImageQualityPreset.entries.forEach { preset ->
                                GlassFilterChip(
                                    label = preset.label,
                                    selected = settings.imageQualityPreset == preset.name,
                                    onClick = { onImageQualityChange(preset.name) }
                                )
                            }
                        }
                        Text(
                            text = "Compact saves the most RAM and phone storage on large notes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                    ThinDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = palette.tertiary
                            )
                            Column {
                                Text(
                                    text = "Local Storage",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "$totalNotes notes · $totalTasks tasks · ${ImageStorageManager.formatBytes(cacheSizeBytes)} photos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Row {
                            IconButton(
                                onClick = onClearRamCache,
                                modifier = Modifier.testTag("clear_ram_cache_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Memory,
                                    contentDescription = "Clear RAM cache",
                                    tint = palette.warning
                                )
                            }
                            IconButton(
                                onClick = onCleanupImages,
                                modifier = Modifier.testTag("cleanup_storage_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CleaningServices,
                                    contentDescription = "Clean unused photos",
                                    tint = palette.primary
                                )
                            }
                        }
                    }
                    ThinDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { exportBackupLauncher.launch("pinotebook_backup.json") },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.primaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 11.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Backup,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Backup JSON",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.primary
                                )
                            }
                        }
                        Surface(
                            onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 11.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestorePage,
                                    contentDescription = null,
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Restore",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // About card
        item {
            GlassCard(shape = RoundedCornerShape(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Pinotebook Offline",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                    }
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }
        }
    }

    if (showManageLists) {
        ManageListsSheet(
            categories = categories,
            onDismiss = { showManageLists = false },
            onAddList = onAddCategory,
            onReorderLists = onReorderCategories,
            onRenameOrRecolor = onRenameOrRecolorCategory,
            onUpdateColorOnly = onUpdateCategoryColor,
            onDeleteList = onDeleteCategory
        )
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String, tint: Color) {
    val palette = LocalPinotebookPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
    }
}

@Composable
private fun ThinDivider() {
    val palette = LocalPinotebookPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .padding(horizontal = 16.dp)
            .background(palette.glassBorderTop.copy(alpha = 0.2f))
    )
}

@Composable
private fun ThemePreviewCard(
    themeOption: PinotebookPalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePalette = LocalPinotebookPalette.current
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(themeOption.background, shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) activePalette.primary else themeOption.glassBorderTop.copy(alpha = 0.5f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("theme_card_${themeOption.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(themeOption.primary))
                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(themeOption.secondary))
                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(themeOption.tertiary))
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Active theme",
                        tint = themeOption.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(themeOption.glassFillStrong)
                    .border(0.5.dp, themeOption.glassBorderTop.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(themeOption.textPrimary.copy(alpha = 0.8f))
                )
            }
            Column {
                Text(
                    text = themeOption.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = themeOption.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = themeOption.tagline,
                    style = MaterialTheme.typography.labelSmall,
                    color = themeOption.textMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val palette = LocalPinotebookPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onPrimary,
                checkedTrackColor = palette.primary
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
