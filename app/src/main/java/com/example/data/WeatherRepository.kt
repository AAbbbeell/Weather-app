package com.example.data

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class WeatherRepository(private val dao: WeatherDao) {

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val forecastAdapter = moshi.adapter(WeatherForecastResponse::class.java)

    fun getAllFavorites(): Flow<List<FavoriteLocation>> = dao.getAllFavorites()

    suspend fun saveFavorite(fav: FavoriteLocation): Long = withContext(Dispatchers.IO) {
        dao.insertFavorite(fav)
    }

    suspend fun removeFavorite(fav: FavoriteLocation) = withContext(Dispatchers.IO) {
        dao.deleteFavorite(fav)
    }

    suspend fun removeFavoriteById(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteFavoriteById(id)
    }

    fun getAllAlerts(): Flow<List<CustomAlertConfig>> = dao.getAllAlerts()

    suspend fun saveAlert(alert: CustomAlertConfig) = withContext(Dispatchers.IO) {
        dao.insertAlert(alert)
    }

    fun getAllActivities(): Flow<List<UserActivitySetting>> = dao.getAllActivities()

    suspend fun saveActivity(activity: UserActivitySetting) = withContext(Dispatchers.IO) {
        dao.insertActivity(activity)
    }

    suspend fun getCachedWeather(key: String): WeatherForecastResponse? = withContext(Dispatchers.IO) {
        try {
            val cached = dao.getCachedWeather(key) ?: return@withContext null
            forecastAdapter.fromJson(cached.weatherJson)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun fetchWeatherForecast(
        lat: Double,
        lon: Double,
        cacheKey: String,
        forceRefresh: Boolean = false
    ): WeatherForecastResponse = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            val cached = getCachedWeather(cacheKey)
            val lastFetched = dao.getCachedWeather(cacheKey)?.lastFetched ?: 0
            if (cached != null && (System.currentTimeMillis() - lastFetched) < 15 * 60 * 1000) { // 15 mins fresh cache
                return@withContext cached
            }
        }

        try {
            val response = RetrofitClients.weatherService.getForecast(lat, lon)
            val json = forecastAdapter.toJson(response)
            dao.insertCachedWeather(CachedWeather(locationKey = cacheKey, weatherJson = json))
            response
        } catch (e: Exception) {
            getCachedWeather(cacheKey) ?: throw e
        }
    }

    suspend fun searchCities(name: String): List<GeocodingResult> = withContext(Dispatchers.IO) {
        try {
            val response = RetrofitClients.geocodingService.searchCity(name)
            response.results ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun generateAIBriefing(weatherBrief: String, activeActivities: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "Please configure your GEMINI_API_KEY in the Secrets panel in AI Studio to unlock personalized AI outfit suggestions, custom event briefs, and farming recommendations!"
        }

        val prompt = """
            Return a friendly day-score (out of 100) and actionable weather summary briefing for the user based on today's weather:
            Weather snapshot: $weatherBrief
            Active user activities of concern: $activeActivities

            Format your response beautifully. The very FIRST line of the response text MUST be EXACTLY: "DAY SCORE: <number>/100" (replace <number> with your calculated dynamic outdoor rating score from 0-100, e.g., 85).
            The remainder must be a compact, encouraging briefing using emojis and section groupings for:
            1. Outfit Suggester: A tropical/temperate tailored outfit block ("Light jacket + umbrella" style).
            2. High-value activity guidelines (focused on running, farming, commuting, or outdoors based on the target list). Keep notes highly relevant, e.g., warnings about spraying for farming if windy, best exercise hours if sunny/rainy.
            Keep the briefing compact, structured in clean bullet points without markdown headers (use simple emojis and spacing).
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = "You are a witty, extremely helpful personal weather advisor. Keep your briefings compact, encouraging, and highly bulleted.")))
        )

        try {
            val response = RetrofitClients.geminiService.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "Unable to parse daily briefing."
        } catch (e: Exception) {
            "Daily briefing: Today is a moderate weather day. Ensure to prepare according to the forecast temperatures! (Check key or network settings. Error: ${e.message})"
        }
    }
}
