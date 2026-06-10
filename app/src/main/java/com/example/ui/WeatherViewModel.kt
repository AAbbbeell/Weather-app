package com.example.ui

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.location.Geocoder
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.*

data class WeatherUiState(
    val currentFavorite: FavoriteLocation? = null,
    val forecast: WeatherForecastResponse? = null,
    val favoritesList: List<FavoriteLocation> = emptyList(),
    val alertsConfig: List<CustomAlertConfig> = emptyList(),
    val activitiesConfig: List<UserActivitySetting> = emptyList(),
    val activeWarningsInForecast: List<String> = emptyList(),
    val aiBriefingText: String = "",
    val aiBriefingLoading: Boolean = false,
    val movementPrompt: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val searchResults: List<GeocodingResult> = emptyList(),
    val targetNotificationSent: Boolean = false,
    val themePackIndex: Int = 0 // 0: Auto Reactive, 1: Sunny Gold, 2: Deep Indigo, 3: Fog Slate
)

class WeatherViewModel(private val repository: WeatherRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var lastFetchedLats: Double? = null
    private var lastFetchedLons: Double? = null

    init {
        viewModelScope.launch {
            // Prep setup tables
            initDefaultSettings()
            
            // Collect favorite lists
            repository.getAllFavorites().collect { favorites ->
                _uiState.update { it.copy(favoritesList = favorites) }
                // Select first favorite by default if currentFavorite is null
                if (uiState.value.currentFavorite == null && favorites.isNotEmpty()) {
                    selectLocation(favorites.find { it.isGpsLocation } ?: favorites[0])
                }
            }
        }

        viewModelScope.launch {
            repository.getAllAlerts().collect { alerts ->
                _uiState.update { it.copy(alertsConfig = alerts) }
                evaluateWarningsState()
            }
        }

        viewModelScope.launch {
            repository.getAllActivities().collect { activities ->
                _uiState.update { it.copy(activitiesConfig = activities) }
            }
        }
    }

    private suspend fun initDefaultSettings() {
        // Preheat user activity types
        repository.getAllActivities().first().let { current ->
            if (current.isEmpty()) {
                repository.saveActivity(UserActivitySetting("running", true, "Running & Jogging"))
                repository.saveActivity(UserActivitySetting("farming", true, "Agriculture & Spraying"))
                repository.saveActivity(UserActivitySetting("commuting", true, "Daily Commuting"))
                repository.saveActivity(UserActivitySetting("outdoor", true, "Outdoor Events"))
            }
        }

        // Preheat thresholds and briefings
        repository.getAllAlerts().first().let { current ->
            if (current.isEmpty()) {
                repository.saveAlert(CustomAlertConfig("rain", true, 1.0))
                repository.saveAlert(CustomAlertConfig("uv", true, 5.0))
                repository.saveAlert(CustomAlertConfig("temp_cold", true, 15.0))
                repository.saveAlert(CustomAlertConfig("briefing", true, 8.0, "08:00"))
            }
        }

        // Preheat standard locations
        repository.getAllFavorites().first().let { current ->
            if (current.isEmpty()) {
                repository.saveFavorite(FavoriteLocation(name = "Port Harcourt", latitude = 4.8156, longitude = 7.0498))
                repository.saveFavorite(FavoriteLocation(name = "London", latitude = 51.5074, longitude = -0.1278))
                repository.saveFavorite(FavoriteLocation(name = "New York", latitude = 40.7128, longitude = -74.0060))
            }
        }
    }

    fun selectLocation(location: FavoriteLocation, forceFresh: Boolean = false) {
        _uiState.update { it.copy(currentFavorite = location, isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val cacheKey = if (location.isGpsLocation) "GPS" else "${location.latitude},${location.longitude}"
                val forecast = repository.fetchWeatherForecast(
                    lat = location.latitude,
                    lon = location.longitude,
                    cacheKey = cacheKey,
                    forceRefresh = forceFresh
                )
                
                _uiState.update { it.copy(forecast = forecast, isLoading = false, movementPrompt = false) }
                
                // Track coordinates of last successfully loaded weather
                lastFetchedLats = location.latitude
                lastFetchedLons = location.longitude

                // Re-evaluate in-app dynamic alerts & briefings
                evaluateWarningsState()
                triggerAutoAIBriefing()
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Failed to load: ${e.message}") }
            }
        }
    }

    fun toggleActivity(key: String, isEnabled: Boolean) {
        viewModelScope.launch {
            val label = uiState.value.activitiesConfig.find { it.activityKey == key }?.label ?: key
            repository.saveActivity(UserActivitySetting(key, isEnabled, label))
            triggerAutoAIBriefing()
        }
    }

    fun toggleAlert(type: String, isEnabled: Boolean, targetValue: Double) {
        viewModelScope.launch {
            val existing = uiState.value.alertsConfig.find { it.alertType == type }
            repository.saveAlert(CustomAlertConfig(type, isEnabled, targetValue, existing?.notificationTime ?: "08:00"))
        }
    }

    fun setThemePack(index: Int) {
        _uiState.update { it.copy(themePackIndex = index) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        if (query.trim().length >= 2) {
            viewModelScope.launch {
                val results = repository.searchCities(query)
                _uiState.update { it.copy(searchResults = results) }
            }
        } else {
            _uiState.update { it.copy(searchResults = emptyList()) }
        }
    }

    fun clearSearch() {
        _uiState.update { it.copy(searchQuery = "", searchResults = emptyList()) }
    }

    fun addFavorite(name: String, lat: Double, lon: Double) {
        viewModelScope.launch {
            val fav = FavoriteLocation(name = name, latitude = lat, longitude = lon)
            repository.saveFavorite(fav)
            // Immediately view this newly favorited city
            selectLocation(fav)
            clearSearch()
        }
    }

    fun removeFavorite(fav: FavoriteLocation) {
        viewModelScope.launch {
            repository.removeFavorite(fav)
            if (uiState.value.currentFavorite?.id == fav.id) {
                _uiState.update { it.copy(currentFavorite = null) }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun requestLocationGpsUpdate(context: Context, onPermissionRequestNeeded: () -> Unit) {
        val fineLocationPermission = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        val coarseLocationPermission = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        if (!fineLocationPermission && !coarseLocationPermission) {
            onPermissionRequestNeeded()
            // Fallback immediately to default favorite city Port Harcourt so UI is never left in empty loading state
            if (uiState.value.favoritesList.isNotEmpty()) {
                val defaultLoc = uiState.value.favoritesList.firstOrNull() ?: FavoriteLocation(
                    name = "Port Harcourt",
                    latitude = 4.8156,
                    longitude = 7.0498
                )
                selectLocation(defaultLoc)
            }
            return
        }

        _uiState.update { it.copy(isLoading = true) }
        val locationClient = LocationServices.getFusedLocationProviderClient(context)
        locationClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null) {
                    val lat = location.latitude
                    val lon = location.longitude
                    
                    // Geocode city name fallback
                    val cityName = getCityNameFromCoordinates(context, lat, lon)
                    val gpsFav = FavoriteLocation(
                        id = 999999, // Static fixed ID for GPS representation
                        name = cityName,
                        latitude = lat,
                        longitude = lon,
                        isGpsLocation = true
                    )

                    // Store GPS location or update existing
                    viewModelScope.launch {
                        // Check if GPS favorite is already stored, delete it to ensure we refresh GPS item
                        val existingGps = uiState.value.favoritesList.find { it.isGpsLocation }
                        if (existingGps != null) {
                            repository.removeFavorite(existingGps)
                        }
                        repository.saveFavorite(gpsFav)
                        selectLocation(gpsFav, forceFresh = true)
                    }

                    // Check if user has moved significantly from previous fetched location
                    detectSignificantMovement(lat, lon)
                } else {
                    // Fallback to favorite city
                    _uiState.update { it.copy(isLoading = false, errorMessage = "GPS coordinates unavailable. Check device location toggles.") }
                    if (uiState.value.currentFavorite == null && uiState.value.favoritesList.isNotEmpty()) {
                        selectLocation(uiState.value.favoritesList[0])
                    }
                }
            }
            .addOnFailureListener {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Failed to fetch GPS location.") }
                if (uiState.value.currentFavorite == null && uiState.value.favoritesList.isNotEmpty()) {
                    selectLocation(uiState.value.favoritesList[0])
                }
            }
    }

    private fun detectSignificantMovement(newLat: Double, newLon: Double) {
        val lastLat = lastFetchedLats ?: return
        val lastLon = lastFetchedLons ?: return
        
        // Calculate Distance using simple Haversine Formula
        val r = 6371.0 // Earth radius in km
        val dLat = Math.toRadians(newLat - lastLat)
        val dLon = Math.toRadians(newLon - lastLon)
        val a = sin(dLat / 2).pow(2.0) + cos(Math.toRadians(lastLat)) * cos(Math.toRadians(newLat)) * sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        val distanceKm = r * c

        // If user moved significantly (greater than 10 km) and current isn't equal, show prompt
        if (distanceKm > 10.0) {
            _uiState.update { it.copy(movementPrompt = true) }
        }
    }

    fun dismissSearch() {
        clearSearch()
    }

    private fun getCityNameFromCoordinates(context: Context, lat: Double, lon: Double): String {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val list = geocoder.getFromLocation(lat, lon, 1)
            if (!list.isNullOrEmpty()) {
                val address = list[0]
                address.locality ?: address.subAdminArea ?: address.adminArea ?: "Current Location"
            } else {
                "📍 Current Location"
            }
        } catch (e: Exception) {
            "📍 Current Location"
        }
    }

    fun dismissMovementPrompt() {
        _uiState.update { it.copy(movementPrompt = false) }
    }

    private fun evaluateWarningsState() {
        val forecast = uiState.value.forecast ?: return
        val current = forecast.current ?: return
        val configs = uiState.value.alertsConfig
        val warnings = mutableListOf<String>()

        configs.forEach { config ->
            if (config.isEnabled) {
                when (config.alertType) {
                    "rain" -> {
                        // Check if precipitation probability falls above alert target value
                        val hoursWithRain = forecast.hourly?.precipitationProbability?.take(12)?.count { it >= config.targetValue } ?: 0
                        if (hoursWithRain > 0) {
                            warnings.add("Rain Alert: Rain probability is above ${config.targetValue.toInt()}% over the next 12 hours!")
                        }
                    }
                    "uv" -> {
                        if (current.uvIndex >= config.targetValue) {
                            warnings.add("Dangerous UV Warn: Burn risk index is high (${current.uvIndex} >= ${config.targetValue})!")
                        }
                    }
                    "temp_cold" -> {
                        if (current.temperature < config.targetValue) {
                            warnings.add("Cold Alert: temperature has dipped to ${current.temperature}°C, falling below the ${config.targetValue}°C target threshold!")
                        }
                    }
                }
            }
        }

        _uiState.update { it.copy(activeWarningsInForecast = warnings) }
    }

    fun triggerAutoAIBriefing() {
        val forecast = uiState.value.forecast ?: return
        val current = forecast.current ?: return
        val city = uiState.value.currentFavorite?.name ?: "Unknown area"
        
        val activeActs = uiState.value.activitiesConfig
            .filter { it.isEnabled }
            .joinToString(", ") { it.label }

        val weatherBrief = """
            City: $city,
            Current Temp: ${current.temperature}°C,
            Humidity: ${current.humidity}%,
            Feels like: ${current.apparentTemperature}°C,
            Precipitation: ${current.precipitation} mm,
            Wind speed: ${current.windSpeed} km/h,
            UV index: ${current.uvIndex_level()},
            Max Temp Today: ${forecast.daily?.tempMax?.firstOrNull() ?: current.temperature}°C,
            Min Temp Today: ${forecast.daily?.tempMin?.firstOrNull() ?: current.temperature}°C,
            Weather condition code: ${current.weatherCode}
        """.trimIndent()

        _uiState.update { it.copy(aiBriefingLoading = true, aiBriefingText = "") }
        viewModelScope.launch {
            val content = repository.generateAIBriefing(weatherBrief, activeActs)
            _uiState.update { it.copy(aiBriefingText = content, aiBriefingLoading = false) }
        }
    }

    private fun CurrentForecast.uvIndex_level(): String {
        return when {
            uvIndex <= 2 -> "Low ($uvIndex)"
            uvIndex <= 5 -> "Moderate ($uvIndex)"
            uvIndex <= 7 -> "High ($uvIndex)"
            uvIndex <= 10 -> "Very High ($uvIndex)"
            else -> "Extreme ($uvIndex)"
        }
    }

    fun fireSystemAlertNotifications(context: Context) {
        val warnings = uiState.value.activeWarningsInForecast
        if (warnings.isEmpty()) return

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "weather_tracker_alerts"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Severe Weather & Threshhold Alerts",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        warnings.forEachIndexed { index, warning ->
            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.stat_sys_warning)
                .setContentTitle("Weather Tracker Alert")
                .setContentText(warning)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)

            notificationManager.notify(1001 + index, builder.build())
        }

        _uiState.update { it.copy(targetNotificationSent = true) }
    }

    class Factory(private val repository: WeatherRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(WeatherViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return WeatherViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
