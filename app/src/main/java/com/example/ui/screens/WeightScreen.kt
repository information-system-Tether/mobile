package com.example.ui.screens

import android.app.DatePickerDialog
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.api.tether.HealthProfileResponse
import com.example.data.model.WeightEntry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class WeightPeriod(val labelRu: String) {
    DAYS_30("30 дней"),
    DAYS_14("14 дней"),
    CUSTOM("Выбор")
}

@Composable
fun WeightScreen(
    healthProfile: HealthProfileResponse,
    weightEntries: List<WeightEntry>,
    selectedDate: String,
    onSaveWeight: (date: String, weightKg: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val displayFmt = remember { SimpleDateFormat("d MMMM", Locale.forLanguageTag("ru")) }
    val shortNumericFmt = remember { SimpleDateFormat("dd.MM.yy", Locale.US) }
    val today = remember { sdf.format(Date()) }

    fun shiftDate(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, days)
        return sdf.format(cal.time)
    }

    var period by remember { mutableStateOf(WeightPeriod.DAYS_30) }
    var customStart by remember { mutableStateOf(shiftDate(-29)) }
    var customEnd by remember { mutableStateOf(today) }
    var showAddDialog by remember { mutableStateOf(false) }

    val startDate = when (period) {
        WeightPeriod.DAYS_30 -> shiftDate(-29)
        WeightPeriod.DAYS_14 -> shiftDate(-13)
        WeightPeriod.CUSTOM -> customStart
    }
    val endDate = if (period == WeightPeriod.CUSTOM) customEnd else today

    val filtered = remember(weightEntries, startDate, endDate) {
        weightEntries.filter { it.date >= startDate && it.date <= endDate }.sortedBy { it.date }
    }

    val latestWeight = filtered.lastOrNull()?.weightKg ?: weightEntries.lastOrNull()?.weightKg ?: healthProfile.weight
    val weightDiff = if (filtered.size >= 2) filtered.last().weightKg - filtered.first().weightKg else null
    val spanDays = remember(filtered) {
        if (filtered.size < 2) 0 else try {
            val d1 = sdf.parse(filtered.first().date)?.time ?: 0L
            val d2 = sdf.parse(filtered.last().date)?.time ?: 0L
            ((d2 - d1) / 86_400_000L).toInt().coerceAtLeast(1)
        } catch (_: Exception) {
            0
        }
    }
    val weeklyRate = if (spanDays > 0 && weightDiff != null) (weightDiff / spanDays) * 7f else null

    fun pickDate(initial: String, maxDateMillis: Long = System.currentTimeMillis(), onPicked: (String) -> Unit) {
        val cal = Calendar.getInstance()
        try {
            sdf.parse(initial)?.let { cal.time = it }
        } catch (_: Exception) {}
        DatePickerDialog(
            context,
            { _, y, m, d ->
                val c = Calendar.getInstance().apply { set(y, m, d) }
                onPicked(sdf.format(c.time))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.maxDate = maxDateMillis
        }.show()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // KPI Summary Row
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.MonitorWeight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Текущий вес",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f кг", latestWeight),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1
                            )
                            val diffText = when {
                                weightDiff == null -> "Нет истории"
                                weightDiff < 0 -> String.format(Locale.US, "%.1f кг за период", weightDiff)
                                weightDiff > 0 -> String.format(Locale.US, "+%.1f кг за период", weightDiff)
                                else -> "Без изменений"
                            }
                            Text(
                                text = diffText,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = { showAddDialog = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Записать", fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
        }

        // Period Filter + Custom Range
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Динамика веса",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (weeklyRate != null) {
                            val sign = if (weeklyRate > 0) "+" else ""
                            Text(
                                text = String.format(Locale.US, "%s%.1f кг/нед", sign, weeklyRate),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeightPeriod.entries.forEach { p ->
                            FilterChip(
                                selected = period == p,
                                onClick = { period = p },
                                label = { Text(p.labelRu) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            )
                        }
                    }

                    if (period == WeightPeriod.CUSTOM) {
                        val startShort = try { sdf.parse(customStart)?.let { shortNumericFmt.format(it) } ?: customStart } catch (_: Exception) { customStart }
                        val endShort = try { sdf.parse(customEnd)?.let { shortNumericFmt.format(it) } ?: customEnd } catch (_: Exception) { customEnd }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    pickDate(customStart) { picked ->
                                        customStart = if (picked > customEnd) customEnd else picked
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("С $startShort", fontSize = 12.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    pickDate(customEnd) { picked ->
                                        customEnd = if (picked < customStart) customStart else picked
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("По $endShort", fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }

                    WeightLineChart(entries = filtered)
                }
            }
        }

        // Weigh-ins List
        item {
            Text(
                text = "История взвешиваний (${filtered.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = "Нет взвешиваний за выбранный период. Нажмите «Записать», чтобы добавить первое измерение.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            val reversed = filtered.reversed()
            itemsIndexed(reversed) { idx, entry ->
                val prev = reversed.getOrNull(idx + 1)
                val delta = prev?.let { entry.weightKg - it.weightKg }
                val dateLabel = try {
                    sdf.parse(entry.date)?.let { displayFmt.format(it) } ?: entry.date
                } catch (_: Exception) {
                    entry.date
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (entry.isSynced) "Синхронизировано" else "Локальная запись",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (delta != null) {
                                val sign = if (delta > 0) "+" else ""
                                Text(
                                    text = String.format(Locale.US, "%s%.1f кг", sign, delta),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.padding(end = 10.dp)
                                )
                            }
                            Text(
                                text = String.format(Locale.US, "%.1f кг", entry.weightKg),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        RecordWeightDialog(
            initialDate = selectedDate,
            initialWeight = latestWeight,
            onPickDate = { cur, cb -> pickDate(cur, System.currentTimeMillis(), cb) },
            onSave = { dt, w ->
                onSaveWeight(dt, w)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
private fun WeightLineChart(entries: List<WeightEntry>) {
    if (entries.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Нет взвешиваний за выбранный период",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val minVal = entries.minOf { it.weightKg }
    val maxVal = entries.maxOf { it.weightKg }
    val lineColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val dotAccent = MaterialTheme.colorScheme.tertiary

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = String.format(Locale.US, "Макс: %.1f кг", maxVal),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = String.format(Locale.US, "Мин: %.1f кг", minVal),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val w = size.width
            val h = size.height
            val padX = 12.dp.toPx()
            val padY = 16.dp.toPx()
            val usableW = (w - 2 * padX).coerceAtLeast(1f)
            val usableH = (h - 2 * padY).coerceAtLeast(1f)

            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                val y = padY + usableH * frac
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
            }

            val span = (maxVal - minVal).takeIf { it > 0.05f } ?: 1f
            val pts = entries.mapIndexed { idx, entry ->
                val x = if (entries.size == 1) w / 2f else padX + (idx.toFloat() / (entries.size - 1)) * usableW
                val normY = (entry.weightKg - minVal) / span
                val y = padY + usableH * (1f - normY)
                Offset(x, y)
            }

            if (pts.size > 1) {
                val path = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 1 until pts.size) {
                        lineTo(pts[i].x, pts[i].y)
                    }
                }
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            pts.forEachIndexed { idx, pt ->
                val isLast = idx == pts.lastIndex
                drawCircle(
                    color = if (isLast) dotAccent else lineColor,
                    radius = if (isLast) 6.dp.toPx() else 4.dp.toPx(),
                    center = pt
                )
            }
        }
    }
}

@Composable
private fun RecordWeightDialog(
    initialDate: String,
    initialWeight: Float,
    onPickDate: (String, (String) -> Unit) -> Unit,
    onSave: (String, Float) -> Unit,
    onDismiss: () -> Unit
) {
    var date by remember { mutableStateOf(initialDate) }
    var weightText by remember {
        mutableStateOf(String.format(Locale.US, "%.1f", initialWeight))
    }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Записать вес", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onPickDate(date) { date = it } },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Дата: $date")
                }

                OutlinedTextField(
                    value = weightText,
                    onValueChange = {
                        error = ""
                        weightText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.replace(',', '.')
                    },
                    label = { Text("Вес (кг)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error.isNotEmpty()) {
                    Text(error, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = weightText.toFloatOrNull()
                    if (w == null || w < 20f || w > 400f) {
                        error = "Укажите вес от 20 до 400 кг"
                    } else {
                        onSave(date, w)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
