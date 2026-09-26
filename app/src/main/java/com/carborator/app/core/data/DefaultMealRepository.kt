package com.carburetor.app.core.data

import com.carburetor.app.core.common.DispatcherProvider
import com.carburetor.app.core.database.dao.MealDao
import com.carburetor.app.core.database.mapper.asEntity
import com.carburetor.app.core.database.mapper.asExternalModel
import com.carburetor.app.core.model.LoggedMeal
import com.carburetor.app.core.model.MealLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.time.Instant

class DefaultMealRepository(
  private val mealDao: MealDao,
  private val dispatcherProvider: DispatcherProvider,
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
    return mealDao.getRecentMeals(limit = 500, offset = 0)
      .map { entities ->
        if (normalizedQuery.isBlank()) {
          entities.map { it.asExternalModel() }
        } else {
          entities.filter { entity ->
            entity.name.normalizeForSearch().contains(normalizedQuery) ||
              entity.locationName.normalizeForSearch().contains(normalizedQuery) ||
              entity.notes.normalizeForSearch().contains(normalizedQuery)
          }.map { it.asExternalModel() }
        }
      }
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
    val normalizedQuery = query.normalizeForSearch()
    return mealDao.getPastMealsForLocation(locationName)
      .map { names ->
        names.filter { normalizedQuery.isBlank() || it.normalizeForSearch().contains(normalizedQuery) }
      }
      .flowOn(dispatcherProvider.io)
  }

  override suspend fun logMeal(meal: LoggedMeal) {
    withContext(dispatcherProvider.io) {
      mealDao.insertMeal(meal.asEntity())
    }
  }

  override suspend fun deleteMeal(id: String) {
    withContext(dispatcherProvider.io) {
      mealDao.deleteMealById(id)
    }
  }

  private fun String.normalizeForSearch(): String {
    return Normalizer.normalize(this, Normalizer.Form.NFD)
      .replace("\\p{M}".toRegex(), "")
      .lowercase()
      .trim()
  }
}
