package com.example.data.model

import com.example.data.api.tether.HealthProfileResponse
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DayStatsSummary(
    val date: String,            // YYYY-MM-DD
    val dayOfWeek: String,       // Пн, Вт, Ср, ...
    val calories: Float = 0f,
    val targetCalories: Float = 2000f,
    val protein: Float = 0f,
    val targetProtein: Float = 125f,
    val fat: Float = 0f,
    val targetFat: Float = 65f,
    val carbs: Float = 0f,
    val targetCarbs: Float = 230f,
    val waterMl: Int = 0,
    val targetWaterMl: Int = 2000,
    val steps: Int = 0,
    val targetSteps: Int = 10000,
    val burnedCalories: Float = 0f
) {
    val hydrationPercent: Float
        get() = if (targetWaterMl > 0) ((waterMl.toFloat() / targetWaterMl.toFloat()) * 100f).coerceAtLeast(0f) else 0f

    val caloriePercent: Float
        get() = if (targetCalories > 0) ((calories / targetCalories) * 100f).coerceAtLeast(0f) else 0f

    val totalMacroCalories: Float
        get() = (protein * 4f) + (fat * 9f) + (carbs * 4f)

    val proteinEnergyPercent: Int
        get() = if (totalMacroCalories > 0) ((protein * 4f / totalMacroCalories) * 100f).toInt() else 0

    val fatEnergyPercent: Int
        get() = if (totalMacroCalories > 0) ((fat * 9f / totalMacroCalories) * 100f).toInt() else 0

    val carbsEnergyPercent: Int
        get() = if (totalMacroCalories > 0) ((carbs * 4f / totalMacroCalories) * 100f).toInt() else 0
}

data class WeeklyAnalytics(
    val days: List<DayStatsSummary>,
    val averageCalories: Float,
    val averageProtein: Float,
    val averageFat: Float,
    val averageCarbs: Float,
    val averageWaterMl: Int,
    val averageSteps: Int,
    val totalBurnedCalories: Float,
    val targetCalories: Float,
    val targetWaterMl: Int,
    val targetSteps: Int
) {
    val calorieCompliancePercent: Int
        get() {
            if (days.isEmpty() || targetCalories <= 0) return 0
            val metCount = days.count { it.calories in (targetCalories * 0.85f)..(targetCalories * 1.15f) }
            return ((metCount.toFloat() / days.size) * 100f).toInt()
        }

    val hydrationCompliancePercent: Int
        get() {
            if (days.isEmpty() || targetWaterMl <= 0) return 0
            val metCount = days.count { it.waterMl >= targetWaterMl }
            return ((metCount.toFloat() / days.size) * 100f).toInt()
        }
}

enum class InsightCategory(val displayName: String) {
    ALL("Все"),
    CALORIES("Калории"),
    WATER("Водный баланс"),
    PROTEIN("Белок и мышцы"),
    RECOVERY("Сон и режим")
}

data class SmartInsight(
    val id: String,
    val category: InsightCategory,
    val title: String,
    val description: String,
    val actionableTip: String,
    val tag: String,
    val iconName: String
)

object SmartInsightsEngine {

    /**
     * Формула Миффлина — Сан Жеора:
     * BMR = 10 * weight(kg) + 6.25 * height(cm) - 5 * age(years) + s
     * s = +5 для мужчин, -161 для женщин.
     */
    fun calculateBmr(gender: String, weightKg: Float, heightCm: Float, ageYears: Int): Float {
        val s = if (gender.trim().lowercase() == "m" || gender.trim().lowercase() == "мужской" || gender.trim().lowercase() == "муж.") 5f else -161f
        return (10f * weightKg) + (6.25f * heightCm) - (5f * ageYears) + s
    }

    /**
     * TDEE = BMR * ActivityMultiplier
     */
    fun calculateTdee(bmr: Float, activityLevel: Int): Float {
        val mult = when (activityLevel) {
            1 -> 1.2f     // Сидячий
            2 -> 1.375f   // Легкая активность
            3 -> 1.55f    // Умеренная активность
            4 -> 1.725f   // Высокая активность
            5 -> 1.9f     // Экстремальная / атлет
            else -> 1.2f
        }
        return bmr * mult
    }

