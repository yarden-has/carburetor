package com.carburetor.app.core.data

import com.carburetor.app.core.common.DispatcherProvider
import com.carburetor.app.core.database.dao.MealDao
import com.carburetor.app.core.database.entity.MealEntity
import com.carburetor.app.core.database.mapper.normalizeForStorage
import com.carburetor.app.core.database.model.LocationAggregate
import com.carburetor.app.core.model.LoggedMeal
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

class DefaultMealRepositoryTest {

  private lateinit var fakeDao: FakeMealDao
  private lateinit var testDispatcher: TestDispatcher
  private lateinit var repository: DefaultMealRepository

  private class TestDispatcherProvider(private val dispatcher: CoroutineDispatcher) : DispatcherProvider {
    override val main: CoroutineDispatcher get() = dispatcher
    override val io: CoroutineDispatcher get() = dispatcher
    override val default: CoroutineDispatcher get() = dispatcher
    override val unconfined: CoroutineDispatcher get() = dispatcher
  }

  @Before
  fun setUp() {
    fakeDao = FakeMealDao()
    testDispatcher = StandardTestDispatcher()
    repository = DefaultMealRepository(fakeDao, TestDispatcherProvider(testDispatcher))
  }

  @Test
  fun getAllMeals_returnsMealsOrderedChronologicallyDesc() = runTest(testDispatcher) {
    val t1 = Instant.ofEpochMilli(1000L)
    val t2 = Instant.ofEpochMilli(2000L)
    val t3 = Instant.ofEpochMilli(3000L)

    repository.logMeal(LoggedMeal(id = "1", locationName = "Home", name = "Breakfast", carbsGrams = 30, timestamp = t1))
    repository.logMeal(LoggedMeal(id = "3", locationName = "Cafe", name = "Dinner", carbsGrams = 50, timestamp = t3))
    repository.logMeal(LoggedMeal(id = "2", locationName = "Work", name = "Lunch", carbsGrams = 40, timestamp = t2))

    val meals = repository.getAllMeals().first()
    assertEquals(3, meals.size)
    assertEquals("3", meals[0].id)
    assertEquals("2", meals[1].id)
    assertEquals("1", meals[2].id)
  }

  @Test
  fun getMealsBetween_filtersByTimestampRangeInclusive() = runTest(testDispatcher) {
    val t1 = Instant.ofEpochMilli(1000L)
    val t2 = Instant.ofEpochMilli(2000L)
    val t3 = Instant.ofEpochMilli(3000L)

    repository.logMeal(LoggedMeal(id = "1", locationName = "Home", name = "M1", carbsGrams = 10, timestamp = t1))
    repository.logMeal(LoggedMeal(id = "2", locationName = "Home", name = "M2", carbsGrams = 20, timestamp = t2))
    repository.logMeal(LoggedMeal(id = "3", locationName = "Home", name = "M3", carbsGrams = 30, timestamp = t3))

    val between = repository.getMealsBetween(t2, t3).first()
    assertEquals(2, between.size)
    assertEquals(listOf("3", "2"), between.map { it.id })
  }

  @Test
  fun searchMeals_matchesAcrossNameLocationAndNotes() = runTest(testDispatcher) {
    val now = Instant.now()
    repository.logMeal(LoggedMeal(id = "1", locationName = "Chipotle", name = "Burrito Bowl", carbsGrams = 45, notes = "Brown rice", timestamp = now))
    repository.logMeal(LoggedMeal(id = "2", locationName = "Home", name = "Salmon Salad", carbsGrams = 5, notes = "Chipotle mayo dressing", timestamp = now))
    repository.logMeal(LoggedMeal(id = "3", locationName = "Bakery", name = "Croissant", carbsGrams = 30, notes = "Butter", timestamp = now))

    val chipotleResults = repository.searchMeals("chipotle").first()
    assertEquals(2, chipotleResults.size)
    assertTrue(chipotleResults.any { it.id == "1" }) // matches location
    assertTrue(chipotleResults.any { it.id == "2" }) // matches notes

    val bowlResults = repository.searchMeals("bowl").first()
    assertEquals(1, bowlResults.size)
    assertEquals("1", bowlResults.first().id) // matches name
  }

