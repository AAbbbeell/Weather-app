package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {
    // Favorite cities
    @Query("SELECT * FROM favorite_locations ORDER BY id ASC")
    fun getAllFavorites(): Flow<List<FavoriteLocation>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favoriteLocation: FavoriteLocation): Long

    @Delete
    suspend fun deleteFavorite(favoriteLocation: FavoriteLocation)

    @Query("DELETE FROM favorite_locations WHERE id = :id")
    suspend fun deleteFavoriteById(id: Long)

    // Cached weather forecasts
    @Query("SELECT * FROM cached_weather WHERE locationKey = :key")
    suspend fun getCachedWeather(key: String): CachedWeather?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedWeather(cachedWeather: CachedWeather)

    // Custom alerts definitions
    @Query("SELECT * FROM custom_alerts")
    fun getAllAlerts(): Flow<List<CustomAlertConfig>>

    @Query("SELECT * FROM custom_alerts WHERE alertType = :type")
    suspend fun getAlert(type: String): CustomAlertConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: CustomAlertConfig)

    // Activity choices selection
    @Query("SELECT * FROM user_activity_settings")
    fun getAllActivities(): Flow<List<UserActivitySetting>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: UserActivitySetting)
}

@Database(
    entities = [
        FavoriteLocation::class,
        CachedWeather::class,
        CustomAlertConfig::class,
        UserActivitySetting::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun weatherDao(): WeatherDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "weather_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
