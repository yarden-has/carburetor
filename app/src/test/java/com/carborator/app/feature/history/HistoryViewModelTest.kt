package com.carburetor.app.feature.history

import com.carburetor.app.core.common.DispatcherProvider
import com.carburetor.app.core.data.DefaultMealRepository
import com.carburetor.app.core.data.FakeMealDao
import com.carburetor.app.core.model.LoggedMeal
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Duration
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

  private lateinit var fakeDao: FakeMealDao
  private lateinit var repository: DefaultMealRepository
  private lateinit var testDispatcher: CoroutineDispatcher
  private lateinit var dispatcherProvider: DispatcherProvider
  private val fixedNow: Instant = Instant.parse("2026-09-27T12:00:00Z")

  @Before
  fun setUp() {
    testDispatcher = StandardTestDispatcher()
    dispatcherProvider = object : DispatcherProvider {
      override val main: CoroutineDispatcher = testDispatcher
      override val io: CoroutineDispatcher = testDispatcher
      override val default: CoroutineDispatcher = testDispatcher
      override val unconfined: CoroutineDispatcher = testDispatcher
    }
    fakeDao = FakeMealDao()
    repository = DefaultMealRepository(fakeDao, dispatcherProvider)
  }

  @Test
  fun initialState_loadsMealsAndEmitsSuccess() = runTest(testDispatcher) {
    val meal = LoggedMeal(
      id = "1",
      locationName = "Sweetgreen",
      name = "Kale Caesar",
      carbsGrams = 25,
      timestamp = fixedNow.minus(Duration.ofHours(2)),
    )
    repository.logMeal(meal)

    val viewModel = HistoryViewModel(
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }

    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertTrue(state is HistoryUiState.Success)
    val successState = state as HistoryUiState.Success
    assertEquals(1, successState.meals.size)
    assertEquals("Kale Caesar", successState.meals[0].meal.name)
    assertTrue(successState.meals[0].isActive)

    collectJob.cancel()
  }

  @Test
  fun activeStatus_trueWithin12Hours_falseWhenOlderThan12Hours() = runTest(testDispatcher) {
    val activeMeal = LoggedMeal(
      id = "1",
      locationName = "Chipotle",
      name = "Burrito Bowl",
      carbsGrams = 50,
      timestamp = fixedNow.minus(Duration.ofHours(3)),
    )
    val inactiveMeal = LoggedMeal(
      id = "2",
      locationName = "Home",
      name = "Oatmeal",
      carbsGrams = 40,
      timestamp = fixedNow.minus(Duration.ofHours(13)),
    )
    repository.logMeal(activeMeal)
    repository.logMeal(inactiveMeal)

    val viewModel = HistoryViewModel(
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }

    advanceUntilIdle()

    val state = viewModel.uiState.value as HistoryUiState.Success
    assertEquals(2, state.meals.size)

    val activeItem = state.meals.first { it.meal.id == "1" }
    val inactiveItem = state.meals.first { it.meal.id == "2" }

    assertTrue(activeItem.isActive)
    assertFalse(inactiveItem.isActive)

    collectJob.cancel()
  }

  @Test
  fun searchQuery_filtersLiveByNameOrLocation() = runTest(testDispatcher) {
    val meal1 = LoggedMeal(
      id = "1",
      locationName = "Sweetgreen",
      name = "Harvest Bowl",
      carbsGrams = 45,
      timestamp = fixedNow.minus(Duration.ofHours(1)),
    )
    val meal2 = LoggedMeal(
      id = "2",
      locationName = "Chipotle",
      name = "Steak Salad",
      carbsGrams = 20,
      timestamp = fixedNow.minus(Duration.ofHours(2)),
    )
    repository.logMeal(meal1)
    repository.logMeal(meal2)

    val viewModel = HistoryViewModel(
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    // Filter by location
    viewModel.handleAction(HistoryAction.UpdateSearchQuery("sweet"))
    advanceTimeBy(300)
    advanceUntilIdle()

    var state = viewModel.uiState.value as HistoryUiState.Success
    assertEquals(1, state.meals.size)
    assertEquals("Harvest Bowl", state.meals[0].meal.name)

    // Filter by name
    viewModel.handleAction(HistoryAction.UpdateSearchQuery("steak"))
    advanceTimeBy(300)
    advanceUntilIdle()

    state = viewModel.uiState.value as HistoryUiState.Success
    assertEquals(1, state.meals.size)
    assertEquals("Steak Salad", state.meals[0].meal.name)

    // Clear search
    viewModel.handleAction(HistoryAction.ClearSearchQuery)
    advanceTimeBy(300)
    advanceUntilIdle()

    state = viewModel.uiState.value as HistoryUiState.Success
    assertEquals(2, state.meals.size)

    collectJob.cancel()
  }

  @Test
  fun searchQuery_emitsImmediatelyWithoutDebounce() = runTest(testDispatcher) {
    val viewModel = HistoryViewModel(
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )

    assertEquals("", viewModel.searchQuery.value)

    viewModel.handleAction(HistoryAction.UpdateSearchQuery("pasta"))
    assertEquals("pasta", viewModel.searchQuery.value)

    viewModel.handleAction(HistoryAction.ClearSearchQuery)
    assertEquals("", viewModel.searchQuery.value)
  }

  @Test
  fun clearAllMeals_deletesAllMealsFromRepository() = runTest(testDispatcher) {
    val meal = LoggedMeal(
      id = "1",
      locationName = "Sweetgreen",
      name = "Kale Caesar",
      carbsGrams = 25,
      timestamp = fixedNow,
    )
    repository.logMeal(meal)

    val viewModel = HistoryViewModel(
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    var state = viewModel.uiState.value as HistoryUiState.Success
    assertEquals(1, state.meals.size)

    viewModel.handleAction(HistoryAction.ClearAllMeals)
    advanceUntilIdle()

    state = viewModel.uiState.value as HistoryUiState.Success
    assertEquals(0, state.meals.size)

    collectJob.cancel()
  }

  @Test
  fun meals_withExtendedBolus_emittedWithExtendedBolus() = runTest(testDispatcher) {
    val meal = LoggedMeal(
      id = "ext-1",
      locationName = "Pizzeria",
      name = "Pepperoni Pizza",
      carbsGrams = 60,
      timestamp = fixedNow,
      extendedBolus = com.carburetor.app.core.model.ExtendedBolus(
        nowPercentage = 50,
        extendedPercentage = 50,
        durationMinutes = 180,
      ),
    )
    repository.logMeal(meal)

    val viewModel = HistoryViewModel(
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    val state = viewModel.uiState.value as HistoryUiState.Success
    assertEquals(1, state.meals.size)
    val item = state.meals.first()
    org.junit.Assert.assertNotNull(item.meal.extendedBolus)
    assertEquals(50, item.meal.extendedBolus?.nowPercentage)
    assertEquals(50, item.meal.extendedBolus?.extendedPercentage)
    assertEquals(180, item.meal.extendedBolus?.durationMinutes)

    collectJob.cancel()
  }
}

