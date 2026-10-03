package com.carburetor.app.feature.meallog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carburetor.app.core.common.DispatcherProvider
import com.carburetor.app.core.data.MealRepository
import com.carburetor.app.core.model.LoggedMeal
import com.carburetor.app.core.model.MealLocation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.UUID

class LogMealViewModel(
  private val mealRepository: MealRepository,
  private val dispatcherProvider: DispatcherProvider,
) : ViewModel() {

  private val _uiState = MutableStateFlow(LogMealUiState())
  val uiState: StateFlow<LogMealUiState> = _uiState.asStateFlow()

  fun handleAction(action: LogMealAction) {
    when (action) {
      is LogMealAction.UpdateLocationQuery -> {
        val updatedLocation = if (_uiState.value.selectedLocation?.name == action.query) _uiState.value.selectedLocation else null
        _uiState.update {
          it.copy(
            locationQuery = action.query,
            selectedLocation = updatedLocation,
            isLocationDropdownExpanded = action.query.isNotBlank(),
          )
        }
        observeLocationSuggestions(action.query)
        val currentLocation = updatedLocation?.name ?: action.query.trim()
        observePastMeals(currentLocation, _uiState.value.mealName)
      }

      is LogMealAction.SelectLocation -> {
        _uiState.update {
          it.copy(
            locationQuery = action.location.name,
            selectedLocation = action.location,
            isLocationDropdownExpanded = false,
          )
        }
        observePastMeals(action.location.name, _uiState.value.mealName)
      }

      is LogMealAction.ClearLocation -> {
        locationSearchJob?.cancel()
        pastMealsJob?.cancel()
        _uiState.update {
          it.copy(
            locationQuery = "",
            selectedLocation = null,
            locationSuggestions = emptyList(),
            pastMealSuggestions = emptyList(),
            isLocationDropdownExpanded = false,
            isMealNameDropdownExpanded = false,
          )
        }
      }

      is LogMealAction.SetLocationDropdownExpanded -> {
        _uiState.update { it.copy(isLocationDropdownExpanded = action.expanded) }
      }

      is LogMealAction.UpdateMealName -> {
        _uiState.update { it.copy(mealName = action.name) }
        val currentLocation = _uiState.value.selectedLocation?.name ?: _uiState.value.locationQuery.trim()
        observePastMeals(currentLocation, action.name)
      }

      is LogMealAction.SelectPastMeal -> {
        // CLINICAL SAFETY: Only update meal name; carbsInput remains untouched/empty!
        _uiState.update { it.copy(mealName = action.name, isMealNameDropdownExpanded = false) }
      }

      is LogMealAction.SetMealNameDropdownExpanded -> {
        _uiState.update { it.copy(isMealNameDropdownExpanded = action.expanded) }
        if (action.expanded) {
          val currentLocation = _uiState.value.selectedLocation?.name ?: _uiState.value.locationQuery.trim()
          observePastMeals(currentLocation, _uiState.value.mealName)
        }
      }

      is LogMealAction.UpdateCarbs -> {
        val normalized = normalizeDigits(action.input)
        _uiState.update { it.copy(carbsInput = normalized, isMealNameDropdownExpanded = false) }
      }

      is LogMealAction.AdjustCarbsBy -> {
        _uiState.update { state ->
          val current = state.parsedCarbsGrams ?: 0
          val updated = maxOf(0, current + action.delta)
          state.copy(carbsInput = updated.toString(), isMealNameDropdownExpanded = false)
        }
      }

      is LogMealAction.UpdateNotes -> {
        _uiState.update { it.copy(notes = action.notes, isMealNameDropdownExpanded = false) }
      }

      is LogMealAction.UpdateTimestamp -> {
        _uiState.update { it.copy(timestamp = action.timestamp, isDatePickerVisible = false) }
      }

      is LogMealAction.SetDatePickerVisible -> {
        _uiState.update { it.copy(isDatePickerVisible = action.visible) }
      }

      is LogMealAction.ToggleExtendedBolus -> {
        _uiState.update { it.copy(isExtendedBolusEnabled = !it.isExtendedBolusEnabled) }
      }

      is LogMealAction.UpdateNowPercentage -> {
        val normalized = normalizeDigits(action.input)
        val parsed = LogMealUiState.parsePercentage(normalized)
        val updatedExt = if (parsed != null && parsed in 0..100) {
          (100 - parsed).toString()
        } else {
          _uiState.value.extendedPercentageInput
        }
        _uiState.update {
          it.copy(
            nowPercentageInput = normalized,
            extendedPercentageInput = updatedExt,
          )
        }
      }

      is LogMealAction.UpdateExtendedPercentage -> {
        val normalized = normalizeDigits(action.input)
        val parsed = LogMealUiState.parsePercentage(normalized)
        val updatedNow = if (parsed != null && parsed in 0..100) {
          (100 - parsed).toString()
        } else {
          _uiState.value.nowPercentageInput
        }
        _uiState.update {
          it.copy(
            nowPercentageInput = updatedNow,
            extendedPercentageInput = normalized,
          )
        }
      }

      is LogMealAction.AdjustNowPercentage -> {
        _uiState.update { state ->
          val currentNow = state.parsedNowPercentage ?: 50
          val newNow = (currentNow + action.delta).coerceIn(0, 100)
          val newExt = 100 - newNow
          state.copy(
            nowPercentageInput = newNow.toString(),
            extendedPercentageInput = newExt.toString(),
          )
        }
      }

      is LogMealAction.AdjustExtendedPercentage -> {
        _uiState.update { state ->
          val currentExt = state.parsedExtendedPercentage ?: 50
          val newExt = (currentExt + action.delta).coerceIn(0, 100)
          val newNow = 100 - newExt
          state.copy(
            nowPercentageInput = newNow.toString(),
            extendedPercentageInput = newExt.toString(),
          )
        }
      }

      is LogMealAction.AdjustDuration -> {
        _uiState.update { state ->
          val newDuration = (state.durationMinutes + action.deltaMinutes).coerceIn(30, 360)
          state.copy(durationMinutes = newDuration)
        }
      }

      is LogMealAction.SetPhotoUri -> {
        _uiState.update { it.copy(photoUri = action.uri) }
      }

      is LogMealAction.RemovePhoto -> {
        _uiState.update { it.copy(photoUri = null) }
      }

      is LogMealAction.DismissDropdowns -> {
        _uiState.update { it.copy(isLocationDropdownExpanded = false, isMealNameDropdownExpanded = false) }
      }

      is LogMealAction.Reset -> {
        locationSearchJob?.cancel()
        pastMealsJob?.cancel()
        _uiState.value = LogMealUiState(timestamp = Instant.now())
      }

      is LogMealAction.SaveMeal -> {
        val state = _uiState.value
        val carbs = state.parsedCarbsGrams
        if (state.canSubmit && carbs != null) {
          viewModelScope.launch(dispatcherProvider.io) {
            _uiState.update {
              it.copy(
                isSaving = true,
                isMealNameDropdownExpanded = false,
                isLocationDropdownExpanded = false,
              )
            }
            locationSearchJob?.cancel()
            pastMealsJob?.cancel()

            val bolus = if (state.isExtendedBolusEnabled && state.isValidExtendedBolus) {
              com.carburetor.app.core.model.ExtendedBolus(
                nowPercentage = state.parsedNowPercentage!!,
                extendedPercentage = state.parsedExtendedPercentage!!,
                durationMinutes = state.durationMinutes,
              )
            } else {
              null
            }

            val meal = LoggedMeal(
              id = UUID.randomUUID().toString(),
              locationName = state.locationQuery.trim(),
              name = state.mealName.trim(),
              carbsGrams = carbs,
              notes = state.notes.trim(),
              timestamp = state.timestamp,
              extendedBolus = bolus,
              photoUri = state.photoUri,
            )
            mealRepository.logMeal(meal)

            withContext(dispatcherProvider.main) {
              _uiState.value = LogMealUiState(timestamp = Instant.now())
              action.onSuccess()
            }
          }
        }
      }

    }
  }

  private var locationSearchJob: kotlinx.coroutines.Job? = null
  private var pastMealsJob: kotlinx.coroutines.Job? = null

  private fun observeLocationSuggestions(query: String) {
    locationSearchJob?.cancel()
    if (query.isBlank()) {
      _uiState.update { it.copy(locationSuggestions = emptyList()) }
      return
    }
    locationSearchJob = viewModelScope.launch(dispatcherProvider.io) {
      mealRepository.getLocationSuggestions(query).collectLatest { suggestions ->
        _uiState.update { it.copy(locationSuggestions = suggestions) }
      }
    }
  }

  private fun observePastMeals(locationName: String, query: String = "") {
    pastMealsJob?.cancel()
    if (locationName.isBlank()) {
      _uiState.update { it.copy(pastMealSuggestions = emptyList(), isMealNameDropdownExpanded = false) }
      return
    }
    pastMealsJob = viewModelScope.launch(dispatcherProvider.io) {
      mealRepository.getPastMealsForLocation(locationName, query).collectLatest { pastMeals ->
        _uiState.update { current ->
          current.copy(
            pastMealSuggestions = pastMeals,
            isMealNameDropdownExpanded = if (query.isNotBlank()) pastMeals.isNotEmpty() else current.isMealNameDropdownExpanded,
          )
        }
      }
    }
  }

  private fun normalizeDigits(input: String): String {
    return buildString {
      for (char in input) {
        val digitValue = Character.getNumericValue(char)
        if (digitValue in 0..9) {
          append(digitValue)
        } else if (char.isDigit()) {
          append(char)
        } else if (char.isWhitespace()) {
          continue
        } else {
          append(char) // retain for validation error if not a valid digit
        }
      }
    }
  }

  companion object {
    fun provideFactory(
      repository: MealRepository,
      dispatcherProvider: DispatcherProvider = com.carburetor.app.core.common.DefaultDispatcherProvider(),
    ): androidx.lifecycle.ViewModelProvider.Factory = object : androidx.lifecycle.ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return LogMealViewModel(repository, dispatcherProvider) as T
      }
    }
  }
}

