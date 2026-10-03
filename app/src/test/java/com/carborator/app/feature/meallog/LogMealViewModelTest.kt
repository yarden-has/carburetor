package com.carburetor.app.feature.meallog

import com.carburetor.app.core.common.DispatcherProvider
import com.carburetor.app.core.data.DefaultMealRepository
import com.carburetor.app.core.model.LoggedMeal
import com.carburetor.app.core.model.MealLocation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class LogMealViewModelTest {

  private lateinit var repository: DefaultMealRepository
  private lateinit var testDispatcher: CoroutineDispatcher
  private lateinit var dispatcherProvider: DispatcherProvider
  private lateinit var viewModel: LogMealViewModel

  @Before
  fun setUp() {
    testDispatcher = StandardTestDispatcher()
    dispatcherProvider = object : DispatcherProvider {
      override val main: CoroutineDispatcher = testDispatcher
      override val io: CoroutineDispatcher = testDispatcher
      override val default: CoroutineDispatcher = testDispatcher
      override val unconfined: CoroutineDispatcher = testDispatcher
    }
    repository = DefaultMealRepository(com.carburetor.app.core.data.FakeMealDao(), dispatcherProvider)
    viewModel = LogMealViewModel(repository, dispatcherProvider)
  }

  @Test
  fun initialState_hasEmptyFieldsAndCannotSubmit() = runTest(testDispatcher) {
    val state = viewModel.uiState.value
    assertEquals("", state.locationQuery)
    assertNull(state.selectedLocation)
    assertEquals("", state.mealName)
    assertEquals("", state.carbsInput)
    assertEquals("", state.notes)
    assertFalse(state.canSubmit)
    assertFalse(state.isSaving)
  }

  @Test
  fun updateLocationQuery_updatesStateAndFuzzyMatchesSuggestions() = runTest(testDispatcher) {
    repository.logMeal(LoggedMeal(id = "1", locationName = "Chipotle Mexican Grill", name = "Burrito", carbsGrams = 45))
    repository.logMeal(LoggedMeal(id = "2", locationName = "Home Kitchen", name = "Soup", carbsGrams = 20))

    viewModel.handleAction(LogMealAction.UpdateLocationQuery("chip"))
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertEquals("chip", state.locationQuery)
    assertEquals(1, state.locationSuggestions.size)
    assertEquals("Chipotle Mexican Grill", state.locationSuggestions.first().name)
  }

  @Test
  fun selectLocation_loadsPastMealsForThatLocation() = runTest(testDispatcher) {
    repository.logMeal(LoggedMeal(id = "1", locationName = "Chipotle", name = "Burrito Bowl", carbsGrams = 50))
    repository.logMeal(LoggedMeal(id = "2", locationName = "Chipotle", name = "Salad Bowl", carbsGrams = 18))
    repository.logMeal(LoggedMeal(id = "3", locationName = "Home", name = "Scrambled Eggs", carbsGrams = 4))

    viewModel.handleAction(LogMealAction.SelectLocation(MealLocation(id = "c1", name = "Chipotle")))
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertEquals("Chipotle", state.locationQuery)
    assertEquals("Chipotle", state.selectedLocation?.name)
    assertEquals(2, state.pastMealSuggestions.size)
    assertTrue(state.pastMealSuggestions.contains("Burrito Bowl"))
    assertTrue(state.pastMealSuggestions.contains("Salad Bowl"))
  }

  @Test
  fun selectPastMeal_setsMealNameAndLeavesCarbsEmptyForClinicalSafety() = runTest(testDispatcher) {
    viewModel.handleAction(LogMealAction.SelectPastMeal("Burrito Bowl"))

    val state = viewModel.uiState.value
    assertEquals("Burrito Bowl", state.mealName)
    // CLINICAL SAFETY: carbsInput MUST stay empty so user explicitly types portion carbs!
    assertEquals("", state.carbsInput)
  }

  @Test
  fun updateCarbs_parsesAsciiAndLocalizedDigitsCorrectly() = runTest(testDispatcher) {
    viewModel.handleAction(LogMealAction.UpdateCarbs("45"))
    assertEquals("45", viewModel.uiState.value.carbsInput)
    assertTrue(viewModel.uiState.value.isValidCarbs)
    assertEquals(45, viewModel.uiState.value.parsedCarbsGrams)

    // Localized Arabic-Indic digits ٤٥ (45)
    viewModel.handleAction(LogMealAction.UpdateCarbs("٤٥"))
    assertEquals("45", viewModel.uiState.value.carbsInput)
    assertEquals(45, viewModel.uiState.value.parsedCarbsGrams)
  }

  @Test
  fun adjustCarbsBy_incrementsAndDecrementsWithZeroFloor() = runTest(testDispatcher) {
    viewModel.handleAction(LogMealAction.UpdateCarbs("40"))
    viewModel.handleAction(LogMealAction.AdjustCarbsBy(5))
    assertEquals("45", viewModel.uiState.value.carbsInput)

    viewModel.handleAction(LogMealAction.AdjustCarbsBy(10))
    assertEquals("55", viewModel.uiState.value.carbsInput)

    viewModel.handleAction(LogMealAction.AdjustCarbsBy(-60))
    assertEquals("0", viewModel.uiState.value.carbsInput)
  }

  @Test
  fun validation_canSubmitOnlyWhenRequiredFieldsAreValid() = runTest(testDispatcher) {
    assertFalse(viewModel.uiState.value.canSubmit)

    viewModel.handleAction(LogMealAction.UpdateLocationQuery("Home"))
    assertFalse(viewModel.uiState.value.canSubmit)

    viewModel.handleAction(LogMealAction.UpdateMealName("Pancakes"))
    assertFalse(viewModel.uiState.value.canSubmit)

    // Carbs must be > 0
    viewModel.handleAction(LogMealAction.UpdateCarbs("0"))
    assertFalse(viewModel.uiState.value.canSubmit)

    viewModel.handleAction(LogMealAction.UpdateCarbs("45"))
    assertTrue(viewModel.uiState.value.canSubmit)
  }

  @Test
  fun saveMeal_persistsMealToRepository() = runTest(testDispatcher) {
    viewModel.handleAction(LogMealAction.UpdateLocationQuery("Chipotle"))
    viewModel.handleAction(LogMealAction.UpdateMealName("Burrito Bowl"))
    viewModel.handleAction(LogMealAction.UpdateCarbs("52"))
    viewModel.handleAction(LogMealAction.UpdateNotes("Brown rice, black beans"))

    var mealSavedCallbackFired = false
    viewModel.handleAction(LogMealAction.SaveMeal(onSuccess = { mealSavedCallbackFired = true }))
    advanceUntilIdle()

    assertTrue(mealSavedCallbackFired)
    val savedMeals = repository.getPastMealsForLocation("Chipotle").first()
    assertEquals(listOf("Burrito Bowl"), savedMeals)
  }

  @Test
  fun rapidLocationQueries_cancelPreviousSearchJobsAndDisplayLatestResults() = runTest(testDispatcher) {
    repository.logMeal(LoggedMeal(id = "1", locationName = "Chipotle", name = "Bowl", carbsGrams = 40))
    repository.logMeal(LoggedMeal(id = "2", locationName = "Home", name = "Salad", carbsGrams = 10))

    viewModel.handleAction(LogMealAction.UpdateLocationQuery("Chi"))
    viewModel.handleAction(LogMealAction.UpdateLocationQuery("Hom"))
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertEquals("Hom", state.locationQuery)
    assertEquals(1, state.locationSuggestions.size)
    assertEquals("Home", state.locationSuggestions.first().name)
  }

  @Test
  fun updateCarbs_withInvalidInput_retainsInputAndMarksInvalid() = runTest(testDispatcher) {
    viewModel.handleAction(LogMealAction.UpdateCarbs("-5"))
    assertEquals("-5", viewModel.uiState.value.carbsInput)
    assertFalse(viewModel.uiState.value.isValidCarbs)
    assertNull(viewModel.uiState.value.parsedCarbsGrams)
    assertFalse(viewModel.uiState.value.canSubmit)
  }

  @Test
  fun updateMealName_queriesPastMealsForLocationAndExpandsDropdown() = runTest(testDispatcher) {
    repository.logMeal(LoggedMeal(id = "1", locationName = "Chipotle", name = "Burrito Bowl", carbsGrams = 50))
    repository.logMeal(LoggedMeal(id = "2", locationName = "Chipotle", name = "Salad Bowl", carbsGrams = 18))

    viewModel.handleAction(LogMealAction.SelectLocation(MealLocation(id = "c1", name = "Chipotle")))
    advanceUntilIdle()

    // Type "bur" - should fuzzy match "Burrito Bowl" and expand dropdown
    viewModel.handleAction(LogMealAction.UpdateMealName("bur"))
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertEquals("bur", state.mealName)
    assertEquals(listOf("Burrito Bowl"), state.pastMealSuggestions)
    assertTrue(state.isMealNameDropdownExpanded)
  }

  @Test
  fun updateMealName_withNoMatches_collapsesDropdown() = runTest(testDispatcher) {
    repository.logMeal(LoggedMeal(id = "1", locationName = "Chipotle", name = "Burrito Bowl", carbsGrams = 50))

    viewModel.handleAction(LogMealAction.SelectLocation(MealLocation(id = "c1", name = "Chipotle")))
    advanceUntilIdle()

    viewModel.handleAction(LogMealAction.UpdateMealName("taco"))
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertEquals("taco", state.mealName)
    assertTrue(state.pastMealSuggestions.isEmpty())
    assertFalse(state.isMealNameDropdownExpanded)
  }

  @Test
  fun datePicker_visibilityAndTimestampUpdates() = runTest(testDispatcher) {
    viewModel.handleAction(LogMealAction.SetDatePickerVisible(true))
    assertTrue(viewModel.uiState.value.isDatePickerVisible)

    val customInstant = Instant.parse("2026-09-26T10:30:00Z")
    viewModel.handleAction(LogMealAction.UpdateTimestamp(customInstant))
    assertEquals(customInstant, viewModel.uiState.value.timestamp)
    assertFalse(viewModel.uiState.value.isDatePickerVisible)
  }

  @Test
  fun saveMeal_clearsFormAndDismissesDropdowns() = runTest(testDispatcher) {
    repository.logMeal(LoggedMeal(id = "1", locationName = "Chipotle", name = "Burrito Bowl", carbsGrams = 50))
    viewModel.handleAction(LogMealAction.SelectLocation(MealLocation(id = "c1", name = "Chipotle")))
    viewModel.handleAction(LogMealAction.UpdateMealName("Burrito Bowl"))
    viewModel.handleAction(LogMealAction.UpdateCarbs("52"))
    viewModel.handleAction(LogMealAction.UpdateNotes("Extra guac"))
    viewModel.handleAction(LogMealAction.SetMealNameDropdownExpanded(true))
    advanceUntilIdle()

    var savedFired = false
    viewModel.handleAction(LogMealAction.SaveMeal(onSuccess = { savedFired = true }))
    advanceUntilIdle()

    assertTrue(savedFired)
    val state = viewModel.uiState.value
    assertEquals("", state.locationQuery)
    assertNull(state.selectedLocation)
    assertEquals("", state.mealName)
    assertEquals("", state.carbsInput)
    assertEquals("", state.notes)
    assertFalse(state.isMealNameDropdownExpanded)
    assertFalse(state.isLocationDropdownExpanded)
    assertFalse(state.isSaving)
  }

  @Test
  fun reset_clearsAllStateAndDismissesDropdowns() = runTest(testDispatcher) {
    viewModel.handleAction(LogMealAction.UpdateLocationQuery("Chipotle"))
    viewModel.handleAction(LogMealAction.UpdateMealName("Tacos"))
    viewModel.handleAction(LogMealAction.UpdateCarbs("35"))
    viewModel.handleAction(LogMealAction.UpdateNotes("Mild salsa"))
    viewModel.handleAction(LogMealAction.SetMealNameDropdownExpanded(true))
    viewModel.handleAction(LogMealAction.SetDatePickerVisible(true))

    viewModel.handleAction(LogMealAction.Reset)

    val state = viewModel.uiState.value
    assertEquals("", state.locationQuery)
    assertNull(state.selectedLocation)
    assertEquals("", state.mealName)
    assertEquals("", state.carbsInput)
    assertEquals("", state.notes)
    assertFalse(state.isMealNameDropdownExpanded)
    assertFalse(state.isLocationDropdownExpanded)
    assertFalse(state.isDatePickerVisible)
  }

  @Test
  fun updatingCarbsOrNotes_dismissesMealNameDropdown() = runTest(testDispatcher) {
    repository.logMeal(LoggedMeal(id = "1", locationName = "Chipotle", name = "Burrito Bowl", carbsGrams = 50))
    viewModel.handleAction(LogMealAction.SelectLocation(MealLocation(id = "c1", name = "Chipotle")))
    viewModel.handleAction(LogMealAction.SetMealNameDropdownExpanded(true))
    advanceUntilIdle()
    assertTrue(viewModel.uiState.value.isMealNameDropdownExpanded)

    viewModel.handleAction(LogMealAction.UpdateCarbs("40"))
    assertFalse(viewModel.uiState.value.isMealNameDropdownExpanded)

    viewModel.handleAction(LogMealAction.SetMealNameDropdownExpanded(true))
    advanceUntilIdle()
    assertTrue(viewModel.uiState.value.isMealNameDropdownExpanded)

    viewModel.handleAction(LogMealAction.UpdateNotes("Some notes"))
    assertFalse(viewModel.uiState.value.isMealNameDropdownExpanded)
  }

  @Test
  fun toggleExtendedBolus_togglesEnabledFlag() = runTest(testDispatcher) {
    assertFalse(viewModel.uiState.value.isExtendedBolusEnabled)
    viewModel.handleAction(LogMealAction.ToggleExtendedBolus)
    assertTrue(viewModel.uiState.value.isExtendedBolusEnabled)
    viewModel.handleAction(LogMealAction.ToggleExtendedBolus)
    assertFalse(viewModel.uiState.value.isExtendedBolusEnabled)
  }

  @Test
  fun updateNowPercentage_recalculatesExtendedPercentage() = runTest(testDispatcher) {
    viewModel.handleAction(LogMealAction.UpdateNowPercentage("70"))
    assertEquals("70", viewModel.uiState.value.nowPercentageInput)
    assertEquals("30", viewModel.uiState.value.extendedPercentageInput)
    assertEquals(70, viewModel.uiState.value.parsedNowPercentage)
    assertEquals(30, viewModel.uiState.value.parsedExtendedPercentage)
    assertTrue(viewModel.uiState.value.isValidExtendedBolus)
  }

  @Test
  fun updateExtendedPercentage_recalculatesNowPercentage() = runTest(testDispatcher) {
    viewModel.handleAction(LogMealAction.UpdateExtendedPercentage("25"))
    assertEquals("75", viewModel.uiState.value.nowPercentageInput)
    assertEquals("25", viewModel.uiState.value.extendedPercentageInput)
    assertEquals(75, viewModel.uiState.value.parsedNowPercentage)
    assertEquals(25, viewModel.uiState.value.parsedExtendedPercentage)
    assertTrue(viewModel.uiState.value.isValidExtendedBolus)
  }

  @Test
  fun adjustNowPercentage_clampsBetween0And100() = runTest(testDispatcher) {
    viewModel.handleAction(LogMealAction.UpdateNowPercentage("95"))
    viewModel.handleAction(LogMealAction.AdjustNowPercentage(10))
    assertEquals("100", viewModel.uiState.value.nowPercentageInput)
    assertEquals("0", viewModel.uiState.value.extendedPercentageInput)

    viewModel.handleAction(LogMealAction.AdjustNowPercentage(-120))
    assertEquals("0", viewModel.uiState.value.nowPercentageInput)
    assertEquals("100", viewModel.uiState.value.extendedPercentageInput)
  }

  @Test
  fun adjustDuration_clampsBetween30And360Minutes() = runTest(testDispatcher) {
    assertEquals(120, viewModel.uiState.value.durationMinutes) // default 2h

    viewModel.handleAction(LogMealAction.AdjustDuration(30))
    assertEquals(150, viewModel.uiState.value.durationMinutes)

    viewModel.handleAction(LogMealAction.AdjustDuration(300))
    assertEquals(360, viewModel.uiState.value.durationMinutes) // clamped to 6h (360m)

    viewModel.handleAction(LogMealAction.AdjustDuration(-500))
    assertEquals(30, viewModel.uiState.value.durationMinutes) // clamped to 30m
  }

  @Test
  fun canSubmit_requiresValidExtendedBolusWhenEnabled() = runTest(testDispatcher) {
    viewModel.handleAction(LogMealAction.UpdateLocationQuery("Chipotle"))
    viewModel.handleAction(LogMealAction.UpdateMealName("Bowl"))
    viewModel.handleAction(LogMealAction.UpdateCarbs("50"))
    assertTrue(viewModel.uiState.value.canSubmit)

    viewModel.handleAction(LogMealAction.ToggleExtendedBolus)
    assertTrue(viewModel.uiState.value.canSubmit) // default 60/40 is valid

    viewModel.handleAction(LogMealAction.UpdateNowPercentage("abc"))
    assertFalse(viewModel.uiState.value.canSubmit)

    viewModel.handleAction(LogMealAction.UpdateNowPercentage("50"))
    assertTrue(viewModel.uiState.value.canSubmit)
  }

  @Test
  fun setPhotoUri_updatesState() {
    viewModel.handleAction(LogMealAction.SetPhotoUri("content://meal_photo.jpg"))
    assertEquals("content://meal_photo.jpg", viewModel.uiState.value.photoUri)
  }

  @Test
  fun removePhoto_clearsState() {
    viewModel.handleAction(LogMealAction.SetPhotoUri("content://meal_photo.jpg"))
    viewModel.handleAction(LogMealAction.RemovePhoto)
    assertNull(viewModel.uiState.value.photoUri)
  }

  @Test
  fun canSubmit_isTrueWithoutPhotoWhenRequiredFieldsPresent() {
    viewModel.handleAction(LogMealAction.UpdateLocationQuery("Chipotle"))
    viewModel.handleAction(LogMealAction.UpdateMealName("Bowl"))
    viewModel.handleAction(LogMealAction.UpdateCarbs("45"))
    assertNull(viewModel.uiState.value.photoUri)
    assertTrue(viewModel.uiState.value.canSubmit)
  }

  @Test
  fun saveMeal_withExtendedBolus_persistsExtendedBolusInMeal() = runTest(testDispatcher) {
    viewModel.handleAction(LogMealAction.UpdateLocationQuery("Chipotle"))
    viewModel.handleAction(LogMealAction.UpdateMealName("Bowl"))
    viewModel.handleAction(LogMealAction.UpdateCarbs("50"))
    viewModel.handleAction(LogMealAction.ToggleExtendedBolus)
    viewModel.handleAction(LogMealAction.UpdateNowPercentage("60"))
    viewModel.handleAction(LogMealAction.AdjustDuration(60)) // 120 + 60 = 180 min (3h)

    var saved = false
    viewModel.handleAction(LogMealAction.SaveMeal(onSuccess = { saved = true }))
    advanceUntilIdle()

    assertTrue(saved)
    val meals = repository.getAllMeals().first()
    assertEquals(1, meals.size)
    val meal = meals.first()
    assertEquals(50, meal.carbsGrams)
    org.junit.Assert.assertNotNull(meal.extendedBolus)
    assertEquals(60, meal.extendedBolus?.nowPercentage)
    assertEquals(40, meal.extendedBolus?.extendedPercentage)
    assertEquals(180, meal.extendedBolus?.durationMinutes)
  }

  @Test
  fun saveMeal_persistsPhotoUriWhenPresent() = runTest(testDispatcher) {
    viewModel.handleAction(LogMealAction.UpdateLocationQuery("Chipotle"))
    viewModel.handleAction(LogMealAction.UpdateMealName("Bowl"))
    viewModel.handleAction(LogMealAction.UpdateCarbs("45"))
    viewModel.handleAction(LogMealAction.SetPhotoUri("content://meal_photo.jpg"))

    var saved = false
    viewModel.handleAction(LogMealAction.SaveMeal(onSuccess = { saved = true }))
    advanceUntilIdle()

    assertTrue(saved)
    val meals = repository.getAllMeals().first()
    assertEquals(1, meals.size)
    assertEquals("content://meal_photo.jpg", meals[0].photoUri)
  }

  @Test
  fun saveMeal_withoutExtendedBolus_savesMealWithNullExtendedBolus() = runTest(testDispatcher) {
    viewModel.handleAction(LogMealAction.UpdateLocationQuery("Chipotle"))
    viewModel.handleAction(LogMealAction.UpdateMealName("Bowl"))
    viewModel.handleAction(LogMealAction.UpdateCarbs("50"))

    var saved = false
    viewModel.handleAction(LogMealAction.SaveMeal(onSuccess = { saved = true }))
    advanceUntilIdle()

    assertTrue(saved)
    val meals = repository.getAllMeals().first()
    assertEquals(1, meals.size)
    assertNull(meals.first().extendedBolus)
  }

  @Test
  fun reset_clearsPhotoUri() = runTest(testDispatcher) {
    viewModel.handleAction(LogMealAction.SetPhotoUri("content://meal_photo.jpg"))
    assertEquals("content://meal_photo.jpg", viewModel.uiState.value.photoUri)
    viewModel.handleAction(LogMealAction.Reset)
    assertNull(viewModel.uiState.value.photoUri)
  }
}

