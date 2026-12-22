package com.example.data.api.tether

import android.content.Context
import com.example.data.db.AppDatabase
import com.example.data.db.CustomProductEntity
import com.example.data.db.DailyGoalsEntity
import com.example.data.db.DailyStepEntity
import com.example.data.db.FavoriteProductEntity
import com.example.data.db.LoggedFoodEntity
import com.example.data.db.WaterEntryEntity
import com.example.data.db.WaterLogEntity
import com.example.data.db.WeightEntryEntity
import com.example.data.health.StepSensorManager
import com.example.data.model.MealType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class TetherSyncManager(private val context: Context) {

    private val apiClient = TetherApiClient.getInstance(context)
    private val db = AppDatabase.getInstance(context)
    private val foodDao = db.foodDao()

    private fun isWaterOnlyEntry(entry: EntryResponse): Boolean {
        val isBeverage = entry.productType == "beverages"
        val isZeroCal = (entry.calories ?: 0f) <= 0.01f
        val hasWater = (entry.water ?: 0f) > 0f || entry.title.trim().equals("вода", ignoreCase = true)
        return isBeverage && isZeroCal && hasWater
    }

    suspend fun performFullSync(): Result<Int> = withContext(Dispatchers.IO) {
        val token = apiClient.token
        if (token.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Требуется авторизация"))
        }

        try {
            // 1. Push any unsynced local custom products first so server IDs exist
            val unsyncedProducts = foodDao.getUnsyncedCustomProducts()
            for (localProd in unsyncedProducts) {
                try {
                    val resp = apiClient.diaryApi.createUserProduct(
                        ProductCreate(
                            name = localProd.name,
                            description = localProd.desc.ifEmpty { null },
                            productType = localProd.productType.ifBlank { "other" },
                            calories = localProd.caloriesPer100g,
                            fats = localProd.fatPer100g,
                            proteins = localProd.proteinPer100g,
                            carbs = localProd.carbsPer100g
                        )
                    )
                    if (resp.isSuccessful && resp.body() != null) {
                        val serverProd = resp.body()!!
                        foodDao.insertCustomProduct(
                            localProd.copy(
                                serverProductId = serverProd.id,
                                isSynced = true
                            )
                        )
                    } else if (resp.code() == 409) {
                        val existingServer = apiClient.diaryApi.getUserProducts()
                            .body()?.firstOrNull { it.name == localProd.name }
                        if (existingServer != null) {
                            foodDao.insertCustomProduct(
                                localProd.copy(
                                    serverProductId = existingServer.id,
                                    isSynced = true
                                )
                            )
                        }
                    }
                } catch (_: Exception) {
                    // Retry on next sync
                }
            }

            // 2. Push unsynced local food entries once and mark each with serverEntryId
            val unsyncedFoods = foodDao.getUnsyncedLoggedFoods()
            for (localFood in unsyncedFoods) {
                try {
                    val grams = localFood.weightGrams.takeIf { it > 0f }
                    // Backend createentry multiplies macros by quantity_grams / 100 when grams != null
                    val factor = if (grams != null) 100f / grams else 1f
                    val resp = apiClient.diaryApi.createEntry(
                        date = localFood.date,
                        body = EntryCreate(
                            name = localFood.foodName,
                            title = localFood.foodName,
                            description = localFood.desc.ifEmpty { null },
                            quantityGrams = grams,
                            calories = (localFood.calories * factor).coerceAtLeast(0f),
                            fats = (localFood.fat * factor).coerceAtLeast(0f),
                            proteins = (localFood.protein * factor).coerceAtLeast(0f),
                            carbs = (localFood.carbs * factor).coerceAtLeast(0f),
                            productType = "other"
                        )
                    )
                    if (resp.isSuccessful && resp.body() != null) {
                        val created = resp.body()!!
                        foodDao.insertLoggedFood(
                            localFood.copy(
                                serverEntryId = created.id,
                                isSynced = true
                            )
                        )
                    }
                } catch (_: Exception) {
                    // Retry on next sync
                }
            }

            // 3. Push unsynced positive water deltas as beverage entries
            val localWaterLogs = foodDao.getAllWaterLogsList()
            for (w in localWaterLogs) {
                val deltaMl = w.amountMl - w.syncedAmountMl
                if (deltaMl > 0) {
                    try {
                        val resp = apiClient.diaryApi.createEntry(
                            date = w.date,
                            body = EntryCreate(
                                name = "Вода",
                                title = "Вода",
                                description = "Вода",
                                quantityGrams = deltaMl.toFloat(),
                                calories = 0f,
                                fats = 0f,
                                proteins = 0f,
                                carbs = 0f,
                                productType = "beverages"
                            )
                        )
                        if (resp.isSuccessful) {
                            foodDao.setWaterLog(w.copy(syncedAmountMl = w.amountMl))
                        }
                    } catch (_: Exception) {
                        // Retry on next sync
                    }
                }
            }

            // 3.5 Push daily steps and unsynced weight logs cleanly
            try {
                val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val sensorStepsToday = StepSensorManager(context).loadTodaySteps()
                val stepLogs = foodDao.getDailyStepsBetweenDates("2000-01-01", "2099-12-31").firstOrNull().orEmpty()
                val stepsByDate = stepLogs.associate { it.date to it.steps }.toMutableMap()
                if (sensorStepsToday > (stepsByDate[todayStr] ?: 0)) {
                    stepsByDate[todayStr] = sensorStepsToday
                }
                val unsyncedWeights = foodDao.getUnsyncedWeightLogs().associateBy { it.date }
                val allDates = (stepsByDate.keys + unsyncedWeights.keys).toSet()
                val sheetPayloads = allDates.mapNotNull { dt ->
                    val stepsVal = stepsByDate[dt]?.takeIf { it > 0 }
                    val weightVal = unsyncedWeights[dt]?.weightKg?.takeIf { it > 0f }
                    if (stepsVal != null || weightVal != null) {
                        SheetCreate(sheetDate = dt, weight = weightVal, steps = stepsVal)
                    } else null
                }
                if (sheetPayloads.isNotEmpty()) {
                    val pushResp = apiClient.diaryApi.syncUser(SyncDataRequest(sheets = sheetPayloads))
                    if (pushResp.isSuccessful) {
                        unsyncedWeights.values.forEach { w ->
                            foodDao.upsertWeightLog(w.copy(isSynced = true))
                        }
                    }
                }
            } catch (_: Exception) {
                // Retry on next sync
            }

            // 4. Pull latest server state and reconcile cleanly without duplicating
            val syncResponse = apiClient.diaryApi.getSync()
            var syncedCount = 0

            if (syncResponse.isSuccessful && syncResponse.body() != null) {
                val data = syncResponse.body()!!

                // Sync step goal if profile exists on server and local goal changed
                val currentGoals = foodDao.getDailyGoals().firstOrNull()
                if (data.health != null && currentGoals != null &&
                    currentGoals.stepGoal > 0 && currentGoals.stepGoal != data.health.targetSteps
                ) {
                    try {
                        apiClient.diaryApi.updateHealthProfile(
                            HealthProfileUpdate(targetSteps = currentGoals.stepGoal)
                        )
                    } catch (_: Exception) {
                    }
                }

                // Reconcile health profile -> local daily goals
                data.health?.let { hp ->
                    val updatedGoals = DailyGoalsEntity(
                        id = 1,
                        caloriesGoal = hp.minTargetCalories,
                        proteinGoalGrams = hp.targetProteins,
                        fatGoalGrams = hp.targetFats,
                        carbsGoalGrams = hp.targetCarbs,
                        fiberGoalGrams = 30f,
                        waterGoalMl = (hp.targetWater * 1000).roundToInt(),
                        stepGoal = if (hp.targetSteps > 0) hp.targetSteps else 10000
                    )
                    foodDao.setDailyGoals(updatedGoals)
                    syncedCount++
                }

                // Reconcile user products from server
                val serverUserProductIds = mutableSetOf<Int>()
                data.products.forEach { prod ->
                    serverUserProductIds.add(prod.id)
                    val existing = foodDao.getCustomProductByServerId(prod.id)
                        ?: foodDao.getUserProductByName(prod.name)
                    val entity = CustomProductEntity(
                        id = existing?.id ?: 0L,
                        name = prod.name,
                        desc = prod.description ?: "",
                        caloriesPer100g = prod.calories,
                        proteinPer100g = prod.proteins,
                        fatPer100g = prod.fats,
                        carbsPer100g = prod.carbs,
                        defaultServingGrams = existing?.defaultServingGrams ?: 100f,
                        isBaseCatalog = false,
                        productType = prod.productType.ifBlank { "other" },
                        serverProductId = prod.id,
                        isSynced = true
                    )
                    foodDao.insertCustomProduct(entity)
                    syncedCount++
                }

                // Remove synced user products deleted on server
                foodDao.getSyncedUserProducts().forEach { local ->
                    if (local.serverProductId != null && local.serverProductId !in serverUserProductIds) {
                        foodDao.deleteCustomProductById(local.id)
                    }
                }

                // Sync base catalog products from server (marked isBaseCatalog = true, never re-uploaded)
                try {
                    val baseProdsResp = apiClient.diaryApi.getBaseProducts()
                    if (baseProdsResp.isSuccessful && baseProdsResp.body() != null) {
                        baseProdsResp.body()!!.forEach { baseProd ->
                            val entity = CustomProductEntity(
                                id = 100000L + baseProd.id.toLong(),
                                name = baseProd.name,
                                desc = baseProd.description ?: "",
                                caloriesPer100g = baseProd.calories,
                                proteinPer100g = baseProd.proteins,
                                fatPer100g = baseProd.fats,
                                carbsPer100g = baseProd.carbs,
                                defaultServingGrams = 100f,
                                isBaseCatalog = true,
                                productType = baseProd.productType.ifBlank { "other" },
                                serverProductId = baseProd.id,
                                isSynced = true
                            )
                            foodDao.insertCustomProduct(entity)
                            syncedCount++
                        }
                    }
                } catch (_: Exception) {
                    // Ignore base products sync network error
                }

                // Sync favorites from server
                data.favorites.forEach { fav ->
                    val localFavId = when {
                        fav.userProductId != null ->
                            foodDao.getCustomProductByServerId(fav.userProductId)?.id?.toString()
                        fav.baseProductId != null ->
                            (100000L + fav.baseProductId.toLong()).toString()
                        else -> null
                    }
                    if (!localFavId.isNullOrBlank()) {
                        foodDao.addFavoriteProduct(FavoriteProductEntity(localFavId))
                    }
                }

                // Reconcile sheets and entries from server
                val serverEntryIds = mutableSetOf<Int>()
                data.sheets.forEach { sheet ->
                    val serverWaterMl = (sheet.totalWater * 1000).roundToInt()
                    val existingWater = foodDao.getWaterLogForDate(sheet.sheetDate).firstOrNull()
                    if (existingWater == null || existingWater.amountMl <= existingWater.syncedAmountMl) {
                        foodDao.setWaterLog(
                            WaterLogEntity(
                                date = sheet.sheetDate,
                                amountMl = serverWaterMl,
                                syncedAmountMl = serverWaterMl
                            )
                        )
                    }

                    if (sheet.steps > 0) {
                        val existingSteps = foodDao.getDailySteps(sheet.sheetDate).firstOrNull()?.steps ?: 0
                        if (sheet.steps > existingSteps) {
                            val weightKg = data.health?.weight?.takeIf { it > 0f } ?: 70f
                            foodDao.setDailySteps(
                                DailyStepEntity(
                                    date = sheet.sheetDate,
                                    steps = sheet.steps,
                                    caloriesBurned = StepSensorManager.calculateBurnedCalories(sheet.steps, weightKg),
                                    distanceMeters = StepSensorManager.calculateDistanceMeters(sheet.steps),
                                    activeMinutes = StepSensorManager.calculateActiveMinutes(sheet.steps),
                                    isFromHealthConnect = false,
                                    lastUpdated = System.currentTimeMillis()
                                )
                            )
                        }
                    }

                    if (sheet.weight != null && sheet.weight > 0f) {
                        foodDao.upsertWeightLog(
                            WeightEntryEntity(
                                date = sheet.sheetDate,
                                weightKg = sheet.weight,
                                timestamp = System.currentTimeMillis(),
                                isSynced = true
                            )
                        )
                    }

                    sheet.entries.forEach { entry ->
                        if (isWaterOnlyEntry(entry)) {
                            val ml = (entry.quantityGrams ?: 0f).roundToInt()
                            if (ml > 0 && foodDao.getWaterEntryByServerId(entry.id) == null) {
                                foodDao.insertWaterEntry(
                                    WaterEntryEntity(
                                        date = sheet.sheetDate,
                                        amountMl = ml,
                                        timestamp = parseCreatedAtMillis(entry.createdAt),
                                        serverEntryId = entry.id
                                    )
                                )
                            }
                            return@forEach
                        }
                        serverEntryIds.add(entry.id)

                        val existing = foodDao.getLoggedFoodByServerId(entry.id)
                        val inferredMeal = existing?.mealType ?: inferMealType(entry.createdAt).name
                        val foodEntity = LoggedFoodEntity(
                            id = existing?.id ?: 0L,
                            date = sheet.sheetDate,
                            mealType = inferredMeal,
                            foodName = entry.title,
                            desc = entry.description ?: "",
                            weightGrams = entry.quantityGrams ?: 100f,
                            calories = entry.calories ?: 0f,
                            protein = entry.proteins ?: 0f,
                            fat = entry.fats ?: 0f,
                            carbs = entry.carbs ?: 0f,
                            timestamp = existing?.timestamp ?: parseCreatedAtMillis(entry.createdAt),
                            serverEntryId = entry.id,
                            isSynced = true
                        )
                        foodDao.insertLoggedFood(foodEntity)
                        syncedCount++
                    }
                }

                // Remove locally synced food entries that were deleted on server
                foodDao.getSyncedLoggedFoods().forEach { local ->
                    if (local.serverEntryId != null && local.serverEntryId !in serverEntryIds) {
                        foodDao.deleteLoggedFoodById(local.id)
                    }
                }
            }

            Result.success(syncedCount.coerceAtLeast(1))
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    private fun parseCreatedAtMillis(raw: String?): Long {
        if (raw.isNullOrBlank()) return System.currentTimeMillis()
        val cleaned = raw.substringBefore('.').substringBefore('+').removeSuffix("Z")
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            fmt.parse(cleaned)?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    private fun inferMealType(rawCreatedAt: String?): MealType {
        val millis = parseCreatedAtMillis(rawCreatedAt)
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 11 -> MealType.BREAKFAST
            hour < 16 -> MealType.LUNCH
            else -> MealType.DINNER
        }
    }

    suspend fun deleteEntryOnServer(serverEntryId: Int) = withContext(Dispatchers.IO) {
        if (apiClient.token.isNullOrBlank()) return@withContext
        try {
            apiClient.diaryApi.deleteEntry(serverEntryId)
        } catch (_: Exception) {
        }
    }

    suspend fun updateEntryOnServer(
        serverEntryId: Int,
        title: String,
        weightGrams: Float,
        calories: Float,
        proteins: Float,
        fats: Float,
        carbs: Float
    ) = withContext(Dispatchers.IO) {
        if (apiClient.token.isNullOrBlank()) return@withContext
        try {
            apiClient.diaryApi.updateEntry(
                id = serverEntryId,
                body = EntryUpdate(
                    title = title,
                    quantityGrams = weightGrams,
                    calories = calories,
                    proteins = proteins,
                    fats = fats,
                    carbs = carbs
                )
            )
        } catch (_: Exception) {
        }
    }

    suspend fun updateProductOnServer(
        serverProductId: Int,
        name: String,
        desc: String?,
        productType: String,
        calories: Float,
        proteins: Float,
        fats: Float,
        carbs: Float
    ) = withContext(Dispatchers.IO) {
        if (apiClient.token.isNullOrBlank()) return@withContext
        try {
            apiClient.diaryApi.updateUserProduct(
                id = serverProductId,
                body = ProductUpdate(
                    name = name,
                    description = desc?.ifBlank { null },
                    productType = productType.ifBlank { "other" },
                    calories = calories,
                    proteins = proteins,
                    fats = fats,
                    carbs = carbs
                )
            )
        } catch (_: Exception) {
        }
    }

    suspend fun deleteProductOnServer(serverProductId: Int) = withContext(Dispatchers.IO) {
        if (apiClient.token.isNullOrBlank()) return@withContext
        try {
            apiClient.diaryApi.deleteUserProduct(serverProductId)
        } catch (_: Exception) {
        }
    }

    suspend fun saveWeightOnServer(date: String, weightKg: Float): Boolean = withContext(Dispatchers.IO) {
        if (apiClient.token.isNullOrBlank()) return@withContext false
        try {
            val patchResp = apiClient.diaryApi.updateSheet(date, SheetUpdate(weight = weightKg))
            if (patchResp.isSuccessful) return@withContext true
            val createResp = apiClient.diaryApi.createSheet(SheetCreate(sheetDate = date, weight = weightKg))
            createResp.isSuccessful
        } catch (_: Exception) {
            false
        }
    }

    suspend fun fetchServerAdvice(date: String?): List<RecommendationItemDto> = withContext(Dispatchers.IO) {
        if (apiClient.token.isNullOrBlank()) return@withContext emptyList()
        return@withContext try {
            val resp = apiClient.diaryApi.getAdvice(date)
            if (resp.isSuccessful) resp.body()?.recommendations.orEmpty() else emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchKbArticles(
        page: Int = 1,
        pageSize: Int = 10,
        category: String? = null,
        block: String? = null,
        query: String? = null
    ): Result<KbPaginatedResponseDto> = withContext(Dispatchers.IO) {
        try {
            val resp = apiClient.kbApi.getKbArticles(
                page = page,
                pageSize = pageSize,
                category = category?.ifBlank { null },
                block = block?.ifBlank { null },
                q = query?.trim()?.ifBlank { null }
            )
            if (resp.isSuccessful && resp.body() != null) {
                Result.success(resp.body()!!)
            } else {
                Result.failure(Exception("Ошибка загрузки базы знаний: HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Не удалось подключиться к базе знаний (${apiClient.kbBaseUrl})"))
        }
    }

    suspend fun fetchKbBlocks(category: String? = null): List<String> = withContext(Dispatchers.IO) {
        try {
            val resp = apiClient.kbApi.getKbBlocks(category = category?.ifBlank { null })
            if (resp.isSuccessful) resp.body().orEmpty() else emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun syncFavoriteOnServer(productId: String, isNowFavorite: Boolean) = withContext(Dispatchers.IO) {
        if (apiClient.token.isNullOrBlank()) return@withContext
        val numericId = productId.toLongOrNull() ?: return@withContext
        val product = foodDao.getCustomProductById(numericId) ?: return@withContext
        val serverId = product.serverProductId ?: return@withContext

        try {
            if (isNowFavorite) {
                val req = if (product.isBaseCatalog) {
                    FavoriteCreate(baseProductId = serverId)
                } else {
                    FavoriteCreate(userProductId = serverId)
                }
                apiClient.diaryApi.addFavorite(req)
            } else {
                val favList = apiClient.diaryApi.getFavorites().body().orEmpty()
                val match = favList.firstOrNull {
                    if (product.isBaseCatalog) it.baseProductId == serverId
                    else it.userProductId == serverId
                }
                if (match != null) {
                    apiClient.diaryApi.removeFavorite(match.id)
                }
            }
        } catch (_: Exception) {
        }
    }

    suspend fun uploadHealthProfile(
        gender: String,
        age: Int,
        weight: Float,
        heightMeters: Float,
        activityLevel: Int,
        targetGoal: Int,
        targetSteps: Int
    ): Result<HealthProfileResponse> = withContext(Dispatchers.IO) {
        try {
            val req = HealthProfileCreate(
                gender = gender,
                age = age,
                weight = weight,
                height = heightMeters,
                activityLevel = activityLevel,
                targetGoal = targetGoal,
                targetSteps = targetSteps
            )
            val res = apiClient.diaryApi.createHealthProfile(req)
            if (res.isSuccessful && res.body() != null) {
                val hp = res.body()!!
                foodDao.setDailyGoals(
                    DailyGoalsEntity(
                        id = 1,
                        caloriesGoal = hp.minTargetCalories,
                        proteinGoalGrams = hp.targetProteins,
                        fatGoalGrams = hp.targetFats,
                        carbsGoalGrams = hp.targetCarbs,
                        waterGoalMl = (hp.targetWater * 1000).roundToInt(),
                        stepGoal = if (hp.targetSteps > 0) hp.targetSteps else 10000
                    )
                )
                Result.success(hp)
            } else {
                Result.failure(Exception("Ошибка сохранения профиля: ${res.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
