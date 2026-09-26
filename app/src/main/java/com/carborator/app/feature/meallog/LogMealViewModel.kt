package com.carborator.app.feature.meallog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carborator.app.core.common.DispatcherProvider
import com.carborator.app.core.data.MealRepository
import com.carborator.app.core.model.LoggedMeal
import com.carborator.app.core.model.MealLocation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
        _uiState.update {
          it.copy(
            locationQuery = action.query,
            selectedLocation = if (it.selectedLocation?.name == action.query) it.selectedLocation else null,
            isLocationDropdownExpanded = action.query.isNotBlank(),
          )
        }
        observeLocationSuggestions(action.query)
      }

      is LogMealAction.SelectLocation -> {
        _uiState.update {
          it.copy(
            locationQuery = action.location.name,
            selectedLocation = action.location,
            isLocationDropdownExpanded = false,
          )
        }
        observePastMeals(action.location.name)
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
          )
        }
      }

      is LogMealAction.SetLocationDropdownExpanded -> {
        _uiState.update { it.copy(isLocationDropdownExpanded = action.expanded) }
      }

      is LogMealAction.UpdateMealName -> {
        _uiState.update { it.copy(mealName = action.name, isMealNameDropdownExpanded = false) }
      }

      is LogMealAction.SelectPastMeal -> {
        // CLINICAL SAFETY: Only update meal name; carbsInput remains untouched/empty!
        _uiState.update { it.copy(mealName = action.name, isMealNameDropdownExpanded = false) }
      }

      is LogMealAction.SetMealNameDropdownExpanded -> {
        _uiState.update { it.copy(isMealNameDropdownExpanded = action.expanded) }
      }

      is LogMealAction.UpdateCarbs -> {
        val normalized = normalizeDigits(action.input)
        _uiState.update { it.copy(carbsInput = normalized) }
      }

      is LogMealAction.AdjustCarbsBy -> {
        _uiState.update { state ->
          val current = state.parsedCarbsGrams ?: 0
          val updated = maxOf(0, current + action.delta)
          state.copy(carbsInput = updated.toString())
        }
      }

      is LogMealAction.UpdateNotes -> {
        _uiState.update { it.copy(notes = action.notes) }
      }

      is LogMealAction.UpdateTimestamp -> {
        _uiState.update { it.copy(timestamp = action.timestamp, isDatePickerVisible = false) }
      }

      is LogMealAction.SetDatePickerVisible -> {
        _uiState.update { it.copy(isDatePickerVisible = action.visible) }
      }

      is LogMealAction.SaveMeal -> {
        val state = _uiState.value
        val carbs = state.parsedCarbsGrams
        if (state.canSubmit && carbs != null) {
          viewModelScope.launch(dispatcherProvider.io) {
            _uiState.update { it.copy(isSaving = true) }
            val meal = LoggedMeal(
              id = UUID.randomUUID().toString(),
              locationName = state.locationQuery.trim(),
              name = state.mealName.trim(),
              carbsGrams = carbs,
              notes = state.notes.trim(),
              timestamp = state.timestamp,
            )
            mealRepository.logMeal(meal)
            _uiState.update { it.copy(isSaving = false) }
            action.onSuccess()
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

  private fun observePastMeals(locationName: String) {
    pastMealsJob?.cancel()
    if (locationName.isBlank()) {
      _uiState.update { it.copy(pastMealSuggestions = emptyList()) }
      return
    }
    pastMealsJob = viewModelScope.launch(dispatcherProvider.io) {
      mealRepository.getPastMealsForLocation(locationName).collectLatest { pastMeals ->
        _uiState.update { it.copy(pastMealSuggestions = pastMeals) }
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
}
