package com.carburetor.app.core.data

import com.carburetor.app.core.model.LoggedMeal
import com.carburetor.app.core.model.MealLocation
import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface MealRepository {
  /** Retrieves chronological meals (most recent first) with optional pagination. */
  fun getAllMeals(limit: Int = 100, offset: Int = 0): Flow<List<LoggedMeal>>

  /** Retrieves meals logged within a specific time interval. */
  fun getMealsBetween(start: Instant, end: Instant): Flow<List<LoggedMeal>>

  /** Searches meals across name, location name, and notes. */
  fun searchMeals(query: String): Flow<List<LoggedMeal>>

  /** Searches meals across name and location name only. */
  fun searchMealsByNameAndLocation(query: String): Flow<List<LoggedMeal>>

  /** Fetches a single meal by ID. */
  suspend fun getMealById(id: String): LoggedMeal?

  /** Retrieves location suggestions matching [query], sorted by visit count and recency. */
  fun getLocationSuggestions(query: String): Flow<List<MealLocation>>

  /** Retrieves past meal names logged at [locationName] matching [query]. */
  fun getPastMealsForLocation(locationName: String, query: String = ""): Flow<List<String>>

  /** Retrieves previous entries at the same location and meal name, excluding [excludeId]. */
  fun getMatchingPastEntries(locationName: String, mealName: String, excludeId: String): Flow<List<LoggedMeal>>

  /** Updates notes for an existing meal by [id]. */
  suspend fun updateMealNotes(id: String, notes: String)

  /** Updates the photo URI for an existing meal by [id], or removes it if null. */
  suspend fun updateMealPhoto(id: String, photoUri: String?)

  /** Persists a new logged meal. */
  suspend fun logMeal(meal: LoggedMeal)

  /** Deletes a meal by ID. */
  suspend fun deleteMeal(id: String)

  /** Deletes all logged meals from the database. */
  suspend fun clearAllMeals()
}
