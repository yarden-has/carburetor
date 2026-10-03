package com.carburetor.app.core.data

import com.carburetor.app.core.common.DispatcherProvider
import com.carburetor.app.core.database.dao.MealDao
import com.carburetor.app.core.database.mapper.asEntity
import com.carburetor.app.core.database.mapper.asExternalModel
import com.carburetor.app.core.model.LoggedMeal
import com.carburetor.app.core.model.MealLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.time.Instant

class DefaultMealRepository(
  private val mealDao: MealDao,
  private val dispatcherProvider: DispatcherProvider,
  private val onPhotoDeleted: ((String?) -> Unit)? = null,
) : MealRepository {

  override fun getAllMeals(limit: Int, offset: Int): Flow<List<LoggedMeal>> {
    return mealDao.getRecentMeals(limit = limit, offset = offset)
      .map { entities -> entities.map { it.asExternalModel() } }
      .flowOn(dispatcherProvider.io)
  }

  override fun getMealsBetween(start: Instant, end: Instant): Flow<List<LoggedMeal>> {
    return mealDao.getMealsBetween(
      startEpochMillis = start.toEpochMilli(),
      endEpochMillis = end.toEpochMilli(),
    )
      .map { entities -> entities.map { it.asExternalModel() } }
      .flowOn(dispatcherProvider.io)
  }

  override fun searchMeals(query: String): Flow<List<LoggedMeal>> {
    val normalizedQuery = query.normalizeForSearch()
    return mealDao.searchMeals(normalizedQuery)
      .map { entities -> entities.map { it.asExternalModel() } }
      .flowOn(dispatcherProvider.io)
  }

  override fun searchMealsByNameAndLocation(query: String): Flow<List<LoggedMeal>> {
    val normalizedQuery = query.normalizeForSearch()
    return mealDao.searchMealsByNameAndLocation(normalizedQuery)
      .map { entities -> entities.map { it.asExternalModel() } }
      .flowOn(dispatcherProvider.io)
  }

  override suspend fun getMealById(id: String): LoggedMeal? {
    return withContext(dispatcherProvider.io) {
      mealDao.getMealById(id)?.asExternalModel()
    }
  }

  override fun getLocationSuggestions(query: String): Flow<List<MealLocation>> {
    val normalizedQuery = query.normalizeForSearch()
    return mealDao.getAllLocationAggregates()
      .map { aggregates ->
        aggregates
          .filter { it.locationName.normalizeForSearch().contains(normalizedQuery) }
          .map { it.asExternalModel() }
      }
      .flowOn(dispatcherProvider.io)
  }

  override fun getPastMealsForLocation(locationName: String, query: String): Flow<List<String>> {
    val normalizedLocation = locationName.normalizeForSearch()
    val normalizedQuery = query.normalizeForSearch()
    return mealDao.getPastMealsForLocation(normalizedLocation)
      .map { names ->
        names.filter { normalizedQuery.isBlank() || it.normalizeForSearch().contains(normalizedQuery) }
      }
      .flowOn(dispatcherProvider.io)
  }

  override fun getMatchingPastEntries(
    locationName: String,
    mealName: String,
    excludeId: String,
  ): Flow<List<LoggedMeal>> {
    val normalizedLocation = locationName.normalizeForSearch()
    val normalizedName = mealName.normalizeForSearch()
    return mealDao.getMatchingPastEntries(
      normalizedLocation = normalizedLocation,
      normalizedName = normalizedName,
      excludeId = excludeId,
    )
      .map { entities -> entities.map { it.asExternalModel() } }
      .flowOn(dispatcherProvider.io)
  }

  override suspend fun updateMealNotes(id: String, notes: String) {
    withContext(dispatcherProvider.io) {
      val normalizedNotes = notes.normalizeForSearch()
      mealDao.updateMealNotes(id = id, notes = notes, normalizedNotes = normalizedNotes)
    }
  }

  override suspend fun updateMealPhoto(id: String, photoUri: String?) {
    withContext(dispatcherProvider.io) {
      val currentMeal = mealDao.getMealById(id)
      if (currentMeal?.photoUri != null && currentMeal.photoUri != photoUri) {
        onPhotoDeleted?.invoke(currentMeal.photoUri)
      }
      mealDao.updateMealPhoto(id = id, photoUri = photoUri)
    }
  }

  override suspend fun logMeal(meal: LoggedMeal) {
    withContext(dispatcherProvider.io) {
      mealDao.insertMeal(meal.asEntity())
    }
  }

  override suspend fun deleteMeal(id: String) {
    withContext(dispatcherProvider.io) {
      val meal = mealDao.getMealById(id)
      if (meal?.photoUri != null) {
        onPhotoDeleted?.invoke(meal.photoUri)
      }
      mealDao.deleteMealById(id)
    }
  }

  override suspend fun clearAllMeals() {
    withContext(dispatcherProvider.io) {
      val allMeals = mealDao.getRecentMeals(limit = 10000).first()
      allMeals.forEach { meal ->
        if (meal.photoUri != null) {
          onPhotoDeleted?.invoke(meal.photoUri)
        }
      }
      mealDao.deleteAllMeals()
    }
  }

  private fun String.normalizeForSearch(): String {
    return Normalizer.normalize(this, Normalizer.Form.NFD)
      .replace("\\p{M}".toRegex(), "")
      .lowercase()
      .trim()
  }
}
