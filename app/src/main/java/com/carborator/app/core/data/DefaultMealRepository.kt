package com.carborator.app.core.data

import com.carborator.app.core.model.LoggedMeal
import com.carborator.app.core.model.MealLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.text.Normalizer
import java.time.Instant
import java.util.UUID

class DefaultMealRepository : MealRepository {

  private val locations = MutableStateFlow<Map<String, MealLocation>>(emptyMap())
  private val meals = MutableStateFlow<List<LoggedMeal>>(emptyList())

  override fun getLocationSuggestions(query: String): Flow<List<MealLocation>> {
    val normalizedQuery = query.normalizeForSearch()
    return locations.map { map ->
      map.values
        .filter { it.name.normalizeForSearch().contains(normalizedQuery) }
        .sortedWith(compareByDescending<MealLocation> { it.visitCount }.thenByDescending { it.lastVisited })
    }
  }

  override fun getPastMealsForLocation(locationName: String, query: String): Flow<List<String>> {
    val normalizedLocation = locationName.normalizeForSearch()
    val normalizedQuery = query.normalizeForSearch()
    return meals.map { list ->
      list
        .filter { it.locationName.normalizeForSearch() == normalizedLocation }
        .sortedByDescending { it.timestamp }
        .map { it.name }
        .distinct()
        .filter { normalizedQuery.isBlank() || it.normalizeForSearch().contains(normalizedQuery) }
    }
  }

  override suspend fun logMeal(meal: LoggedMeal) {
    meals.value = listOf(meal) + meals.value

    // Update location visit count or create it
    val normalizedLoc = meal.locationName.normalizeForSearch()
    val currentLocations = locations.value.toMutableMap()
    val existingEntry = currentLocations.values.find { it.name.normalizeForSearch() == normalizedLoc }

    if (existingEntry != null) {
      currentLocations[existingEntry.id] = existingEntry.copy(
        visitCount = existingEntry.visitCount + 1,
        lastVisited = meal.timestamp,
      )
    } else {
      val newId = UUID.randomUUID().toString()
      currentLocations[newId] = MealLocation(
        id = newId,
        name = meal.locationName,
        visitCount = 1,
        lastVisited = meal.timestamp,
      )
    }
    locations.value = currentLocations
  }

  override suspend fun saveLocation(location: MealLocation) {
    val currentLocations = locations.value.toMutableMap()
    currentLocations[location.id] = location
    locations.value = currentLocations
  }

  private fun String.normalizeForSearch(): String {
    return Normalizer.normalize(this, Normalizer.Form.NFD)
      .replace("\\p{M}".toRegex(), "")
      .lowercase()
      .trim()
  }
}
