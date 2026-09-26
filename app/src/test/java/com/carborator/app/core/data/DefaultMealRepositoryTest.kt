package com.carburetor.app.core.data

import com.carburetor.app.core.model.LoggedMeal
import com.carburetor.app.core.model.MealLocation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

class DefaultMealRepositoryTest {

  private lateinit var repository: DefaultMealRepository

  @Before
  fun setUp() {
    repository = DefaultMealRepository()
  }

  @Test
  fun getLocationSuggestions_matchesDiacriticsAndCaseInsensitively() = runTest {
    repository.saveLocation(MealLocation(id = "1", name = "Café de París", visitCount = 5))
    repository.saveLocation(MealLocation(id = "2", name = "Chipotle Mexican Grill", visitCount = 12))

    // Query "cafe" should match "Café de París"
    val results = repository.getLocationSuggestions("cafe").first()
    assertEquals(1, results.size)
    assertEquals("Café de París", results.first().name)
  }

  @Test
  fun getLocationSuggestions_matchesNonEnglishUnicode() = runTest {
    repository.saveLocation(MealLocation(id = "1", name = "בית קפה שכונתי", visitCount = 3))
    repository.saveLocation(MealLocation(id = "2", name = "מסעדה איטלקית", visitCount = 1))

    val results = repository.getLocationSuggestions("בית").first()
    assertEquals(1, results.size)
    assertEquals("בית קפה שכונתי", results.first().name)
  }

  @Test
  fun getPastMealsForLocation_returnsDistinctMealsForGivenLocation() = runTest {
    val timestamp = Instant.now()
    repository.logMeal(LoggedMeal(id = "m1", locationName = "Chipotle", name = "Burrito Bowl", carbsGrams = 52, timestamp = timestamp))
    repository.logMeal(LoggedMeal(id = "m2", locationName = "Chipotle", name = "Salad Bowl", carbsGrams = 18, timestamp = timestamp))
    repository.logMeal(LoggedMeal(id = "m3", locationName = "Home", name = "Oatmeal", carbsGrams = 30, timestamp = timestamp))

    val chipotleMeals = repository.getPastMealsForLocation("Chipotle").first()
    assertEquals(2, chipotleMeals.size)
    assertTrue(chipotleMeals.contains("Burrito Bowl"))
    assertTrue(chipotleMeals.contains("Salad Bowl"))

    val homeMeals = repository.getPastMealsForLocation("Home").first()
    assertEquals(listOf("Oatmeal"), homeMeals)
  }

  @Test
  fun logMeal_incrementsLocationVisitCountAndPersistsMeal() = runTest {
    repository.logMeal(LoggedMeal(id = "m1", locationName = "Chipotle", name = "Burrito Bowl", carbsGrams = 52))

    val locations = repository.getLocationSuggestions("Chipotle").first()
    assertEquals(1, locations.size)
    assertEquals("Chipotle", locations.first().name)
    assertEquals(1, locations.first().visitCount)
  }

  @Test
  fun getPastMealsForLocation_fuzzyMatchesMealNameQueryWithDiacriticInvariance() = runTest {
    repository.logMeal(LoggedMeal(id = "m1", locationName = "Bistro", name = "Crêpe Suzette", carbsGrams = 35))
    repository.logMeal(LoggedMeal(id = "m2", locationName = "Bistro", name = "Croissant", carbsGrams = 28))
    repository.logMeal(LoggedMeal(id = "m3", locationName = "Bistro", name = "Quiche Lorraine", carbsGrams = 22))

    // Query "crepe" (no accent) matches "Crêpe Suzette"
    val crepeResults = repository.getPastMealsForLocation("Bistro", query = "crepe").first()
    assertEquals(listOf("Crêpe Suzette"), crepeResults)

    // Query "cro" matches "Croissant"
    val croResults = repository.getPastMealsForLocation("Bistro", query = "cro").first()
    assertEquals(listOf("Croissant"), croResults)

    // Non-matching query
    val noResults = repository.getPastMealsForLocation("Bistro", query = "burger").first()
    assertTrue(noResults.isEmpty())
  }
}
