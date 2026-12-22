package com.example

import com.example.data.api.tether.EntryCreate
import com.example.data.api.tether.EntryResponse
import com.example.data.api.tether.EntryUpdate
import com.example.data.api.tether.FavoriteCreate
import com.example.data.api.tether.FavoriteResponse
import com.example.data.api.tether.HealthProfileCreate
import com.example.data.api.tether.HealthProfileResponse
import com.example.data.api.tether.HealthProfileUpdate
import com.example.data.api.tether.KbArticleDto
import com.example.data.api.tether.KbPaginatedResponseDto
import com.example.data.api.tether.LoginRequest
import com.example.data.api.tether.MessageResponse
import com.example.data.api.tether.ProductCreate
import com.example.data.api.tether.ProductResponse
import com.example.data.api.tether.ProductUpdate
import com.example.data.api.tether.RecommendationItemDto
import com.example.data.api.tether.RecommendationsResponseDto
import com.example.data.api.tether.RegisterRequest
import com.example.data.api.tether.SheetCreate
import com.example.data.api.tether.SheetResponse
import com.example.data.api.tether.SheetUpdate
import com.example.data.api.tether.SyncDataRequest
import com.example.data.api.tether.SyncResponse
import com.example.data.api.tether.SyncStatusResponse
import com.example.data.api.tether.TokenResponse
import com.example.data.api.tether.UserResponse
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TetherDtosMoshiTest {

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    @Test
    fun `auth dto serialization and deserialization`() {
        val loginReq = LoginRequest(login = "tester", password = "secret")
        val loginJson = moshi.adapter(LoginRequest::class.java).toJson(loginReq)
        assertEquals(loginReq, moshi.adapter(LoginRequest::class.java).fromJson(loginJson))

        val regReq = RegisterRequest(login = "alice", password = "Password1", email = "a@b.c")
        val regJson = moshi.adapter(RegisterRequest::class.java).toJson(regReq)
        assertEquals(regReq, moshi.adapter(RegisterRequest::class.java).fromJson(regJson))

        val token = moshi.adapter(TokenResponse::class.java)
            .fromJson("""{"access_token":"jwt.abc.xyz"}""")!!
        assertEquals("jwt.abc.xyz", token.accessToken)
        assertEquals("bearer", token.tokenType)

        val user = moshi.adapter(UserResponse::class.java)
            .fromJson("""{"id":7,"login":"tester","email":"t@example.com"}""")!!
        assertEquals(7, user.id)
        assertEquals("tester", user.login)
        assertEquals("t@example.com", user.email)

        val msg = moshi.adapter(MessageResponse::class.java)
            .fromJson("""{"message":"Logged out"}""")!!
        assertEquals("Logged out", msg.message)
    }

    @Test
    fun `health profile dto parses snake_case and defaults`() {
        val emptyDefaults = moshi.adapter(HealthProfileResponse::class.java).fromJson("{}")!!
        assertEquals(1, emptyDefaults.id)
        assertEquals("m", emptyDefaults.gender)
        assertEquals(2000f, emptyDefaults.minTargetCalories, 0.01f)
        assertEquals(2.0f, emptyDefaults.targetWater, 0.01f)

        val json = """
            {
              "id": 9,
              "gender": "f",
              "age": 28,
              "weight": 62.5,
              "height": 1.68,
              "activity_level": 3,
              "target_goal": 1,
              "target_steps": 11000,
              "min_target_calories": 1650,
              "max_target_calories": 1850,
              "target_proteins": 112.5,
              "target_fats": 50,
              "target_carbs": 190,
              "target_water": 2.1
            }
        """.trimIndent()
        val parsed = moshi.adapter(HealthProfileResponse::class.java).fromJson(json)!!
        assertEquals("f", parsed.gender)
        assertEquals(28, parsed.age)
        assertEquals(62.5f, parsed.weight, 0.01f)
        assertEquals(1.68f, parsed.height, 0.01f)
        assertEquals(3, parsed.activityLevel)
        assertEquals(1, parsed.targetGoal)
        assertEquals(11000, parsed.targetSteps)
        assertEquals(1650f, parsed.minTargetCalories, 0.01f)
        assertEquals(1850f, parsed.maxTargetCalories, 0.01f)

        val create = HealthProfileCreate(gender = "f", age = 30, weight = 60f, height = 1.65f)
        val createJson = moshi.adapter(HealthProfileCreate::class.java).toJson(create)
        assertTrue(createJson.contains(""""activity_level":2"""))
        assertTrue(createJson.contains(""""target_goal":4"""))

        val update = HealthProfileUpdate(weight = 61f, targetSteps = 9000)
        val updateJson = moshi.adapter(HealthProfileUpdate::class.java).toJson(update)
        val updateParsed = moshi.adapter(HealthProfileUpdate::class.java).fromJson(updateJson)!!
        assertEquals(61f, updateParsed.weight!!, 0.01f)
        assertEquals(9000, updateParsed.targetSteps)
        assertNull(updateParsed.gender)
    }

    @Test
    fun `product and favorite dto handle optional null fields`() {
        val prodJson = """
            {"id":12,"name":"Творог","description":null,"product_type":"dairy","calories":121,"fats":5,"proteins":17,"carbs":2}
        """.trimIndent()
        val prod = moshi.adapter(ProductResponse::class.java).fromJson(prodJson)!!
        assertEquals(12, prod.id)
        assertNull(prod.description)
        assertEquals("dairy", prod.productType)

        val prodCreate = ProductCreate(
            name = "Гречка",
            productType = "grains",
            calories = 313f,
            fats = 3.3f,
            proteins = 12.6f,
            carbs = 62.1f
        )
        val prodCreateRoundTrip = moshi.adapter(ProductCreate::class.java)
            .fromJson(moshi.adapter(ProductCreate::class.java).toJson(prodCreate))
        assertEquals(prodCreate, prodCreateRoundTrip)

        val prodUpdate = ProductUpdate(name = "Гречка ядрица", calories = 315f)
        val prodUpdateParsed = moshi.adapter(ProductUpdate::class.java)
            .fromJson(moshi.adapter(ProductUpdate::class.java).toJson(prodUpdate))!!
        assertEquals("Гречка ядрица", prodUpdateParsed.name)
        assertEquals(315f, prodUpdateParsed.calories!!, 0.01f)
        assertNull(prodUpdateParsed.fats)

        val favCreate = FavoriteCreate(baseProductId = 5)
        val favCreateJson = moshi.adapter(FavoriteCreate::class.java).toJson(favCreate)
        assertTrue(favCreateJson.contains(""""base_product_id":5"""))

        val favResp = moshi.adapter(FavoriteResponse::class.java)
            .fromJson("""{"id":3,"user_product_id":12}""")!!
        assertNull(favResp.baseProductId)
        assertEquals(12, favResp.userProductId)
    }

    @Test
    fun `sheet entry and sync dto round-trip nested structures`() {
        val syncJson = """
            {
              "health": {"id":1,"weight":73.5,"target_water":2.4},
              "products": [{"id":2,"name":"Орехи","calories":650,"fats":60,"proteins":15,"carbs":12}],
              "favorites": [{"id":1,"base_product_id":4}],
              "sheets": [{
                "id": 10,
                "user_id": 1,
                "sheet_date": "2026-12-20",
                "weight": 73.5,
                "steps": 8450,
                "total_calories": 1450,
                "total_fats": 45,
                "total_proteins": 95,
                "total_carbs": 160,
                "total_water": 1.5,
                "entries": [{
                  "id": 101,
                  "sheet_id": 10,
                  "title": "Яблоко",
                  "quantity_grams": 180,
                  "calories": 93.6,
                  "fats": 0.3,
                  "proteins": 0.5,
                  "carbs": 24.8,
                  "water": null,
                  "created_at": "2026-12-20T08:30:00Z"
                }]
              }]
            }
        """.trimIndent()

        val sync = moshi.adapter(SyncResponse::class.java).fromJson(syncJson)!!
        assertEquals(73.5f, sync.health!!.weight, 0.01f)
        assertEquals(1, sync.products.size)
        assertEquals(1, sync.favorites.size)
        assertEquals(1, sync.sheets.size)
        val sheet = sync.sheets.first()
        assertEquals(8450, sheet.steps)
        assertEquals(1.5f, sheet.totalWater, 0.01f)
        assertEquals("Яблоко", sheet.entries.first().title)
        assertNull(sheet.entries.first().water)

        val emptySync = moshi.adapter(SyncResponse::class.java).fromJson("{}")!!
        assertNull(emptySync.health)
        assertTrue(emptySync.products.isEmpty())
        assertTrue(emptySync.sheets.isEmpty())

        val req = SyncDataRequest(
            sheets = listOf(SheetCreate(sheetDate = "2026-12-20", weight = 73.5f, steps = 8450)),
            entries = listOf(EntryCreate(title = "Вода", quantityGrams = 250f, productType = "beverages"))
        )
        val reqJson = moshi.adapter(SyncDataRequest::class.java).toJson(req)
        val reqBack = moshi.adapter(SyncDataRequest::class.java).fromJson(reqJson)!!
        assertEquals("2026-12-20", reqBack.sheets!!.first().sheetDate)
        assertEquals(250f, reqBack.entries!!.first().quantityGrams!!, 0.01f)

        val sheetPatch = SheetUpdate(weight = 73.0f, steps = 9000)
        assertEquals(sheetPatch, moshi.adapter(SheetUpdate::class.java).fromJson(moshi.adapter(SheetUpdate::class.java).toJson(sheetPatch)))

        val entryPatch = EntryUpdate(title = "Банан", quantityGrams = 120f)
        assertEquals("Банан", moshi.adapter(EntryUpdate::class.java).fromJson(moshi.adapter(EntryUpdate::class.java).toJson(entryPatch))!!.title)

        val status = moshi.adapter(SyncStatusResponse::class.java).fromJson("""{"status":"ok"}""")!!
        assertEquals("ok", status.status)
    }

    @Test
    fun `advice and kb dto parse paginated responses and defaults`() {
        val adviceJson = """
            {
              "date": "2026-12-20",
              "recommendations": [{
                "category": "water",
                "title": "Добавьте воды",
                "short_summary": "Выпито 40% нормы",
                "detailed_explanation": "Выпейте стакан воды.",
                "tag": "Вода"
              }]
            }
        """.trimIndent()
        val advice = moshi.adapter(RecommendationsResponseDto::class.java).fromJson(adviceJson)!!
        assertEquals("2026-12-20", advice.date)
        assertEquals("medium", advice.recommendations.first().priority)

        val kbJson = """
            {
              "items": [{
                "id": 5,
                "question": "Сколько пить воды?",
                "answer": "Около 30-35 мл/кг.",
                "category": "nutrition",
                "block": null,
                "tags": "вода"
              }],
              "total": 113,
              "page": 1,
              "page_size": 10,
              "total_pages": 12,
              "has_next": true,
              "has_prev": false
            }
        """.trimIndent()
        val kb = moshi.adapter(KbPaginatedResponseDto::class.java).fromJson(kbJson)!!
        assertEquals(113, kb.total)
        assertEquals(12, kb.totalPages)
        assertTrue(kb.hasNext)
        assertFalse(kb.hasPrev)
        assertNull(kb.items.first().block)

        val emptyKb = moshi.adapter(KbPaginatedResponseDto::class.java).fromJson("{}")!!
        assertTrue(emptyKb.items.isEmpty())
        assertEquals(1, emptyKb.page)
    }

    @Test(expected = JsonDataException::class)
    fun `missing required field throws JsonDataException`() {
        moshi.adapter(UserResponse::class.java).fromJson("""{"id":1}""")
    }

    @Test
    fun `entry response handles missing optional macros as null`() {
        val parsed = moshi.adapter(EntryResponse::class.java)
            .fromJson("""{"id":1,"sheet_id":2,"title":"Кофе"}""")!!
        assertEquals("Кофе", parsed.title)
        assertNull(parsed.calories)
        assertNull(parsed.quantityGrams)
        assertNull(parsed.productType)
    }

    @Test
    fun `kb article and recommendation serialize back consistently`() {
        val article = KbArticleDto(id = 1, question = "Q", answer = "A", category = "c", block = "b")
        val artBack = moshi.adapter(KbArticleDto::class.java).fromJson(moshi.adapter(KbArticleDto::class.java).toJson(article))
        assertEquals(article, artBack)

        val rec = RecommendationItemDto(
            category = "protein",
            title = "T",
            shortSummary = "S",
            detailedExplanation = "D",
            tag = "tag",
            priority = "high"
        )
        val recBack = moshi.adapter(RecommendationItemDto::class.java).fromJson(moshi.adapter(RecommendationItemDto::class.java).toJson(rec))
        assertEquals(rec, recBack)
    }
}
