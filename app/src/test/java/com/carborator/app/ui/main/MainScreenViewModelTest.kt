package com.carburetor.app.ui.main

import com.carburetor.app.core.common.DispatcherProvider
import com.carburetor.app.core.data.MealRepository
import com.carburetor.app.core.model.LoggedMeal
import com.carburetor.app.core.model.MealLocation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MainScreenViewModelTest {

  private lateinit var fakeRepository: FakeMealRepository
  private lateinit var testDispatcher: TestDispatcher
  private lateinit var testDispatcherProvider: DispatcherProvider
  private lateinit var viewModel: MainScreenViewModel

  private class TestDispatcherProvider(private val dispatcher: CoroutineDispatcher) : DispatcherProvider {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
    override val unconfined: CoroutineDispatcher = dispatcher
  }

  @Before
  fun setUp() {
    fakeRepository = FakeMealRepository()
    testDispatcher = StandardTestDispatcher()
    testDispatcherProvider = TestDispatcherProvider(testDispatcher)
    viewModel = MainScreenViewModel(
      mealRepository = fakeRepository,
      dispatcherProvider = testDispatcherProvider,
    )
  }

  @Test
  fun uiState_initiallyEmitsSuccessWithMealCount() = runTest(testDispatcher) {
    fakeRepository.logMeal(LoggedMeal(id = "1", locationName = "A", name = "Meal A", carbsGrams = 20))
    fakeRepository.logMeal(LoggedMeal(id = "2", locationName = "B", name = "Meal B", carbsGrams = 30))

    val success = viewModel.uiState.filterIsInstance<MainScreenUiState.Success>().first()
    assertEquals(2, success.mealCount)
    assertFalse(success.showClearSuccessMessage)
  }

  @Test
  fun clearAllMeals_clearsRepositoryAndShowsSuccessMessage() = runTest(testDispatcher) {
    fakeRepository.logMeal(LoggedMeal(id = "1", locationName = "A", name = "Meal A", carbsGrams = 20))
    advanceUntilIdle()

    viewModel.clearAllMeals()
    advanceUntilIdle()

    val state = viewModel.uiState.filterIsInstance<MainScreenUiState.Success>().first()
    assertEquals(0, state.mealCount)
    assertTrue(state.showClearSuccessMessage)
  }

  @Test
  fun onClearSuccessMessageDismissed_resetsFlag() = runTest(testDispatcher) {
    viewModel.clearAllMeals()
    advanceUntilIdle()

    viewModel.onClearSuccessMessageDismissed()
    advanceUntilIdle()

    val state = viewModel.uiState.filterIsInstance<MainScreenUiState.Success>().first()
    assertFalse(state.showClearSuccessMessage)
  }
}

private class FakeMealRepository : MealRepository {
  private val meals = MutableStateFlow<List<LoggedMeal>>(emptyList())

  override fun getAllMeals(limit: Int, offset: Int): Flow<List<LoggedMeal>> = meals

  override fun getMealsBetween(start: Instant, end: Instant): Flow<List<LoggedMeal>> = emptyFlow()

  override fun searchMeals(query: String): Flow<List<LoggedMeal>> = emptyFlow()

  override fun searchMealsByNameAndLocation(query: String): Flow<List<LoggedMeal>> = emptyFlow()

  override suspend fun getMealById(id: String): LoggedMeal? = meals.value.find { it.id == id }

  override fun getLocationSuggestions(query: String): Flow<List<MealLocation>> = emptyFlow()

  override fun getPastMealsForLocation(locationName: String, query: String): Flow<List<String>> = emptyFlow()

  override fun getMatchingPastEntries(
    locationName: String,
    mealName: String,
    excludeId: String,
  ): Flow<List<LoggedMeal>> = emptyFlow()

  override suspend fun updateMealNotes(id: String, notes: String) {
    meals.value = meals.value.map {
      if (it.id == id) it.copy(notes = notes) else it
    }
  }

  override suspend fun updateMealPhoto(id: String, photoUri: String?) {
    meals.value = meals.value.map {
      if (it.id == id) it.copy(photoUri = photoUri) else it
    }
  }

  override suspend fun logMeal(meal: LoggedMeal) {
    meals.value = meals.value + meal
  }

  override suspend fun deleteMeal(id: String) {
    meals.value = meals.value.filterNot { it.id == id }
  }

  override suspend fun clearAllMeals() {
    meals.value = emptyList()
  }
}