  @Test
  fun searchMeals_withBlankQuery_returnsAllRecentMeals() = runTest(testDispatcher) {
    val now = Instant.now()
    repository.logMeal(LoggedMeal(id = "1", locationName = "A", name = "Meal 1", carbsGrams = 10, timestamp = now))
    repository.logMeal(LoggedMeal(id = "2", locationName = "B", name = "Meal 2", carbsGrams = 20, timestamp = now))

    val all = repository.searchMeals("").first()
    assertEquals(2, all.size)
  }

  @Test
  fun searchMeals_matchesDiacriticsAndCaseInsensitively() = runTest(testDispatcher) {
    val now = Instant.now()
    repository.logMeal(LoggedMeal(id = "1", locationName = "Bistro", name = "Crêpe Suzette", carbsGrams = 35, timestamp = now))

    val results = repository.searchMeals("crepe").first()
    assertEquals(1, results.size)
    assertEquals("1", results.first().id)
  }

  @Test
  fun searchMeals_searchesEntireDatasetWithoutRowLimit() = runTest(testDispatcher) {
    val oldestTime = Instant.ofEpochMilli(100L)
    repository.logMeal(LoggedMeal(id = "oldest", locationName = "Ancient Bistro", name = "Old Relic Meal", carbsGrams = 20, timestamp = oldestTime))
    for (i in 1..505) {
      repository.logMeal(LoggedMeal(id = "filler-$i", locationName = "Everyday Place", name = "Daily Dish", carbsGrams = 30, timestamp = Instant.ofEpochMilli(1000L + i)))
    }

    val results = repository.searchMeals("Relic").first()
    assertEquals(1, results.size)
    assertEquals("oldest", results.first().id)
  }

  @Test
  fun getLocationSuggestions_deduplicatesLocationsDifferingOnlyByCaseOrDiacritics() = runTest(testDispatcher) {
    repository.logMeal(LoggedMeal(id = "1", locationName = "Chipotle", name = "Bowl", carbsGrams = 40))
    repository.logMeal(LoggedMeal(id = "2", locationName = "chipotle", name = "Tacos", carbsGrams = 30))
    repository.logMeal(LoggedMeal(id = "3", locationName = "Café Paris", name = "Coffee", carbsGrams = 5))
    repository.logMeal(LoggedMeal(id = "4", locationName = "Cafe Paris", name = "Croissant", carbsGrams = 25))

    val suggestions = repository.getLocationSuggestions("").first()
    assertEquals("Suggestions was: ${suggestions.map { it.name to it.visitCount }}", 2, suggestions.size)
    val chipotle = suggestions.find { it.name.lowercase().contains("chipotle") }
    assertNotNull(chipotle)
    assertEquals(2, chipotle?.visitCount)

    val cafe = suggestions.find { it.name.normalizeForStorage().contains("cafe") }
    assertNotNull(cafe)
    assertEquals(2, cafe?.visitCount)
  }

  @Test
  fun getMealById_returnsMealOrNull() = runTest(testDispatcher) {
    val meal = LoggedMeal(id = "target-id", locationName = "Diner", name = "Pancakes", carbsGrams = 60)
    repository.logMeal(meal)

    val found = repository.getMealById("target-id")
    assertNotNull(found)
    assertEquals("Pancakes", found?.name)

    val notFound = repository.getMealById("unknown-id")
    assertNull(notFound)
  }