    /**
     * Расчет суточных норм воды: 33 мл на 1 кг веса тела + добавка на тренировки
     */
    fun calculateWaterNormMl(weightKg: Float, workoutMinutes: Int = 0): Int {
        val baseMl = (weightKg * 33f).toInt()
        val extraWorkoutMl = (workoutMinutes / 30) * 250
        return baseMl + extraWorkoutMl
    }

    /**
     * Расчет нормы белка в граммах в зависимости от цели и веса
     */
    fun calculateProteinNormGrams(weightKg: Float, targetGoal: Int): Float {
        val perKg = when (targetGoal) {
            1 -> 1.8f // Похудение (сохранение мышц)
            2 -> 2.0f // Набор массы
            3 -> 2.2f // Рельеф / сушка
            else -> 1.4f // Поддержание
        }
        return weightKg * perKg
    }

    /**
     * Генерация персонализированных советов и аналитики
     */
    fun generateInsights(
        profile: HealthProfileResponse,
        todayStats: DailyNutrientStats,
        weeklyAnalytics: WeeklyAnalytics?,
        workoutsCount: Int = 0
    ): List<SmartInsight> {
        val insights = mutableListOf<SmartInsight>()
        val weight = profile.weight.coerceAtLeast(40f)
        val targetKcal = profile.maxTargetCalories.coerceAtLeast(1200f)
        val currentKcal = todayStats.totalCalories
        val goalId = profile.targetGoal

        // 1. СОВЕТ ПО КАЛОРИЯМ И ЦЕЛИ (Дефицит / Профицит)
        val calorieDiff = currentKcal - targetKcal
        when (goalId) {
            1 -> { // Снижение веса
                val tip = if (currentKcal == 0f) {
                    "При похудении обычно держат дефицит 15–20% (цель: ${targetKcal.toInt()} ккал). Не опускайтесь ниже базового обмена."
                } else if (calorieDiff < -400) {
                    "Дефицит больше 400 ккал от нормы. Добавьте перекус с белком или сложными углеводами."
                } else if (calorieDiff > 100) {
                    "Сегодня калорий на ${calorieDiff.toInt()} ккал больше цели. Прогулка на 30–40 минут поможет сбалансировать день."
                } else {
                    "Хороший баланс: вы в рабочем диапазоне дефицита."
                }
                insights.add(
                    SmartInsight(
                        id = "cal_weight_loss",
                        category = InsightCategory.CALORIES,
                        title = "Калорийность при снижении веса",
                        description = "Для плавного снижения веса обычно достаточно дефицита 300–500 ккал в день.",
                        actionableTip = tip,
                        tag = "Дефицит",
                        iconName = "local_fire_department"
                    )
                )
            }
            2 -> { // Набор массы
                val tip = if (currentKcal < targetKcal * 0.8f) {
                    "Для набора массы нужен умеренный профицит (+250–350 ккал). Подойдут орехи, крупы или цельнозерновой хлеб."
                } else {
                    "Вы в целевом диапазоне. Старайтесь не превышать профицит более 400 ккал в день."
                }
                insights.add(
                    SmartInsight(
                        id = "cal_mass_gain",
                        category = InsightCategory.CALORIES,
                        title = "Профицит для набора массы",
                        description = "Для роста мышц важны стабильный профицит энергии и достаточный белок.",
                        actionableTip = tip,
                        tag = "Профицит +10–15%",
                        iconName = "trending_up"
                    )
                )
            }
            3 -> { // Рельеф
                insights.add(
                    SmartInsight(
                        id = "cal_relief",
                        category = InsightCategory.CALORIES,
                        title = "Работа на рельеф",
                        description = "Умеренный дефицит около 10% вместе с высоким белком помогает сохранять мышечную массу.",
                        actionableTip = "Основную часть углеводов удобнее оставлять до и после тренировок, а вечером делать упор на белок и овощи.",
                        tag = "Баланс БЖУ",
                        iconName = "fitness_center"
                    )
                )
            }
            else -> { // Поддержание
                insights.add(
                    SmartInsight(
                        id = "cal_maintenance",
                        category = InsightCategory.CALORIES,
                        title = "Поддержание веса",
                        description = "Равный приход и расход энергии помогают удерживать стабильный вес.",
                        actionableTip = "Ориентируйтесь на ${targetKcal.toInt()} ккал в день и чередуйте источники белка, жиров и сложных углеводов.",
                        tag = "Баланс",
                        iconName = "balance"
                    )
                )
            }
        }

        // 2. СОВЕТ ПО ВОДНОМУ БАЛАНСУ
        val waterTarget = if (profile.targetWater > 0) (profile.targetWater * 1000).toInt() else calculateWaterNormMl(weight)
        val waterCurrent = todayStats.waterConsumedMl
        val hydrationPercent = if (waterTarget > 0) (waterCurrent.toFloat() / waterTarget * 100f).toInt() else 0

        val waterTip = when {
            workoutsCount > 0 -> "В день тренировки добавьте 500–750 мл воды, чтобы восполнить расход жидкости."
            hydrationPercent < 50 -> "Пока выпито меньше половины нормы. Попробуйте добавлять по стакану (250 мл) каждые 1,5–2 часа."
            hydrationPercent in 50..85 -> "До дневной нормы осталось ${waterTarget - waterCurrent} мл."
            else -> "Дневная норма воды выполнена."
        }

        insights.add(
            SmartInsight(
                id = "water_balance",
                category = InsightCategory.WATER,
                title = "Водный баланс",
                description = "Вода влияет на самочувствие, терморегуляцию и восстановление после нагрузок.",
                actionableTip = waterTip,
                tag = "$hydrationPercent% цели",
                iconName = "water_drop"
            )
        )

        // 3. СОВЕТ ПО БЕЛКУ И ВОССТАНОВЛЕНИЮ МЫШЦ
        val targetProtein = profile.targetProteins.coerceAtLeast(weight * 1.5f)
        val currentProtein = todayStats.totalProtein
        val proteinRatio = currentProtein / weight

        val proteinTip = when {
            workoutsCount > 0 -> "После силовой тренировки удобно добавить 25–35 г белка (яйца, птица, творог) в течение 1–2 часов."
            proteinRatio < 1.2f -> "Сейчас около ${String.format(Locale.US, "%.1f", proteinRatio)} г белка на кг веса. В следующий приём пищи можно добавить творог, рыбу, бобовые или протеин."
            else -> "Белка за день достаточно (${currentProtein.toInt()} г)."
        }

        insights.add(
            SmartInsight(
                id = "protein_recovery",
                category = InsightCategory.PROTEIN,
                title = "Белок и восстановление",
                description = "Достаточный белок помогает мышцам восстанавливаться и дольше сохранять сытость.",
                actionableTip = proteinTip,
                tag = "${currentProtein.toInt()} из ${targetProtein.toInt()} г",
                iconName = "egg_alt"
            )
        )

        // 4. СОВЕТ ПО КАЧЕСТВУ СНА И ИНТЕРВАЛАМ ПИТАНИЯ
        insights.add(
            SmartInsight(
                id = "sleep_and_timing",
                category = InsightCategory.RECOVERY,
                title = "Сон и вечерний рацион",
                description = "Недосып усиливает чувство голода и тягу к сладкому на следующий день.",
                actionableTip = "Старайтесь спать 7,5–8,5 часов и ужинать за 2,5–3 часа до сна без избытка простых сахаров.",
                tag = "Режим сна",
                iconName = "bedtime"
            )
        )

        // 5. РЕЖИМ ПИТАНИЯ
        insights.add(
            SmartInsight(
                id = "meal_intervals",
                category = InsightCategory.RECOVERY,
                title = "Интервалы между приёмами пищи",
                description = "Равномерные паузы по 3,5–4,5 часа помогают избегать сильного голода к вечеру.",
                actionableTip = "Распределите калории на 3 основных приёма пищи и 1–2 перекуса.",
                tag = "Режим дня",
                iconName = "schedule"
            )
        )

        return insights
    }
}
