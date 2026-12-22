package com.example.data.api.tether

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class TetherApiClient(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("tether_network_prefs", Context.MODE_PRIVATE)

    var token: String?
        get() = SecureTokenStorage.readToken(prefs, KEY_AUTH_TOKEN)
        set(value) {
            SecureTokenStorage.writeToken(prefs, KEY_AUTH_TOKEN, value)
            rebuildClients()
        }

    private fun normalizeHttpUrl(value: String, fallback: String): String {
        val trimmed = value.trim()
        val parsed = trimmed.toHttpUrlOrNull()
        val valid = if (parsed != null && (parsed.scheme == "http" || parsed.scheme == "https")) {
            trimmed
        } else {
            fallback
        }
        return if (valid.endsWith("/")) valid else "$valid/"
    }

    var authBaseUrl: String
        get() = prefs.getString(KEY_AUTH_URL, runtimeAuthUrl) ?: runtimeAuthUrl
        set(value) {
            prefs.edit().putString(KEY_AUTH_URL, normalizeHttpUrl(value, runtimeAuthUrl)).apply()
            rebuildClients()
        }

    var diaryBaseUrl: String
        get() = prefs.getString(KEY_DIARY_URL, runtimeDiaryUrl) ?: runtimeDiaryUrl
        set(value) {
            prefs.edit().putString(KEY_DIARY_URL, normalizeHttpUrl(value, runtimeDiaryUrl)).apply()
            rebuildClients()
        }

    var kbBaseUrl: String
        get() {
            val stored = prefs.getString(KEY_KB_URL, null)
            if (!stored.isNullOrBlank()) return stored
            val diary = diaryBaseUrl
            return if (diary.contains(":8002")) diary.replace(":8002", ":8003") else runtimeKbUrl
        }
        set(value) {
            prefs.edit().putString(KEY_KB_URL, normalizeHttpUrl(value, runtimeKbUrl)).apply()
            rebuildClients()
        }

    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val currentToken = token
        val builder = original.newBuilder()
        if (!currentToken.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $currentToken")
        }
        chain.proceed(builder.build())
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        redactHeader("Authorization")
        redactHeader("X-Admin-Key")
    }

    private fun createOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private var okHttpClient = createOkHttpClient()

    private var _authApi: TetherAuthApi = buildAuthApi()
    val authApi: TetherAuthApi get() = _authApi

    private var _diaryApi: TetherDiaryApi = buildDiaryApi()
    val diaryApi: TetherDiaryApi get() = _diaryApi

    private var _kbApi: TetherKbApi = buildKbApi()
    val kbApi: TetherKbApi get() = _kbApi

    private fun buildAuthApi(): TetherAuthApi {
        return Retrofit.Builder()
            .baseUrl(authBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TetherAuthApi::class.java)
    }

    private fun buildDiaryApi(): TetherDiaryApi {
        return Retrofit.Builder()
            .baseUrl(diaryBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TetherDiaryApi::class.java)
    }

    private fun buildKbApi(): TetherKbApi {
        return Retrofit.Builder()
            .baseUrl(kbBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TetherKbApi::class.java)
    }

    private fun rebuildClients() {
        okHttpClient = createOkHttpClient()
        _authApi = buildAuthApi()
        _diaryApi = buildDiaryApi()
        _kbApi = buildKbApi()
    }

    companion object {
        const val DEFAULT_AUTH_URL = "http://10.0.2.2:8001/"
        const val DEFAULT_DIARY_URL = "http://10.0.2.2:8002/"
        const val DEFAULT_KB_URL = "http://10.0.2.2:8003/"

        private fun isEmulator(): Boolean {
            val f = android.os.Build.FINGERPRINT
            val m = android.os.Build.MODEL
            val p = android.os.Build.PRODUCT
            val b = android.os.Build.BRAND
            val d = android.os.Build.DEVICE
            return f.startsWith("generic") ||
                f.startsWith("unknown") ||
                m.contains("google_sdk") ||
                m.contains("Emulator") ||
                m.contains("Android SDK built for x86") ||
                android.os.Build.MANUFACTURER.contains("Genymotion") ||
                (b.startsWith("generic") && d.startsWith("generic")) ||
                p == "google_sdk" || p.contains("sdk_gphone")
        }

        private fun defaultHost(): String = if (isEmulator()) "10.0.2.2" else "127.0.0.1"
        private val runtimeAuthUrl: String get() = "http://${defaultHost()}:8001/"
        private val runtimeDiaryUrl: String get() = "http://${defaultHost()}:8002/"
        private val runtimeKbUrl: String get() = "http://${defaultHost()}:8003/"

        private const val KEY_AUTH_TOKEN = "key_auth_jwt_token"
        private const val KEY_AUTH_URL = "key_auth_base_url"
        private const val KEY_DIARY_URL = "key_diary_base_url"
        private const val KEY_KB_URL = "key_kb_base_url"

        @Volatile
        private var INSTANCE: TetherApiClient? = null

        fun getInstance(context: Context): TetherApiClient {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: TetherApiClient(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}

