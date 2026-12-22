package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.LoggedFood
import com.example.data.model.MealType
import kotlin.math.roundToInt

@Composable
fun EditFoodEntryDialog(
    entry: LoggedFood,
    onSave: (LoggedFood) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(entry) { mutableStateOf(entry.name) }
    var gramsText by remember(entry) { mutableStateOf(entry.weightGrams.roundToInt().coerceAtLeast(1).toString()) }
    var caloriesText by remember(entry) { mutableStateOf(entry.calories.roundToInt().toString()) }
    var proteinText by remember(entry) { mutableStateOf(entry.protein.roundToInt().toString()) }
    var fatText by remember(entry) { mutableStateOf(entry.fat.roundToInt().toString()) }
    var carbsText by remember(entry) { mutableStateOf(entry.carbs.roundToInt().toString()) }
    var selectedMeal by remember(entry) { mutableStateOf(entry.mealType) }

    val baseGrams = entry.weightGrams.takeIf { it > 0f } ?: 100f

    fun onGramsUpdated(raw: String) {
        val cleaned = raw.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.')
        gramsText = cleaned
        val newGrams = cleaned.toFloatOrNull()
        if (newGrams != null && newGrams > 0f) {
            val scale = newGrams / baseGrams
            caloriesText = (entry.calories * scale).roundToInt().toString()
            proteinText = (entry.protein * scale).roundToInt().toString()
            fatText = (entry.fat * scale).roundToInt().toString()
            carbsText = (entry.carbs * scale).roundToInt().toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Редактировать запись", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        listOf(MealType.BREAKFAST, MealType.LUNCH),
                        listOf(MealType.DINNER, MealType.SNACK)
                    ).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { meal ->
                                FilterChip(
                                    selected = selectedMeal == meal,
                                    onClick = { selectedMeal = meal },
                                    label = { Text(meal.displayNameRu, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = gramsText,
                    onValueChange = ::onGramsUpdated,
                    label = { Text("Порция (г/мл)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = caloriesText,
                        onValueChange = { caloriesText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.replace(',', '.') },
                        label = { Text("Ккал") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = proteinText,
                        onValueChange = { proteinText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.replace(',', '.') },
                        label = { Text("Б (г)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.replace(',', '.') },
                        label = { Text("Ж (г)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbsText,
                        onValueChange = { carbsText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.replace(',', '.') },
                        label = { Text("У (г)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val g = gramsText.toFloatOrNull()?.coerceAtLeast(1f) ?: entry.weightGrams
                    onSave(
                        entry.copy(
                            name = title.trim().ifEmpty { entry.name },
                            mealType = selectedMeal,
                            weightGrams = g,
                            calories = caloriesText.toFloatOrNull() ?: entry.calories,
                            protein = proteinText.toFloatOrNull() ?: entry.protein,
                            fat = fatText.toFloatOrNull() ?: entry.fat,
                            carbs = carbsText.toFloatOrNull() ?: entry.carbs
                        )
                    )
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
