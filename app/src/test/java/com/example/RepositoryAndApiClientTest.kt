package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.api.tether.SecureTokenStorage
import com.example.data.api.tether.TetherApiClient
import com.example.data.db.AppDatabase
import com.example.data.model.FoodProduct
import com.example.data.model.LoggedFood
import com.example.data.model.MealType
import com.example.data.repository.AccountRepository
import com.example.data.repository.NutritionRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RepositoryAndApiClientTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var nutritionRepo: NutritionRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        nutritionRepo = NutritionRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `api client normalizes urls derives kb port and stores token`() {
        val client = TetherApiClient(context)
        client.authBaseUrl = "http://localhost:8001"
        assertEquals("http://localhost:8001/", client.authBaseUrl)

        val prevDiary = client.diaryBaseUrl
        client.diaryBaseUrl = "http://192.168.1.5:8002"
        assertEquals("http://192.168.1.5:8002/", client.diaryBaseUrl)
        assertEquals("http://192.168.1.5:8003/", client.kbBaseUrl)

        client.diaryBaseUrl = "ftp://bad.host"
        assertTrue(client.diaryBaseUrl.startsWith("http://"))

        client.kbBaseUrl = "not-a-url"
        assertTrue(client.kbBaseUrl.startsWith("http://"))

        client.token = "jwt-sample-token"
        assertEquals("jwt-sample-token", client.token)
        client.token = null
        assertNull(client.token)

        client.diaryBaseUrl = prevDiary
    }

    @Test
    fun `secure token storage clears blank and rejects malformed cipher`() {
        val prefs = context.getSharedPreferences("sec_test_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().apply()

        SecureTokenStorage.writeToken(prefs, "tok", "abc123")
        assertEquals("abc123", SecureTokenStorage.readToken(prefs, "tok"))

        SecureTokenStorage.writeToken(prefs, "tok", "   ")
        assertNull(SecureTokenStorage.readToken(prefs, "tok"))

        prefs.edit().putString("tok", "enc_v1:AQ==").apply()
        assertNull(SecureTokenStorage.readToken(prefs, "tok"))

        prefs.edit().putString("tok", "enc_v1:not-valid-base64!!!").apply()
        assertNull(SecureTokenStorage.readToken(prefs, "tok"))
    }

    @Test
    fun `account repository validates login and register inputs`() = runBlocking {
        val repo = AccountRepository(context)
        assertTrue(repo.login("ab", "123456").isFailure)
        assertTrue(repo.login("validuser", "123").isFailure)
        assertTrue(repo.register("ab", "Password1", "a@b.com").isFailure)
        assertTrue(repo.register("alice", "Password1", "invalid-email").isFailure)
        assertTrue(repo.register("alice", "12345", "alice@example.com").isFailure)
    }

    @Test
    fun `account repository health norms handle extreme inputs and goals`() {
        val repo = AccountRepository(context)
        val lose = repo.calculateHealthNorms("m", 30, 80f, 1.80f, 2, targetGoal = 1)
        val gain = repo.calculateHealthNorms("m", 30, 80f, 1.80f, 2, targetGoal = 2)
        val relief = repo.calculateHealthNorms("f", 28, 60f, 1.65f, 3, targetGoal = 3)
        val maintain = repo.calculateHealthNorms("f", 28, 60f, 1.65f, 5, targetGoal = 4)

        assertTrue(lose.minTargetCalories < gain.minTargetCalories)
        assertEquals(10500, lose.targetSteps)
        assertEquals(7000, gain.targetSteps)
        assertEquals(11500, relief.targetSteps)
        assertEquals(15000, maintain.targetSteps)

        val tiny = repo.calculateHealthNorms("f", 80, 35f, 1.40f, 1, targetGoal = 1)
        assertTrue(tiny.targetCarbs >= 50f)
        assertTrue(tiny.targetSteps >= 4000)

        val customWater = repo.calculateHealthNorms("m", 25, 70f, 1.75f, 1, 4, targetSteps = 12345, targetWaterMl = 2750)
        assertEquals(12345, customWater.targetSteps)
        assertEquals(2.75f, customWater.targetWater, 0.01f)

        val backup = repo.getCloudBackupInfo(localFoodCount = 10, localProductsCount = 5, localWaterCount = 3)
        assertEquals(10, backup.totalFoodEntries)
        assertEquals(5, backup.totalCustomProducts)
        assertEquals(3, backup.totalWaterLogs)
        assertEquals(9.2f, backup.storageSizeKb, 0.05f)
    }

    @Test
    fun `nutrition repository logs updates deletes food and tracks totals`() = runBlocking {
        val id = nutritionRepo.logFood(
            LoggedFood(
                date = "2026-12-20",
                mealType = MealType.LUNCH,
                name = "Рис",
                weightGrams = 150f,
                calories = 200f,
                protein = 4f,
                fat = 1f,
                carbs = 44f
            )
        )
        val statsBefore = nutritionRepo.getDailyStats("2026-12-20").first()
        assertEquals(200f, statsBefore.totalCalories, 0.01f)
        assertEquals(1, statsBefore.mealBreakdown[MealType.LUNCH]?.size)

        nutritionRepo.updateLoggedFoodReturningServerId(
            statsBefore.allLoggedFoods.first().copy(weightGrams = 200f, calories = 266f)
        )
        val statsAfterEdit = nutritionRepo.getDailyStats("2026-12-20").first()
        assertEquals(266f, statsAfterEdit.totalCalories, 0.01f)

        nutritionRepo.deleteLoggedFood(id)
        val statsAfterDelete = nutritionRepo.getDailyStats("2026-12-20").first()
        assertEquals(0f, statsAfterDelete.totalCalories, 0.01f)
    }

    @Test
    fun `nutrition repository manages water deltas clamping and entry deletion`() = runBlocking {
        nutritionRepo.updateWater("2026-12-20", 300)
        nutritionRepo.updateWater("2026-12-20", 550)
        val entries = nutritionRepo.getWaterEntriesForDate("2026-12-20").first()
        assertEquals(2, entries.size)
        assertEquals(550, entries.sumOf { it.amountMl })

        nutritionRepo.updateWater("2026-12-20", -100)
        assertEquals(0, nutritionRepo.getDailyStats("2026-12-20").first().waterConsumedMl)

        nutritionRepo.updateWater("2026-12-20", 400)
        val entryId = nutritionRepo.getWaterEntriesForDate("2026-12-20").first().first().id
        nutritionRepo.deleteWaterEntryReturningServerId(entryId)
        assertEquals(0, nutritionRepo.getDailyStats("2026-12-20").first().waterConsumedMl)
    }

    @Test
    fun `nutrition repository escapes like wildcards and toggles favorites`() = runBlocking {
        val prodId = nutritionRepo.saveCustomProduct(
            FoodProduct(
                id = "",
                name = "Молоко 100%_test",
                caloriesPer100g = 60f,
                proteinPer100g = 3f,
                fatPer100g = 2.5f,
                carbsPer100g = 4.7f
            )
        )
        nutritionRepo.saveCustomProduct(
            FoodProduct(
                id = "",
                name = "Молоко 1000Xtest",
                caloriesPer100g = 60f,
                proteinPer100g = 3f,
                fatPer100g = 2.5f,
                carbsPer100g = 4.7f
            )
        )

        val wildcardMatches = nutritionRepo.searchProducts("100%_test")
        assertEquals(1, wildcardMatches.size)
        assertEquals("Молоко 100%_test", wildcardMatches.first().name)

        assertTrue(nutritionRepo.toggleFavorite(prodId.toString()))
        assertFalse(nutritionRepo.toggleFavorite(prodId.toString()))

        nutritionRepo.saveWeightEntry("2026-12-20", 72.5f, isSynced = false)
        nutritionRepo.saveWeightEntry("2026-12-20", 72.2f, isSynced = true)
        val weights = nutritionRepo.getAllWeightEntries().first()
        assertEquals(1, weights.size)
        assertEquals(72.2f, weights.first().weightKg, 0.01f)
        assertTrue(weights.first().isSynced)

        val weekly = nutritionRepo.getWeeklyAnalytics("2026-12-20").first()
        assertEquals(7, weekly.days.size)
        assertEquals("2026-12-14", weekly.days.first().date)
        assertEquals("2026-12-20", weekly.days.last().date)
    }
}