  @Test
  fun logMeal_withExtendedBolus_persistsAndRetrievesExtendedBolus() = runTest(testDispatcher) {
    val meal = LoggedMeal(
      id = "ext-test",
      locationName = "Taco Truck",
      name = "Carnitas Tacos",
      carbsGrams = 55,
      extendedBolus = com.carburetor.app.core.model.ExtendedBolus(
        nowPercentage = 60,
        extendedPercentage = 40,
        durationMinutes = 150,
      ),
    )
    repository.logMeal(meal)

    val retrieved = repository.getMealById("ext-test")
    assertNotNull(retrieved)
    assertNotNull(retrieved?.extendedBolus)
    assertEquals(60, retrieved?.extendedBolus?.nowPercentage)
    assertEquals(40, retrieved?.extendedBolus?.extendedPercentage)
    assertEquals(150, retrieved?.extendedBolus?.durationMinutes)
  }


  @Test
  fun deleteMeal_removesMeal() = runTest(testDispatcher) {
    repository.logMeal(LoggedMeal(id = "del-1", locationName = "Place", name = "Burger", carbsGrams = 30))
    assertEquals(1, repository.getAllMeals().first().size)

    repository.deleteMeal("del-1")
    assertTrue(repository.getAllMeals().first().isEmpty())
  }

  @Test
  fun clearAllMeals_removesAllMealsFromDatabase() = runTest(testDispatcher) {
    repository.logMeal(LoggedMeal(id = "1", locationName = "Place A", name = "Meal 1", carbsGrams = 20))
    repository.logMeal(LoggedMeal(id = "2", locationName = "Place B", name = "Meal 2", carbsGrams = 40))
    assertEquals(2, repository.getAllMeals().first().size)

    repository.clearAllMeals()
    assertTrue(repository.getAllMeals().first().isEmpty())
    assertTrue(repository.getLocationSuggestions("").first().isEmpty())
  }

  @Test
  fun getLocationSuggestions_aggregatesVisitCountsAndRecency() = runTest(testDispatcher) {
    val t1 = Instant.ofEpochMilli(1000L)
    val t2 = Instant.ofEpochMilli(2000L)

    repository.logMeal(LoggedMeal(id = "1", locationName = "Chipotle", name = "Bowl", carbsGrams = 50, timestamp = t1))
    repository.logMeal(LoggedMeal(id = "2", locationName = "Chipotle", name = "Tacos", carbsGrams = 40, timestamp = t2))
    repository.logMeal(LoggedMeal(id = "3", locationName = "Home", name = "Pasta", carbsGrams = 60, timestamp = t1))

    val suggestions = repository.getLocationSuggestions("").first()
    assertEquals(2, suggestions.size)

    // Chipotle has 2 visits, Home has 1 visit
    assertEquals("Chipotle", suggestions[0].name)
    assertEquals(2, suggestions[0].visitCount)
    assertEquals(t2, suggestions[0].lastVisited)

    assertEquals("Home", suggestions[1].name)
    assertEquals(1, suggestions[1].visitCount)
    assertEquals(t1, suggestions[1].lastVisited)
  }

  @Test
  fun getLocationSuggestions_matchesDiacriticsAndCaseInsensitively() = runTest(testDispatcher) {
    repository.logMeal(LoggedMeal(id = "1", locationName = "Café de París", name = "Steak", carbsGrams = 5))
    repository.logMeal(LoggedMeal(id = "2", locationName = "Chipotle Mexican Grill", name = "Burrito", carbsGrams = 50))

    val results = repository.getLocationSuggestions("cafe").first()
    assertEquals(1, results.size)
    assertEquals("Café de París", results.first().name)
  }

  @Test
  fun getLocationSuggestions_matchesNonEnglishUnicode() = runTest(testDispatcher) {
    repository.logMeal(LoggedMeal(id = "1", locationName = "בית קפה שכונתי", name = "קפה ומאפה", carbsGrams = 35))
    repository.logMeal(LoggedMeal(id = "2", locationName = "מסעדה איטלקית", name = "פיצה", carbsGrams = 60))

    val results = repository.getLocationSuggestions("בית").first()
    assertEquals(1, results.size)
    assertEquals("בית קפה שכונתי", results.first().name)
  }

