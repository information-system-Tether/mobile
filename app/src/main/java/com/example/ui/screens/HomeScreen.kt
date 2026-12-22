package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.api.tether.HealthProfileResponse
import com.example.data.model.DailyNutrientStats
import com.example.data.model.UserAccount
import com.example.data.model.WeeklyAnalytics
import com.example.data.model.WeightEntry
import com.example.data.model.Workout
import com.example.data.model.WorkoutSession
import com.example.ui.viewmodel.AppSection
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    account: UserAccount,
    healthProfile: HealthProfileResponse,
    dailyStats: DailyNutrientStats,
    weeklyAnalytics: WeeklyAnalytics,
    weightEntries: List<WeightEntry>,
    workouts: List<Workout>,
    workoutSessions: List<WorkoutSession>,
    onUpdateSteps: (Int) -> Unit,
    onNavigateSection: (AppSection) -> Unit,
    modifier: Modifier = Modifier
) {
    var showStepsDialog by remember { mutableStateOf(false) }

    val greetingName = account.displayName.ifBlank { "Пользователь" }
    val todayDateLabel = remember {
        val raw = SimpleDateFormat("EEEE, d MMMM", Locale.forLanguageTag("ru")).format(Date())
        raw.replaceFirstChar { it.uppercase() }
    }

    val targetCalories = dailyStats.goals.caloriesGoal.roundToInt().coerceAtLeast(1)
    val consumedCalories = dailyStats.totalCalories.roundToInt()
    val remainingCalories = (targetCalories - consumedCalories).coerceAtLeast(0)
    val calProgress = (dailyStats.totalCalories / targetCalories).coerceIn(0f, 1f)

    val targetWaterMl = dailyStats.goals.waterGoalMl.coerceAtLeast(1)
    val waterMl = dailyStats.waterConsumedMl
    val waterPercent = ((waterMl * 100f) / targetWaterMl).roundToInt().coerceIn(0, 100)
    val remainingWaterMl = (targetWaterMl - waterMl).coerceAtLeast(0)

    val steps = dailyStats.stepsCount
    val targetSteps = dailyStats.goals.stepGoal.coerceAtLeast(1)
    val stepsKm = String.format(Locale.US, "%.1f", (steps * 0.762f) / 1000f)

    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val strengthWorkoutsToday = workoutSessions.filter { it.date == todayStr }
    val workoutMinutes = workouts.sumOf { it.durationMinutes } +
        strengthWorkoutsToday.sumOf { (it.durationSeconds / 60).toInt().coerceAtLeast(1) }
    val workoutKcal = workouts.sumOf { it.caloriesBurned.toDouble() }.toInt() +
        strengthWorkoutsToday.sumOf { it.caloriesBurned.toDouble() }.toInt()
    val workoutCount = workouts.size + strengthWorkoutsToday.size
    val displayActivityKcal = if (workoutKcal > 0) workoutKcal else dailyStats.stepsBurnedCalories.roundToInt()

    val currentWeight = weightEntries.lastOrNull()?.weightKg ?: healthProfile.weight
    val weightDiff = if (weightEntries.size >= 2) {
        weightEntries.last().weightKg - weightEntries.first().weightKg
    } else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Greeting
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Привет, $greetingName!",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = todayDateLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Calorie & Macro Hero Card (matches Web HomePage)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val trackColor = MaterialTheme.colorScheme.tertiary
                    val progressColor = MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier.size(104.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(104.dp)) {
                            val stroke = 14.dp.toPx()
                            val inset = stroke / 2f
                            val arcSize = Size(size.width - stroke, size.height - stroke)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Butt)
                            )
                            if (calProgress > 0f) {
                                drawArc(
                                    color = progressColor,
                                    startAngle = -90f,
                                    sweepAngle = calProgress * 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$consumedCalories",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "из $targetCalories",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Осталось употребить",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$remainingCalories ккал",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        HomeMacroBar(
                            label = "Белки",
                            current = dailyStats.totalProtein.roundToInt(),
                            goal = dailyStats.goals.proteinGoalGrams.roundToInt(),
                            barColor = MaterialTheme.colorScheme.primaryContainer,
                            fillColor = MaterialTheme.colorScheme.primary
                        )
                        HomeMacroBar(
                            label = "Жиры",
                            current = dailyStats.totalFat.roundToInt(),
                            goal = dailyStats.goals.fatGoalGrams.roundToInt(),
                            barColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            fillColor = MaterialTheme.colorScheme.tertiary
                        )
                        HomeMacroBar(
                            label = "Углеводы",
                            current = dailyStats.totalCarbs.roundToInt(),
                            goal = dailyStats.goals.carbsGoalGrams.roundToInt(),
                            barColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            fillColor = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // Quick 2x2 Metric Grid: Вода, Шаги, Активность, Вес
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeMetricTile(
                        title = "Вода",
                        value = "$waterMl / $targetWaterMl мл",
                        subtitle = "$waterPercent% цели",
                        icon = Icons.Default.LocalDrink,
                        actionLabel = "Управлять",
                        onClick = { onNavigateSection(AppSection.WATER) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    HomeMetricTile(
                        title = "Шаги",
                        value = "%,d".format(steps),
                        subtitle = if (steps > 0) "$stepsKm км" else "Цель: %,d".format(targetSteps),
                        icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                        actionLabel = if (steps > 0) "Изменить" else "Вписать",
                        onClick = { showStepsDialog = true },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeMetricTile(
                        title = "Активность",
                        value = if (displayActivityKcal > 0) "$displayActivityKcal ккал" else "—",
                        subtitle = when {
                            workoutCount > 0 -> "$workoutMinutes мин · $workoutCount тр."
                            steps > 0 -> "От шагов за день"
                            else -> "Нет данных"
                        },
                        icon = Icons.Default.LocalFireDepartment,
                        actionLabel = "Тренировки",
                        onClick = { onNavigateSection(AppSection.WORKOUTS) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    HomeMetricTile(
                        title = "Вес",
                        value = String.format(Locale.US, "%.1f кг", currentWeight),
                        subtitle = if (weightDiff != null) {
                            val sign = if (weightDiff > 0) "+" else ""
                            String.format(Locale.US, "%s%.1f кг", sign, weightDiff)
                        } else "График",
                        icon = Icons.Default.MonitorWeight,
                        actionLabel = "Динамика",
                        onClick = { onNavigateSection(AppSection.WEIGHT) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }

        // Weekly Balance Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateSection(AppSection.ADVICE) },
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Баланс недели",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Подробнее →",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val days = weeklyAnalytics.days
                    val maxCal = days.maxOfOrNull { it.calories }.orZero().coerceAtLeast(targetCalories.toFloat())
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        days.forEachIndexed { idx, day ->
                            val frac = (day.calories / maxCal).coerceIn(0.05f, 1f)
                            val isTodayBar = idx == days.lastIndex
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(84.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((84f * frac).dp)
                                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                            .background(
                                                if (isTodayBar) MaterialTheme.colorScheme.tertiary
                                                else MaterialTheme.colorScheme.tertiaryContainer
                                            )
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = day.dayOfWeek,
                                    fontSize = 11.sp,
                                    fontWeight = if (isTodayBar) FontWeight.Bold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Focus of the day Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Фокус дня",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (remainingWaterMl > 0) {
                            "Осталось выпить $remainingWaterMl мл воды. Цель по шагам — %,d.".format(targetSteps)
                        } else {
                            "Норма воды выполнена. Цель по шагам — %,d.".format(targetSteps)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { (waterMl.toFloat() / targetWaterMl).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("$waterMl мл", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$targetWaterMl мл", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Quick links to web-ported sections (balanced 2x2 filled grid)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickNavChip(
                        label = "База знаний",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        onClick = { onNavigateSection(AppSection.KNOWLEDGE) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickNavChip(
                        label = "Трекинг",
                        icon = Icons.Default.Explore,
                        onClick = { onNavigateSection(AppSection.TRACKING) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickNavChip(
                        label = "Тренировки",
                        icon = Icons.Default.FitnessCenter,
                        onClick = { onNavigateSection(AppSection.WORKOUTS) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickNavChip(
                        label = "Советы",
                        icon = Icons.Default.QueryStats,
                        onClick = { onNavigateSection(AppSection.ADVICE) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showStepsDialog) {
        ManualStepsDialog(
            initialSteps = steps,
            onSave = { newSteps ->
                onUpdateSteps(newSteps)
                showStepsDialog = false
            },
            onDismiss = { showStepsDialog = false }
        )
    }
}

@Composable
private fun HomeMacroBar(
    label: String,
    current: Int,
    goal: Int,
    barColor: Color,
    fillColor: Color
) {
    val safeGoal = goal.coerceAtLeast(1)
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$current г из $goal г", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { (current.toFloat() / safeGoal).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = fillColor,
            trackColor = barColor
        )
    }
}

@Composable
private fun HomeMetricTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    actionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = actionLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickNavChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ManualStepsDialog(
    initialSteps: Int,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember(initialSteps) {
        mutableStateOf(if (initialSteps > 0) initialSteps.toString() else "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Шаги за сегодня", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Шаги считаются автоматически, но их можно изменить вручную.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.filter { c -> c.isDigit() } },
                    label = { Text("Количество шагов") },
                    placeholder = { Text("Например: 8500") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(3000, 6000, 10000, 12000)) { preset ->
                        FilterChip(
                            selected = input == preset.toString(),
                            onClick = { input = preset.toString() },
                            label = { Text("${preset / 1000} тыс.", maxLines = 1) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave((input.toIntOrNull() ?: 0).coerceIn(0, 500000)) },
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

private fun Float?.orZero(): Float = this ?: 0f
