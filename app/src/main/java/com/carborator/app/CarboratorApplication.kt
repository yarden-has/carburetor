package com.carburetor.app

import android.app.Application
import androidx.room.Room
import com.carburetor.app.core.common.DefaultDispatcherProvider
import com.carburetor.app.core.data.DefaultMealRepository
import com.carburetor.app.core.data.MealRepository
import com.carburetor.app.core.database.CarburetorDatabase
import com.carburetor.app.core.database.MIGRATION_1_2
import com.carburetor.app.core.database.MIGRATION_2_3

interface AppContainer {
  val mealRepository: MealRepository
}

class DefaultAppContainer(private val application: Application) : AppContainer {
  private val database: CarburetorDatabase by lazy {
    Room.databaseBuilder(
      application,
      CarburetorDatabase::class.java,
      "carburetor.db"
    )
      .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
      .build()
  }

  override val mealRepository: MealRepository by lazy {
    val photoStorage = com.carburetor.app.core.storage.MealPhotoStorage(application)
    DefaultMealRepository(
      mealDao = database.mealDao(),
      dispatcherProvider = DefaultDispatcherProvider(),
      onPhotoDeleted = { uri -> photoStorage.deletePhoto(uri) },
    )
  }
}

/**
 * Base Application class for the Carburetor Android app.
 * Used for application-level initialization and dependency injection setup.
 */
class CarburetorApplication : Application() {
  lateinit var container: AppContainer

  override fun onCreate() {
    super.onCreate()
    container = DefaultAppContainer(this)
  }
}