  @Test
  fun getPastMealsForLocation_returnsDistinctMealsForGivenLocation() = runTest(testDispatcher) {
    val timestamp = Instant.now()
    repository.logMeal(LoggedMeal(id = "m1", locationName = "Chipotle", name = "Burrito Bowl", carbsGrams = 52, timestamp = timestamp))
    repository.logMeal(LoggedMeal(id = "m2", locationName = "Chipotle", name = "Salad Bowl", carbsGrams = 18, timestamp = timestamp))
    repository.logMeal(LoggedMeal(id = "m3", locationName = "Chipotle", name = "Burrito Bowl", carbsGrams = 52, timestamp = timestamp))
    repository.logMeal(LoggedMeal(id = "m4", locationName = "Home", name = "Oatmeal", carbsGrams = 30, timestamp = timestamp))

    val chipotleMeals = repository.getPastMealsForLocation("Chipotle").first()
    assertEquals(2, chipotleMeals.size)
    assertTrue(chipotleMeals.contains("Burrito Bowl"))
    assertTrue(chipotleMeals.contains("Salad Bowl"))

    val homeMeals = repository.getPastMealsForLocation("Home").first()
    assertEquals(listOf("Oatmeal"), homeMeals)
  }

  @Test
  fun getPastMealsForLocation_fuzzyMatchesMealNameQueryWithDiacriticInvariance() = runTest(testDispatcher) {
    repository.logMeal(LoggedMeal(id = "m1", locationName = "Bistro", name = "Crêpe Suzette", carbsGrams = 35))
    repository.logMeal(LoggedMeal(id = "m2", locationName = "Bistro", name = "Croissant", carbsGrams = 28))
    repository.logMeal(LoggedMeal(id = "m3", locationName = "Bistro", name = "Quiche Lorraine", carbsGrams = 22))

    val crepeResults = repository.getPastMealsForLocation("Bistro", query = "crepe").first()
    assertEquals(listOf("Crêpe Suzette"), crepeResults)

    val croResults = repository.getPastMealsForLocation("Bistro", query = "cro").first()
    assertEquals(listOf("Croissant"), croResults)

    val noResults = repository.getPastMealsForLocation("Bistro", query = "burger").first()
    assertTrue(noResults.isEmpty())
  }

  @Test
  fun searchMealsByNameAndLocation_matchesNameAndLocationOnly() = runTest(testDispatcher) {
    val now = Instant.now()
    repository.logMeal(LoggedMeal(id = "1", locationName = "Chipotle", name = "Burrito Bowl", carbsGrams = 45, notes = "Brown rice", timestamp = now))
    repository.logMeal(LoggedMeal(id = "2", locationName = "Home", name = "Salmon Salad", carbsGrams = 5, notes = "Chipotle mayo dressing", timestamp = now))
    repository.logMeal(LoggedMeal(id = "3", locationName = "Bakery", name = "Croissant", carbsGrams = 30, notes = "Butter", timestamp = now))

    val chipotleResults = repository.searchMealsByNameAndLocation("chipotle").first()
    assertEquals(1, chipotleResults.size)
    assertEquals("1", chipotleResults.first().id)

    val bowlResults = repository.searchMealsByNameAndLocation("bowl").first()
    assertEquals(1, bowlResults.size)
    assertEquals("1", bowlResults.first().id)
  }

  @Test
  fun searchMealsByNameAndLocation_normalizesQueryDiacriticsAndCase() = runTest(testDispatcher) {
    val now = Instant.now()
    repository.logMeal(LoggedMeal(id = "1", locationName = "Café Paris", name = "Crêpe Suzette", carbsGrams = 35, timestamp = now))

    val nameMatch = repository.searchMealsByNameAndLocation("crepe").first()
    assertEquals(1, nameMatch.size)
    assertEquals("1", nameMatch.first().id)

    val locationMatch = repository.searchMealsByNameAndLocation("cafe").first()
    assertEquals(1, locationMatch.size)
    assertEquals("1", locationMatch.first().id)
  }

