package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.api.tether.HealthProfileResponse
import kotlin.math.roundToInt

private val ONBOARDING_GOALS = listOf(
    1 to "Снижение веса",
    2 to "Набор массы",
    3 to "Рекомпозиция",
    4 to "Удержание веса"
)

private val ONBOARDING_ACTIVITIES = listOf(
    1 to "Сидячий",
    2 to "Лёгкий",
    3 to "Умеренный",
    4 to "Высокий",
    5 to "Экстремальный"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingBottomSheet(
    initialProfile: HealthProfileResponse,
    onComplete: (
        gender: String,
        age: Int,
        weight: Float,
        heightMeters: Float,
        activityLevel: Int,
        targetGoal: Int,
        targetSteps: Int
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var gender by remember { mutableStateOf(initialProfile.gender) }
    var ageText by remember { mutableStateOf(initialProfile.age.toString()) }
    var heightCmText by remember { mutableStateOf((initialProfile.height * 100f).roundToInt().toString()) }
    var weightText by remember { mutableStateOf(initialProfile.weight.roundToInt().toString()) }
    var activityLevel by remember { mutableIntStateOf(initialProfile.activityLevel.coerceIn(1, 5)) }
    var targetGoal by remember { mutableIntStateOf(initialProfile.targetGoal.coerceIn(1, 4)) }
    var targetStepsText by remember {
        mutableStateOf(if (initialProfile.targetSteps > 0) initialProfile.targetSteps.toString() else "8000")
    }
    var errorMsg by remember { mutableStateOf("") }

    val ageVal = ageText.toIntOrNull() ?: 25
    val heightCmVal = heightCmText.toFloatOrNull() ?: 175f
    val weightVal = weightText.toFloatOrNull() ?: 75f
    val previewKcal = remember(gender, ageVal, heightCmVal, weightVal, activityLevel, targetGoal) {
        val bmr = 10f * weightVal + 6.25f * heightCmVal - 5f * ageVal + if (gender == "m") 5f else -161f
        val mult = when (activityLevel) {
            1 -> 1.2f
            2 -> 1.375f
            3 -> 1.55f
            4 -> 1.7f
            else -> 1.9f
        }
        val tdee = bmr * mult
        val goalAdjusted = when (targetGoal) {
            1 -> tdee * 0.85f
            2 -> tdee * 1.15f
            3 -> tdee * 0.95f
            else -> tdee
        }
        goalAdjusted.roundToInt().coerceAtLeast(1200)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Настройка профиля",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Расчёт норм калорий, БЖУ и воды",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Закрыть")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Пол", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("m" to "Мужской", "f" to "Женский").forEach { (code, label) ->
                        FilterChip(
                            selected = gender == code,
                            onClick = { gender = code },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter { c -> c.isDigit() } },
                        label = { Text("Возраст") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heightCmText,
                        onValueChange = { heightCmText = it.filter { c -> c.isDigit() } },
                        label = { Text("Рост (см)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.replace(',', '.') },
                        label = { Text("Вес, кг", maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Ваша цель", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ONBOARDING_GOALS.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { (code, label) ->
                                FilterChip(
                                    selected = targetGoal == code,
                                    onClick = { targetGoal = code },
                                    label = { Text(label, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Text("Уровень активности", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ONBOARDING_ACTIVITIES) { (code, label) ->
                        FilterChip(
                            selected = activityLevel == code,
                            onClick = { activityLevel = code },
                            label = { Text(label, fontSize = 12.sp, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = targetStepsText,
                    onValueChange = { targetStepsText = it.filter { c -> c.isDigit() } },
                    label = { Text("Цель шагов в день") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Ориентировочная дневная норма",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$previewKcal ккал/день",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (errorMsg.isNotEmpty()) {
                    Text(errorMsg, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }

                Button(
                    onClick = {
                        val a = ageText.toIntOrNull()
                        val h = heightCmText.toFloatOrNull()
                        val w = weightText.toFloatOrNull()
                        val s = targetStepsText.toIntOrNull() ?: 8000
                        when {
                            a == null || a !in 12..125 -> errorMsg = "Укажите возраст от 12 до 125"
                            h == null || h !in 80f..250f -> errorMsg = "Укажите рост от 80 до 250 см"
                            w == null || w !in 25f..350f -> errorMsg = "Укажите вес от 25 до 350 кг"
                            else -> onComplete(gender, a, w, h / 100f, activityLevel, targetGoal, s.coerceAtLeast(0))
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Сохранить и продолжить", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
