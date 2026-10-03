package com.carburetor.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.carburetor.app.core.database.dao.MealDao
import com.carburetor.app.core.database.entity.MealEntity

val MIGRATION_1_2 = object : Migration(1, 2) {
  override fun migrate(db: SupportSQLiteDatabase) {
    db.execSQL("ALTER TABLE meals ADD COLUMN now_percentage INTEGER DEFAULT NULL")
    db.execSQL("ALTER TABLE meals ADD COLUMN extended_percentage INTEGER DEFAULT NULL")
    db.execSQL("ALTER TABLE meals ADD COLUMN duration_minutes INTEGER DEFAULT NULL")
  }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
  override fun migrate(db: SupportSQLiteDatabase) {
    db.execSQL("ALTER TABLE meals ADD COLUMN photo_uri TEXT DEFAULT NULL")
  }
}

@Database(
  entities = [MealEntity::class],
  version = 3,
  exportSchema = true,
)
abstract class CarburetorDatabase : RoomDatabase() {
  abstract fun mealDao(): MealDao

  companion object {
    val MIGRATION_1_2 = com.carburetor.app.core.database.MIGRATION_1_2
    val MIGRATION_2_3 = com.carburetor.app.core.database.MIGRATION_2_3
  }
}
