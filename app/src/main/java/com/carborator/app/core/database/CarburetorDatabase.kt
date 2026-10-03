package com.carburetor.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.carburetor.app.core.database.dao.MealDao
import com.carburetor.app.core.database.entity.MealEntity

@Database(
  entities = [MealEntity::class],
  version = 2,
  exportSchema = true,
)
abstract class CarburetorDatabase : RoomDatabase() {
  abstract fun mealDao(): MealDao

  companion object {
    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE meals ADD COLUMN photo_uri TEXT DEFAULT NULL")
      }
    }
  }
}