  @Test
  fun getMatchingPastEntries_matchesNormalizedLocationAndNameAndExcludesCurrentId() = runTest(testDispatcher) {
    val t1 = Instant.ofEpochMilli(1000L)
    val t2 = Instant.ofEpochMilli(2000L)
    val t3 = Instant.ofEpochMilli(3000L)

    repository.logMeal(LoggedMeal(id = "current", locationName = "Café Paris", name = "Crêpe Suzette", carbsGrams = 35, timestamp = t3))
    repository.logMeal(LoggedMeal(id = "past1", locationName = "Cafe Paris", name = "Crepe Suzette", carbsGrams = 40, timestamp = t2))
    repository.logMeal(LoggedMeal(id = "past2", locationName = "CAFÉ PARIS", name = "CRÊPE SUZETTE", carbsGrams = 38, timestamp = t1))
    repository.logMeal(LoggedMeal(id = "other", locationName = "Café Paris", name = "Croissant", carbsGrams = 25, timestamp = t2))
    repository.logMeal(LoggedMeal(id = "diffLoc", locationName = "Home", name = "Crêpe Suzette", carbsGrams = 30, timestamp = t2))

    val matches = repository.getMatchingPastEntries(
      locationName = "Café Paris",
      mealName = "Crêpe Suzette",
      excludeId = "current",
    ).first()

    assertEquals(2, matches.size)
    assertEquals(listOf("past1", "past2"), matches.map { it.id })
    assertEquals(40, matches[0].carbsGrams)
    assertEquals(38, matches[1].carbsGrams)
  }

  @Test
  fun updateMealNotes_updatesNotesAndNormalizesForSearch() = runTest(testDispatcher) {
    repository.logMeal(LoggedMeal(id = "m1", locationName = "Diner", name = "Omelette", carbsGrams = 5, notes = "Original note"))

    repository.updateMealNotes(id = "m1", notes = "Ajouté du fromage râpé")

    val updatedMeal = repository.getMealById("m1")
    assertNotNull(updatedMeal)
    assertEquals("Ajouté du fromage râpé", updatedMeal?.notes)

    val searchResults = repository.searchMeals("rape").first()
    assertEquals(1, searchResults.size)
    assertEquals("m1", searchResults.first().id)
  }

  @Test
  fun updateMealPhoto_updatesDaoAndCleansUpPreviousPhoto() = runTest(testDispatcher) {
    val deletedPhotos = mutableListOf<String?>()
    val repoWithCleaner = DefaultMealRepository(
      mealDao = fakeDao,
      dispatcherProvider = TestDispatcherProvider(testDispatcher),
      onPhotoDeleted = { deletedPhotos.add(it) },
    )
    repoWithCleaner.logMeal(LoggedMeal(id = "m1", locationName = "Cafe", name = "Coffee", carbsGrams = 0, photoUri = "content://old.jpg"))

    repoWithCleaner.updateMealPhoto("m1", "content://new.jpg")

    val updated = repoWithCleaner.getMealById("m1")
    assertEquals("content://new.jpg", updated?.photoUri)
    assertEquals(listOf("content://old.jpg"), deletedPhotos)
  }

  @Test
  fun deleteMeal_deletesAssociatedPhoto() = runTest(testDispatcher) {
    val deletedPhotos = mutableListOf<String?>()
    val repoWithCleaner = DefaultMealRepository(
      mealDao = fakeDao,
      dispatcherProvider = TestDispatcherProvider(testDispatcher),
      onPhotoDeleted = { deletedPhotos.add(it) },
    )
    repoWithCleaner.logMeal(LoggedMeal(id = "m2", locationName = "Cafe", name = "Tea", carbsGrams = 0, photoUri = "content://delete_me.jpg"))

    repoWithCleaner.deleteMeal("m2")

    assertNull(repoWithCleaner.getMealById("m2"))
    assertEquals(listOf("content://delete_me.jpg"), deletedPhotos)
  }
}


