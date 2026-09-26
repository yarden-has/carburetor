package com.carburetor.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.carburetor.app.core.database.dao.MealDao
import com.carburetor.app.core.database.entity.MealEntity

@Database(
  entities = [MealEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class CarburetorDatabase : RoomDatabase() {
  abstract fun mealDao(): MealDao
}
