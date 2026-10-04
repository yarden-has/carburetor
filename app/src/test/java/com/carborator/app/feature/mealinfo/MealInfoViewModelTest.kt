package com.carburetor.app.feature.mealinfo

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
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Duration
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MealInfoViewModelTest {

  private lateinit var fakeDao: FakeMealDao
  private lateinit var repository: DefaultMealRepository
  private lateinit var testDispatcher: CoroutineDispatcher
  private lateinit var dispatcherProvider: DispatcherProvider
  private val fixedNow: Instant = Instant.parse("2026-09-27T12:00:00Z")

  @Before
  fun setUp() {
    testDispatcher = StandardTestDispatcher()
    Dispatchers.setMain(testDispatcher)
    dispatcherProvider = object : DispatcherProvider {
      override val main: CoroutineDispatcher = testDispatcher
      override val io: CoroutineDispatcher = testDispatcher
      override val default: CoroutineDispatcher = testDispatcher
      override val unconfined: CoroutineDispatcher = testDispatcher
    }
    fakeDao = FakeMealDao()
    repository = DefaultMealRepository(fakeDao, dispatcherProvider)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun loadMeal_nonExistentId_emitsNotFound() = runTest(testDispatcher) {
    val viewModel = MealInfoViewModel(
      mealId = "non-existent-id",
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    assertEquals(MealInfoUiState.NotFound, viewModel.uiState.value)
    collectJob.cancel()
  }

  @Test
  fun loadMeal_existingActiveMeal_emitsSuccessWithActiveTrue() = runTest(testDispatcher) {
    val meal = LoggedMeal(
      id = "m1",
      locationName = "Sweetgreen",
      name = "Kale Caesar",
      carbsGrams = 28,
      notes = "Extra dressing",
      timestamp = fixedNow.minus(Duration.ofHours(2)),
    )
    repository.logMeal(meal)

    val viewModel = MealInfoViewModel(
      mealId = "m1",
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertTrue(state is MealInfoUiState.Success)
    val success = state as MealInfoUiState.Success
    assertEquals("Kale Caesar", success.meal.name)
    assertEquals("Extra dressing", success.notesInput)
    assertTrue(success.isActive)
    assertFalse(success.isNotesDirty)
    assertFalse(success.isSavingNotes)

    collectJob.cancel()
  }

  @Test
  fun updateNotes_setsDirtyTrue_andSavePersistsToRepository() = runTest(testDispatcher) {
    val meal = LoggedMeal(
      id = "m1",
      locationName = "Sweetgreen",
      name = "Kale Caesar",
      carbsGrams = 28,
      notes = "Initial notes",
      timestamp = fixedNow.minus(Duration.ofHours(1)),
    )
    repository.logMeal(meal)

    val viewModel = MealInfoViewModel(
      mealId = "m1",
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    // Edit notes
    viewModel.handleAction(MealInfoAction.UpdateNotes("Updated notes with avocado"))
    advanceUntilIdle()

    var state = viewModel.uiState.value as MealInfoUiState.Success
    assertEquals("Updated notes with avocado", state.notesInput)
    assertTrue(state.isNotesDirty)

    // Save notes
    viewModel.handleAction(MealInfoAction.SaveNotes)
    advanceUntilIdle()

    state = viewModel.uiState.value as MealInfoUiState.Success
    assertFalse(state.isNotesDirty)
    assertEquals("Updated notes with avocado", state.meal.notes)

    // Verify persisted in repository
    val updatedFromRepo = repository.getMealById("m1")
    assertEquals("Updated notes with avocado", updatedFromRepo?.notes)

    collectJob.cancel()
  }

  @Test
  fun relatedPastEntries_fetchesMatchingLocationAndName_excludingCurrentId() = runTest(testDispatcher) {
    val currentMeal = LoggedMeal(
      id = "current",
      locationName = "Chipotle",
      name = "Burrito Bowl",
      carbsGrams = 50,
      timestamp = fixedNow.minus(Duration.ofHours(1)),
    )
    val pastSameMeal1 = LoggedMeal(
      id = "past1",
      locationName = "Chipotle",
      name = "Burrito Bowl",
      carbsGrams = 52,
      timestamp = fixedNow.minus(Duration.ofDays(5)),
    )
    val pastSameMeal2 = LoggedMeal(
      id = "past2",
      locationName = "Chipotle",
      name = "Burrito Bowl",
      carbsGrams = 48,
      timestamp = fixedNow.minus(Duration.ofDays(10)),
    )
    val differentMeal = LoggedMeal(
      id = "diff",
      locationName = "Chipotle",
      name = "Tacos",
      carbsGrams = 35,
      timestamp = fixedNow.minus(Duration.ofDays(2)),
    )

    repository.logMeal(currentMeal)
    repository.logMeal(pastSameMeal1)
    repository.logMeal(pastSameMeal2)
    repository.logMeal(differentMeal)

    val viewModel = MealInfoViewModel(
      mealId = "current",
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    val state = viewModel.uiState.value as MealInfoUiState.Success
    assertEquals(2, state.relatedPastEntries.size)
    assertTrue(state.relatedPastEntries.none { it.id == "current" })
    assertTrue(state.relatedPastEntries.none { it.name == "Tacos" })
    assertEquals(listOf("past1", "past2"), state.relatedPastEntries.map { it.id })

    collectJob.cancel()
  }

  @Test
  fun loadMeal_withExtendedBolus_emitsSuccessWithExtendedBolus() = runTest(testDispatcher) {
    val meal = LoggedMeal(
      id = "ext-info",
      locationName = "Chipotle",
      name = "Burrito Bowl",
      carbsGrams = 55,
      timestamp = fixedNow.minus(Duration.ofHours(1)),
      extendedBolus = com.carburetor.app.core.model.ExtendedBolus(
        nowPercentage = 70,
        extendedPercentage = 30,
        durationMinutes = 90,
      ),
    )
    repository.logMeal(meal)

    val viewModel = MealInfoViewModel(
      mealId = "ext-info",
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    val state = viewModel.uiState.value as MealInfoUiState.Success
    org.junit.Assert.assertNotNull(state.meal.extendedBolus)
    assertEquals(70, state.meal.extendedBolus?.nowPercentage)
    assertEquals(30, state.meal.extendedBolus?.extendedPercentage)
    assertEquals(90, state.meal.extendedBolus?.durationMinutes)

    collectJob.cancel()
  }

  @Test
  fun updatePhoto_whenMealIsActive_persistsToRepository() = runTest(testDispatcher) {
    val meal = LoggedMeal(
      id = "m_active",
      locationName = "Chipotle",
      name = "Bowl",
      carbsGrams = 45,
      timestamp = fixedNow.minus(Duration.ofHours(1)),
    )
    repository.logMeal(meal)

    val viewModel = MealInfoViewModel(
      mealId = "m_active",
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    viewModel.handleAction(MealInfoAction.UpdatePhoto("content://new_photo.jpg"))
    advanceUntilIdle()

    val state = viewModel.uiState.value as MealInfoUiState.Success
    assertEquals("content://new_photo.jpg", state.meal.photoUri)
    assertEquals("content://new_photo.jpg", repository.getMealById("m_active")?.photoUri)
    collectJob.cancel()
  }

  @Test
  fun updatePhoto_whenMealIsInactive_doesNotUpdate() = runTest(testDispatcher) {
    val meal = LoggedMeal(
      id = "m_inactive",
      locationName = "Chipotle",
      name = "Bowl",
      carbsGrams = 45,
      timestamp = fixedNow.minus(Duration.ofHours(24)),
      photoUri = "content://orig.jpg",
    )
    repository.logMeal(meal)

    val viewModel = MealInfoViewModel(
      mealId = "m_inactive",
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    viewModel.handleAction(MealInfoAction.UpdatePhoto("content://attempted.jpg"))
    advanceUntilIdle()

    val state = viewModel.uiState.value as MealInfoUiState.Success
    assertEquals("content://orig.jpg", state.meal.photoUri)
    assertEquals("content://orig.jpg", repository.getMealById("m_inactive")?.photoUri)
    collectJob.cancel()
  }

  @Test
  fun removePhoto_whenMealIsActive_clearsPhoto() = runTest(testDispatcher) {
    val meal = LoggedMeal(
      id = "m_active_remove",
      locationName = "Chipotle",
      name = "Bowl",
      carbsGrams = 45,
      timestamp = fixedNow.minus(Duration.ofHours(1)),
      photoUri = "content://photo.jpg",
    )
    repository.logMeal(meal)

    val viewModel = MealInfoViewModel(
      mealId = "m_active_remove",
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    viewModel.handleAction(MealInfoAction.RemovePhoto)
    advanceUntilIdle()

    val state = viewModel.uiState.value as MealInfoUiState.Success
    assertEquals(null, state.meal.photoUri)
    assertEquals(null, repository.getMealById("m_active_remove")?.photoUri)
    collectJob.cancel()
  }

  @Test
  fun removePhoto_whenMealIsInactive_doesNotRemove() = runTest(testDispatcher) {
    val meal = LoggedMeal(
      id = "m_inactive_remove",
      locationName = "Chipotle",
      name = "Bowl",
      carbsGrams = 45,
      timestamp = fixedNow.minus(Duration.ofHours(24)),
      photoUri = "content://orig.jpg",
    )
    repository.logMeal(meal)

    val viewModel = MealInfoViewModel(
      mealId = "m_inactive_remove",
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    viewModel.handleAction(MealInfoAction.RemovePhoto)
    advanceUntilIdle()

    val state = viewModel.uiState.value as MealInfoUiState.Success
    assertEquals("content://orig.jpg", state.meal.photoUri)
    assertEquals("content://orig.jpg", repository.getMealById("m_inactive_remove")?.photoUri)
    collectJob.cancel()
  }

  @Test
  fun handleAction_deleteMeal_deletesFromRepositoryAndInvokesOnSuccess() = runTest(testDispatcher) {
    val meal = LoggedMeal(
      id = "meal-to-delete",
      locationName = "Sweetgreen",
      name = "Kale Caesar",
      carbsGrams = 28,
      notes = "No onions",
      timestamp = fixedNow.minus(Duration.ofHours(2)),
    )
    repository.logMeal(meal)

    val viewModel = MealInfoViewModel(
      mealId = "meal-to-delete",
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    assertTrue(viewModel.uiState.value is MealInfoUiState.Success)

    var successCallbackInvoked = false
    viewModel.handleAction(MealInfoAction.DeleteMeal(onSuccess = { successCallbackInvoked = true }))
    advanceUntilIdle()

    assertTrue("onSuccess callback should be invoked", successCallbackInvoked)
    val deletedMeal = repository.getMealById("meal-to-delete")
    org.junit.Assert.assertNull("Meal should be deleted from repository", deletedMeal)

    collectJob.cancel()
  }

  @Test
  fun handleAction_deleteMeal_whenNotFound_doesNotInvokeOnSuccess() = runTest(testDispatcher) {
    val viewModel = MealInfoViewModel(
      mealId = "non-existent",
      mealRepository = repository,
      dispatcherProvider = dispatcherProvider,
      clock = { fixedNow },
    )
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.uiState.collect()
    }
    advanceUntilIdle()

    assertEquals(MealInfoUiState.NotFound, viewModel.uiState.value)

    var successCallbackInvoked = false
    viewModel.handleAction(MealInfoAction.DeleteMeal(onSuccess = { successCallbackInvoked = true }))
    advanceUntilIdle()

    assertFalse("onSuccess callback should not be invoked when not found", successCallbackInvoked)

    collectJob.cancel()
  }
}

