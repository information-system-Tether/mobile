package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.example.data.api.tether.HealthProfileResponse
import com.example.data.api.tether.KbArticleDto
import com.example.data.model.DailyGoals
import com.example.data.model.DailyNutrientStats
import com.example.data.model.DayStatsSummary
import com.example.data.model.FoodProductType
import com.example.data.model.UserAccount
import com.example.data.model.WaterDrinkEntry
import com.example.data.model.WeeklyAnalytics
import com.example.data.model.WeightEntry
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KnowledgeBaseScreen
import com.example.ui.screens.MainScreen
import com.example.ui.screens.WaterScreen
import com.example.ui.screens.WeightScreen
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class WebParityFeaturesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun saveScreenshot(name: String) {
        composeTestRule.onRoot().captureRoboImage(
            filePath = "build/test-screenshots/$name"
        )
    }

    @Test
    fun `food product types map backend enums and labels accurately`() {
        assertEquals("Соусы и специи", FoodProductType.labelFor("sauces&spices"))
        assertEquals("Сладости", FoodProductType.labelFor("sweets&candies"))
        assertEquals("Молочные продукты", FoodProductType.labelFor("milk"))
        assertTrue(FoodProductType.matchesFilter("dairy", "dairy"))
        assertTrue(FoodProductType.matchesFilter("sauces&spices", "sauces"))
        assertEquals(16, FoodProductType.entries.size)
    }

    @Test
    fun `home screen renders web palette and metrics cleanly`() {
        val sampleDays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").mapIndexed { i, d ->
            DayStatsSummary(
                date = "2026-12-0${i + 1}",
                dayOfWeek = d,
                calories = if (i == 3) 1850f else 1300f,
                targetCalories = 2000f,
                waterMl = 1600,
                targetWaterMl = 2400,
                steps = 8450,
                targetSteps = 10000
            )
        }
        composeTestRule.setContent {
            MyApplicationTheme {
                HomeScreen(
                    account = UserAccount(displayName = "tester", email = "tester@tether.app", isLoggedIn = true),
                    healthProfile = HealthProfileResponse(weight = 73.0f),
                    dailyStats = DailyNutrientStats(
                        date = "2026-12-14",
                        goals = DailyGoals(caloriesGoal = 2000f, waterGoalMl = 2400, stepGoal = 10000),
                        totalCalories = 1420f,
                        totalProtein = 96f,
                        totalFat = 44f,
                        totalCarbs = 152f,
                        waterConsumedMl = 1250,
                        stepsCount = 8450,
                        stepsBurnedCalories = 355f
                    ),
                    weeklyAnalytics = WeeklyAnalytics(
                        days = sampleDays,
                        averageCalories = 1480f,
                        averageProtein = 92f,
                        averageFat = 46f,
                        averageCarbs = 158f,
                        averageWaterMl = 1600,
                        averageSteps = 8450,
                        totalBurnedCalories = 2100f,
                        targetCalories = 2000f,
                        targetWaterMl = 2400,
                        targetSteps = 10000
                    ),
                    weightEntries = listOf(
                        WeightEntry(date = "2026-12-01", weightKg = 74.2f),
                        WeightEntry(date = "2026-12-14", weightKg = 73.0f)
                    ),
                    workouts = emptyList(),
                    workoutSessions = emptyList(),
                    onUpdateSteps = {},
                    onNavigateSection = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Привет, tester!").assertIsDisplayed()
        composeTestRule.onNodeWithText("Баланс недели").assertIsDisplayed()
        saveScreenshot("mob_home.png")
    }

    @Test
    fun `water screen renders presets rhythm chart and history`() {
        val now = System.currentTimeMillis()
        composeTestRule.setContent {
            MyApplicationTheme {
                WaterScreen(
                    consumedMl = 850,
                    goalMl = 2400,
                    entries = listOf(
                        WaterDrinkEntry(id = 1L, date = "2026-12-14", amountMl = 250, timestamp = now - 7200_000L),
                        WaterDrinkEntry(id = 2L, date = "2026-12-14", amountMl = 600, timestamp = now - 1800_000L)
                    ),
                    onAddWater = {},
                    onDeleteEntry = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Ритм потребления воды").assertIsDisplayed()
        composeTestRule.onNodeWithText("История за сегодня").assertIsDisplayed()
        composeTestRule.onNodeWithText("2 записи").assertIsDisplayed()
        saveScreenshot("mob_water.png")
    }

    @Test
    fun `weight screen renders dynamics chart and history`() {
        composeTestRule.setContent {
            MyApplicationTheme {
                WeightScreen(
                    healthProfile = HealthProfileResponse(weight = 73.0f),
                    weightEntries = listOf(
                        WeightEntry(date = "2026-12-01", weightKg = 74.5f, isSynced = true),
                        WeightEntry(date = "2026-12-07", weightKg = 73.8f, isSynced = true),
                        WeightEntry(date = "2026-12-14", weightKg = 73.0f, isSynced = true)
                    ),
                    selectedDate = "2026-12-14",
                    onSaveWeight = { _, _ -> }
                )
            }
        }
        composeTestRule.onNodeWithText("Динамика веса").assertIsDisplayed()
        composeTestRule.onNodeWithText("История взвешиваний (3)").assertIsDisplayed()
        saveScreenshot("mob_weight.png")
    }

    @Test
    fun `knowledge base screen renders articles and expands answers`() {
        val sampleArticle = KbArticleDto(
            id = 1,
            question = "Как рассчитать суточную норму белка?",
            answer = "Ориентируйтесь на 1.6–2.2 г белка на килограмм массы тела при регулярных силовых тренировках.",
            category = "nutrients",
            block = "Макронутриенты",
            tags = "белок,норма,мышцы"
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                KnowledgeBaseScreen(
                    articles = listOf(sampleArticle),
                    blocks = listOf("Макронутриенты"),
                    selectedCategory = "",
                    selectedBlock = "",
                    searchQuery = "",
                    currentPage = 1,
                    totalPages = 12,
                    totalCount = 113,
                    isLoading = false,
                    errorMessage = null,
                    onQueryChange = {},
                    onSelectCategory = {},
                    onSelectBlock = {},
                    onPageChange = {},
                    onRetry = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Найдено статей: 113").assertIsDisplayed()
        composeTestRule.onNodeWithText("Как рассчитать суточную норму белка?").performClick()
        saveScreenshot("mob_kb.png")
    }

    @Test
    fun `main screen opens left navigation drawer with all sections`() {
        composeTestRule.setContent {
            MyApplicationTheme {
                MainScreen()
            }
        }
        composeTestRule.onNodeWithContentDescription("Открыть меню").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("База знаний")[0].assertIsDisplayed()
        composeTestRule.onNodeWithText("Профиль и синхронизация").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Вес")[0].assertIsDisplayed()
        saveScreenshot("mob_drawer.png")
        composeTestRule.onNodeWithContentDescription("Скрыть меню").performClick()
        composeTestRule.waitForIdle()
    }
}
