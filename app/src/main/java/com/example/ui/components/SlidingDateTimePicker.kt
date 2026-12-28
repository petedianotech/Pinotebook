package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPinotebookPalette
import com.example.util.DateTimeFormatters
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Original glassmorphic sliding date ribbon and dual-track hour/minute time console.
 * Replaces default Android DatePickerDialog & TimePickerDialog completely.
 */
@Composable
fun SlidingDateTimePicker(
    selectedMillis: Long,
    use24Hour: Boolean,
    onDateTimeChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPinotebookPalette.current
    val haptic = LocalHapticFeedback.current

    val days = remember {
        val base = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        (0..60).map { offset ->
            (base.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
        }
    }

    val selectedCal = remember(selectedMillis) {
        Calendar.getInstance().apply { timeInMillis = selectedMillis }
    }

    val selectedDayIndex = remember(selectedMillis) {
        val idx = days.indexOfFirst { DateTimeFormatters.isSameDay(it, selectedCal) }
        if (idx >= 0) idx else 0
    }

    val currentHour24 = selectedCal.get(Calendar.HOUR_OF_DAY)
    val currentMinute = selectedCal.get(Calendar.MINUTE)
    val isPm = currentHour24 >= 12
    val displayHour = when {
        use24Hour -> currentHour24
        currentHour24 % 12 == 0 -> 12
        else -> currentHour24 % 12
    }

    val ribbonState = rememberLazyListState()
    LaunchedEffect(selectedDayIndex) {
        ribbonState.animateScrollToItem((selectedDayIndex - 1).coerceAtLeast(0))
    }

    fun updateCalendar(
        dayOffset: Int = selectedDayIndex,
        hour24: Int = currentHour24,
        minute: Int = currentMinute
    ) {
        val target = (days.getOrElse(dayOffset) { days.first() }.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour24.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        onDateTimeChange(target.timeInMillis)
    }

    val dayOfWeekFmt = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val monthFmt = remember { SimpleDateFormat("MMM", Locale.getDefault()) }

    val relativeText = DateTimeFormatters.formatRelativeRemaining(selectedMillis)
    val isPast = selectedMillis <= System.currentTimeMillis()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live readout header card
        GlassCard(
            strong = true,
            shape = RoundedCornerShape(18.dp),
            accentBorder = if (isPast) palette.warning else palette.primary
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (isPast) palette.warning else palette.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = DateTimeFormatters.formatShortDate(selectedMillis),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                    }
                    Text(
                        text = if (isPast) "Slide forward for a future alert" else "Alert $relativeText",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPast) palette.warning else palette.textSecondary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = String.format(
                            Locale.getDefault(),
                            "%02d:%02d",
                            displayHour,
                            currentMinute
                        ),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = palette.primary
                    )
                    if (!use24Hour) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            PeriodPill(
                                label = "AM",
                                selected = !isPm,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val newHour = if (currentHour24 >= 12) currentHour24 - 12 else currentHour24
                                    updateCalendar(hour24 = newHour)
                                }
                            )
                            PeriodPill(
                                label = "PM",
                                selected = isPm,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val newHour = if (currentHour24 < 12) currentHour24 + 12 else currentHour24
                                    updateCalendar(hour24 = newHour)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Quick date chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            item {
                GlassFilterChip(
                    label = "Today",
                    selected = selectedDayIndex == 0,
                    onClick = { updateCalendar(dayOffset = 0) },
                    testTag = "picker_today_chip"
                )
            }
            item {
                GlassFilterChip(
                    label = "Tomorrow",
                    selected = selectedDayIndex == 1,
                    onClick = { updateCalendar(dayOffset = 1) },
                    testTag = "picker_tomorrow_chip"
                )
            }
            item {
                val weekendIdx = remember {
                    days.indexOfFirst {
                        it.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY
                    }.coerceAtLeast(1)
                }
                GlassFilterChip(
                    label = "Weekend",
                    selected = selectedDayIndex == weekendIdx,
                    onClick = { updateCalendar(dayOffset = weekendIdx) }
                )
            }
            item {
                GlassFilterChip(
                    label = "Next week",
                    selected = selectedDayIndex == 7,
                    onClick = { updateCalendar(dayOffset = 7) }
                )
            }
        }

        // Horizontal sliding day ribbon
        LazyRow(
            state = ribbonState,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sliding_date_ribbon")
        ) {
            itemsIndexed(days) { index, cal ->
                val isSelected = index == selectedDayIndex
                val shape = RoundedCornerShape(16.dp)
                val bg = if (isSelected) palette.primary else palette.glassFill.copy(alpha = 0.6f)
                val border = if (isSelected) palette.primary else palette.glassBorderTop.copy(alpha = 0.45f)
                val primaryText = if (isSelected) palette.onPrimary else palette.textPrimary
                val secondaryText = if (isSelected) palette.onPrimary.copy(alpha = 0.8f) else palette.textMuted

                Column(
                    modifier = Modifier
                        .width(56.dp)
                        .clip(shape)
                        .background(bg, shape)
                        .border(1.dp, border, shape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            updateCalendar(dayOffset = index)
                        }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = dayOfWeekFmt.format(cal.time).uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryText
                    )
                    Text(
                        text = cal.get(Calendar.DAY_OF_MONTH).toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = primaryText
                    )
                    Text(
                        text = monthFmt.format(cal.time),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = secondaryText
                    )
                }
            }
        }

        // Sliding Hour & Minute Tracks
        GlassCard(shape = RoundedCornerShape(18.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = palette.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Slide Hour",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary
                        )
                    }
                    Text(
                        text = if (use24Hour) String.format(Locale.getDefault(), "%02d h", currentHour24)
                        else "$displayHour ${if (isPm) "PM" else "AM"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary
                    )
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    TickMarksRow(
                        tickCount = 24,
                        accentColor = palette.glassBorderTop.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 10.dp)
                    )
                    Slider(
                        value = currentHour24.toFloat(),
                        onValueChange = { raw ->
                            val snapped = raw.roundToInt().coerceIn(0, 23)
                            if (snapped != currentHour24) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                updateCalendar(hour24 = snapped)
                            }
                        },
                        valueRange = 0f..23f,
                        steps = 22,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.primary,
                            activeTrackColor = palette.primary,
                            inactiveTrackColor = palette.surfaceElevated,
                            activeTickColor = palette.onPrimary.copy(alpha = 0.35f),
                            inactiveTickColor = palette.glassBorderTop.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hour_slider")
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Slide Minute",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = String.format(Locale.getDefault(), ":%02d", currentMinute),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondary
                    )
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    TickMarksRow(
                        tickCount = 13,
                        accentColor = palette.glassBorderTop.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 10.dp)
                    )
                    Slider(
                        value = currentMinute.toFloat(),
                        onValueChange = { raw ->
                            val snapped = raw.roundToInt().coerceIn(0, 59)
                            if (snapped != currentMinute) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                updateCalendar(minute = snapped)
                            }
                        },
                        valueRange = 0f..59f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.secondary,
                            activeTrackColor = palette.secondary,
                            inactiveTrackColor = palette.surfaceElevated
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("minute_slider")
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Quick time presets
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val presets = listOf(
                        "+15m" to { System.currentTimeMillis() + 15 * 60_000L },
                        "+1h" to { System.currentTimeMillis() + 60 * 60_000L },
                        "9 AM" to {
                            (days[selectedDayIndex].clone() as Calendar).apply {
                                set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0)
                            }.timeInMillis
                        },
                        "1 PM" to {
                            (days[selectedDayIndex].clone() as Calendar).apply {
                                set(Calendar.HOUR_OF_DAY, 13); set(Calendar.MINUTE, 0)
                            }.timeInMillis
                        },
                        "6 PM" to {
                            (days[selectedDayIndex].clone() as Calendar).apply {
                                set(Calendar.HOUR_OF_DAY, 18); set(Calendar.MINUTE, 0)
                            }.timeInMillis
                        },
                        "9 PM" to {
                            (days[selectedDayIndex].clone() as Calendar).apply {
                                set(Calendar.HOUR_OF_DAY, 21); set(Calendar.MINUTE, 0)
                            }.timeInMillis
                        }
                    )
                    itemsIndexed(presets) { _, (label, compute) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surfaceElevated)
                                .border(
                                    1.dp,
                                    palette.glassBorderTop.copy(alpha = 0.45f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDateTimeChange(compute())
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalPinotebookPalette.current
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) palette.primary else palette.surfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) palette.onPrimary else palette.textMuted
        )
    }
}

@Composable
private fun TickMarksRow(
    tickCount: Int,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (tickCount <= 1) return@Canvas
        val step = size.width / (tickCount - 1)
        for (i in 0 until tickCount) {
            val x = i * step
            val tall = i % 3 == 0
            drawLine(
                color = if (tall) accentColor else accentColor.copy(alpha = 0.45f),
                start = Offset(x, size.height),
                end = Offset(x, if (tall) 0f else size.height * 0.45f),
                strokeWidth = if (tall) 2f else 1.2f
            )
        }
    }
}
