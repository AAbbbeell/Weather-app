package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_locations")
data class FavoriteLocation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val isPinned: Boolean = true,
    val isGpsLocation: Boolean = false
)

@Entity(tableName = "cached_weather")
data class CachedWeather(
    @PrimaryKey val locationKey: String, // e.g. "GPS" or formatted city coordinates/name
    val weatherJson: String,
    val lastFetched: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_alerts")
data class CustomAlertConfig(
    @PrimaryKey val alertType: String, // e.g., "rain", "uv", "temp_cold", "temp_hot", "briefing"
    val isEnabled: Boolean,
    val targetValue: Double, // threshold level e.g. 15.0 or 3.0 for UV
    val notificationTime: String = "08:00" // custom time for Morning Briefing
)

@Entity(tableName = "user_activity_settings")
data class UserActivitySetting(
    @PrimaryKey val activityKey: String, // "running", "farming", "commuting", "outdoor"
    val isEnabled: Boolean = true,
    val label: String
)
