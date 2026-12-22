package com.example

import com.example.data.api.tether.HealthProfileResponse
import com.example.data.health.StepSensorManager
import com.example.data.model.DailyGoals
import com.example.data.model.DailyNutrientStats
import com.example.data.model.DayStatsSummary
import com.example.data.model.FoodProduct
import com.example.data.model.FoodProductType
import com.example.data.model.InsightCategory
import com.example.data.model.LoggedExercise
import com.example.data.model.LoggedSet
import com.example.data.model.MuscleGroup
import com.example.data.model.SetKind
import com.example.data.model.SmartInsightsEngine
import com.example.data.model.StepActivityStats
import com.example.data.model.UserAccount
import com.example.data.model.WeeklyAnalytics
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutSession
import com.example.data.repository.DefaultFoodDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionAndValidationTest {

    @Test
    fun `portion scaling handles zero and fractional weights`() {
        val oats = FoodProduct(
            id = "o1",
            name = "Овсянка",
            caloriesPer100g = 352f,
            proteinPer100g = 12.3f,
            fatPer100g = 6.2f,
            carbsPer100g = 61.8f,
            fiberPer100g = 10.6f,
            sugarPer100g = 1.2f,
            sodiumPer100g = 0.05f
        )

        val zero = oats.calculateForWeight(0f)
        assertEquals(0f, zero.calories, 0.001f)
        assertEquals(0f, zero.protein, 0.001f)

        val portion = oats.calculateForWeight(75f)
        assertEquals(264f, portion.calories, 0.01f)
        assertEquals(9.225f, portion.protein, 0.01f)
        assertEquals(7.95f, portion.fiber, 0.01f)
    }

    @Test
    fun `daily stats clamps progress and remaining calories at boundaries`() {
        val zeroGoal = DailyNutrientStats(
            date = "2026-12-20",
            goals = DailyGoals(
                caloriesGoal = 0f,
                proteinGoalGrams = 0f,
                fatGoalGrams = 0f,
                carbsGoalGrams = 0f,
                fiberGoalGrams = 0f,
                waterGoalMl = 0
            ),
            totalCalories = 500f
        )
        assertEquals(0f, zeroGoal.calorieProgress, 0.001f)
        assertEquals(0f, zeroGoal.proteinProgress, 0.001f)
        assertEquals(0f, zeroGoal.fatProgress, 0.001f)
        assertEquals(0f, zeroGoal.carbsProgress, 0.001f)
        assertEquals(0f, zeroGoal.fiberProgress, 0.001f)
        assertEquals(0f, zeroGoal.waterProgress, 0.001f)
        assertEquals(0, zeroGoal.proteinEnergyPercent)
        assertEquals(0, zeroGoal.fatEnergyPercent)
        assertEquals(0, zeroGoal.carbsEnergyPercent)
        assertEquals(0f, zeroGoal.remainingCalories, 0.001f)

        val overflow = DailyNutrientStats(
            date = "2026-12-20",
            goals = DailyGoals(caloriesGoal = 2000f, waterGoalMl = 2000),
            totalCalories = 2600f,
            waterConsumedMl = 3000,
            totalBurnedCalories = 200f
        )
        assertEquals(1f, overflow.calorieProgress, 0.001f)
        assertEquals(1f, overflow.waterProgress, 0.001f)
        assertEquals(0f, overflow.remainingCalories, 0.001f)
        assertEquals(2400f, overflow.netCalories, 0.001f)
    }

    @Test
    fun `food product type aliases and unknown fallback`() {
        assertEquals("Соусы и специи", FoodProductType.labelFor("sauses&spices"))
        assertEquals("Соусы и специи", FoodProductType.labelFor("sausesandspices"))
        assertEquals("Соусы и специи", FoodProductType.labelFor("SAUCES"))
        assertEquals("Прочее", FoodProductType.labelFor(null))
        assertEquals("Прочее", FoodProductType.labelFor("unknown_type"))
        assertTrue(FoodProductType.matchesFilter("milk", "dairy"))
        assertTrue(FoodProductType.matchesFilter("anything", ""))
        assertTrue(FoodProductType.matchesFilter("anything", null))
        assertFalse(FoodProductType.matchesFilter("fruits", "vegetables"))
    }

    @Test
    fun `user account initials handle all name shapes`() {
        assertEquals("ИП", UserAccount(displayName = "Иван Петров").initials)
        assertEquals("TE", UserAccount(displayName = "tester").initials)
        assertEquals("AB", UserAccount(displayName = "  ", email = "ab@example.com").initials)
        assertEquals("АК", UserAccount(displayName = "", email = "").initials)
    }

    @Test
    fun `step sensor calculations handle zero and custom weights`() {
        assertEquals(0f, StepSensorManager.calculateDistanceMeters(0), 0.001f)
        assertEquals(7620f, StepSensorManager.calculateDistanceMeters(10000), 0.1f)
        assertEquals(0, StepSensorManager.calculateActiveMinutes(0))
        assertEquals(95, StepSensorManager.calculateActiveMinutes(10000))
        assertEquals(0, StepSensorManager.calculateActiveMinutes(-500))
        assertEquals(0f, StepActivityStats.calculateCaloriesFromSteps(0, 80f), 0.001f)
        assertEquals(252f, StepActivityStats.calculateCaloriesFromSteps(5000, 84f), 0.5f)
    }

    @Test
    fun `workout set volume excludes warmup and incomplete sets`() {
        val warmup = LoggedSet(1, SetKind.WARMUP, 60f, 10, isCompleted = true)
        val pending = LoggedSet(2, SetKind.NORMAL, 100f, 5, isCompleted = false)
        val working = LoggedSet(3, SetKind.NORMAL, 100f, 6, isCompleted = true)
        val drop = LoggedSet(4, SetKind.DROP_SET, 80f, 8, isCompleted = true)

        assertEquals(0f, warmup.volume, 0.001f)
        assertEquals(0f, pending.volume, 0.001f)
        assertEquals(600f, working.volume, 0.001f)
        assertEquals(120f, working.oneRm, 0.01f)
        assertEquals(0f, LoggedSet(1, SetKind.NORMAL, 0f, 10, true).oneRm, 0.001f)
        assertEquals(0f, LoggedSet(1, SetKind.NORMAL, 100f, 0, true).oneRm, 0.001f)

        val ex = LoggedExercise(
            exerciseId = "bench",
            exerciseName = "Жим",
            muscleGroup = MuscleGroup.CHEST,
            sets = listOf(warmup, pending, working, drop)
        )
        assertEquals(1240f, ex.totalVolume, 0.01f)
        assertEquals(3, ex.completedSetsCount)
        assertEquals(100f, ex.maxWeight, 0.01f)
        assertEquals(120f, ex.bestOneRm, 0.01f)

        val session = WorkoutSession(
            id = 1,
            date = "2026-12-20",
            title = "Грудь",
            durationSeconds = 30,
            exercises = listOf(ex),
            caloriesBurned = 250f
        )
        assertEquals(1240f, session.totalVolume, 0.01f)
        assertEquals(3, session.totalCompletedSets)
        assertEquals(1, session.toLegacyWorkout().durationMinutes)
        assertEquals(WorkoutCategory.GYM, session.toLegacyWorkout().category)
    }

    @Test
    fun `weekly analytics returns zero compliance when empty or zero target`() {
        val empty = WeeklyAnalytics(
            days = emptyList(),
            averageCalories = 0f,
            averageProtein = 0f,
            averageFat = 0f,
            averageCarbs = 0f,
            averageWaterMl = 0,
            averageSteps = 0,
            totalBurnedCalories = 0f,
            targetCalories = 2000f,
            targetWaterMl = 2000,
            targetSteps = 10000
        )
        assertEquals(0, empty.calorieCompliancePercent)
        assertEquals(0, empty.hydrationCompliancePercent)

        val zeroTargets = empty.copy(
            days = listOf(DayStatsSummary("2026-12-20", "Вс", calories = 1500f, targetCalories = 0f, targetWaterMl = 0)),
            targetCalories = 0f,
            targetWaterMl = 0
        )
        assertEquals(0, zeroTargets.calorieCompliancePercent)
        assertEquals(0, zeroTargets.hydrationCompliancePercent)
        assertEquals(0f, zeroTargets.days.first().caloriePercent, 0.001f)
        assertEquals(0f, zeroTargets.days.first().hydrationPercent, 0.001f)
    }

    @Test
    fun `default food database search trims case and returns empty for unknown`() {
        assertEquals(DefaultFoodDatabase.items.size, DefaultFoodDatabase.search("   ").size)
        assertTrue(DefaultFoodDatabase.search("молоко").isNotEmpty())
        assertTrue(DefaultFoodDatabase.search("КУРИНОЕ").isNotEmpty())
        assertTrue(DefaultFoodDatabase.search("несуществующий_продукт_xyz").isEmpty())
    }

    @Test
    fun `smart insights covers relief maintenance and zero weight clamping`() {
        val relief = SmartInsightsEngine.generateInsights(
            profile = HealthProfileResponse(weight = 0f, targetGoal = 3, maxTargetCalories = 500f, targetWater = 0f),
            todayStats = DailyNutrientStats("2026-12-20", DailyGoals(), totalCalories = 0f, waterConsumedMl = 0),
            weeklyAnalytics = null,
            workoutsCount = 0
        )
        assertNotNull(relief.find { it.category == InsightCategory.CALORIES && it.id == "cal_relief" })
        assertNotNull(relief.find { it.category == InsightCategory.WATER && it.tag == "0% цели" })

        val maintenance = SmartInsightsEngine.generateInsights(
            profile = HealthProfileResponse(weight = 70f, targetGoal = 4, maxTargetCalories = 2200f, targetWater = 2.0f),
            todayStats = DailyNutrientStats("2026-12-20", DailyGoals(), totalCalories = 2200f, totalProtein = 130f, waterConsumedMl = 2100),
            weeklyAnalytics = null,
            workoutsCount = 0
        )
        assertNotNull(maintenance.find { it.id == "cal_maintenance" })
        assertTrue(maintenance.find { it.category == InsightCategory.WATER }!!.actionableTip.contains("выполнена"))
    }
}
