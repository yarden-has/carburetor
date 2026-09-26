package com.carburetor.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.carburetor.app.core.database.entity.MealEntity
import com.carburetor.app.core.database.model.LocationAggregate
import kotlinx.coroutines.flow.Flow

@Dao
interface MealDao {

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMeal(meal: MealEntity)

  @Query("SELECT * FROM meals WHERE id = :id")
  suspend fun getMealById(id: String): MealEntity?

  @Query("SELECT * FROM meals ORDER BY timestamp_epoch_millis DESC LIMIT :limit OFFSET :offset")
  fun getRecentMeals(limit: Int = 100, offset: Int = 0): Flow<List<MealEntity>>

  @Query("""
    SELECT * FROM meals 
    WHERE timestamp_epoch_millis >= :startEpochMillis AND timestamp_epoch_millis <= :endEpochMillis
    ORDER BY timestamp_epoch_millis DESC
  """)
  fun getMealsBetween(startEpochMillis: Long, endEpochMillis: Long): Flow<List<MealEntity>>

  @Query("""
    SELECT * FROM meals 
    WHERE name LIKE '%' || :query || '%' 
       OR location_name LIKE '%' || :query || '%' 
       OR notes LIKE '%' || :query || '%'
    ORDER BY timestamp_epoch_millis DESC
  """)
  fun searchMeals(query: String): Flow<List<MealEntity>>

  @Query("""
    SELECT location_name, COUNT(*) AS visit_count, MAX(timestamp_epoch_millis) AS last_visited_epoch_millis
    FROM meals
    GROUP BY location_name
    ORDER BY visit_count DESC, last_visited_epoch_millis DESC
  """)
  fun getAllLocationAggregates(): Flow<List<LocationAggregate>>

  @Query("""
    SELECT DISTINCT name FROM meals
    WHERE location_name = :locationName
    ORDER BY timestamp_epoch_millis DESC
  """)
  fun getPastMealsForLocation(locationName: String): Flow<List<String>>

  @Query("DELETE FROM meals WHERE id = :id")
  suspend fun deleteMealById(id: String)
}
