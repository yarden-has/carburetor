package com.carborator.app.core.data

import com.carborator.app.core.model.LoggedMeal
import com.carborator.app.core.model.MealLocation
import kotlinx.coroutines.flow.Flow

interface MealRepository {
  fun getLocationSuggestions(query: String): Flow<List<MealLocation>>
  fun getPastMealsForLocation(locationName: String, query: String = ""): Flow<List<String>>
  suspend fun logMeal(meal: LoggedMeal)
  suspend fun saveLocation(location: MealLocation)
}