class FakeMealDao : MealDao {
  private val meals = MutableStateFlow<Map<String, MealEntity>>(emptyMap())

  override suspend fun insertMeal(meal: MealEntity) {
    val current = meals.value.toMutableMap()
    current[meal.id] = meal
    meals.value = current
  }

  override suspend fun getMealById(id: String): MealEntity? {
    return meals.value[id]
  }

  override fun getRecentMeals(limit: Int, offset: Int): Flow<List<MealEntity>> {
    return meals.map { map ->
      map.values
        .sortedByDescending { it.timestampEpochMillis }
        .drop(offset)
        .take(limit)
    }
  }

  override fun getMealsBetween(startEpochMillis: Long, endEpochMillis: Long): Flow<List<MealEntity>> {
    return meals.map { map ->
      map.values
        .filter { it.timestampEpochMillis in startEpochMillis..endEpochMillis }
        .sortedByDescending { it.timestampEpochMillis }
    }
  }

  override fun searchMeals(query: String): Flow<List<MealEntity>> {
    return meals.map { map ->
      val q = query.lowercase().trim()
      map.values
        .filter {
          q.isBlank() ||
            it.normalizedName.contains(q) ||
            it.normalizedLocationName.contains(q) ||
            it.normalizedNotes.contains(q)
        }
        .sortedByDescending { it.timestampEpochMillis }
    }
  }

  override fun searchMealsByNameAndLocation(query: String): Flow<List<MealEntity>> {
    return meals.map { map ->
      val q = query.lowercase().trim()
      map.values
        .filter {
          q.isBlank() ||
            it.normalizedName.contains(q) ||
            it.normalizedLocationName.contains(q)
        }
        .sortedByDescending { it.timestampEpochMillis }
    }
  }

  override fun getMatchingPastEntries(
    normalizedLocation: String,
    normalizedName: String,
    excludeId: String,
  ): Flow<List<MealEntity>> {
    return meals.map { map ->
      map.values
        .filter {
          it.normalizedLocationName == normalizedLocation &&
            it.normalizedName == normalizedName &&
            it.id != excludeId
        }
        .sortedByDescending { it.timestampEpochMillis }
    }
  }

  override suspend fun updateMealNotes(id: String, notes: String, normalizedNotes: String) {
    val current = meals.value.toMutableMap()
    val existing = current[id] ?: return
    current[id] = existing.copy(notes = notes, normalizedNotes = normalizedNotes)
    meals.value = current
  }

  override suspend fun updateMealPhoto(id: String, photoUri: String?) {
    val existing = meals.value[id] ?: return
    val current = meals.value.toMutableMap()
    current[id] = existing.copy(photoUri = photoUri)
    meals.value = current
  }


  override fun getAllLocationAggregates(): Flow<List<LocationAggregate>> {
    return meals.map { map ->
      map.values
        .groupBy { it.normalizedLocationName }
        .map { (_, entityList) ->
          LocationAggregate(
            locationName = entityList.maxByOrNull { it.timestampEpochMillis }?.locationName ?: "",
            visitCount = entityList.size,
            lastVisitedEpochMillis = entityList.maxOf { it.timestampEpochMillis },
          )
        }
        .sortedWith(compareByDescending<LocationAggregate> { it.visitCount }.thenByDescending { it.lastVisitedEpochMillis })
    }
  }

  override fun getPastMealsForLocation(normalizedLocationName: String): Flow<List<String>> {
    return meals.map { map ->
      map.values
        .filter { it.normalizedLocationName == normalizedLocationName }
        .sortedByDescending { it.timestampEpochMillis }
        .map { it.name }
        .distinct()
    }
  }

  override suspend fun deleteMealById(id: String) {
    val current = meals.value.toMutableMap()
    current.remove(id)
    meals.value = current
  }

  override suspend fun deleteAllMeals() {
    meals.value = emptyMap()
  }
}
