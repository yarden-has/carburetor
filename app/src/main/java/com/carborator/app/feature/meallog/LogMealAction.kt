package com.carburetor.app.feature.meallog

import com.carburetor.app.core.model.MealLocation
import java.time.Instant

sealed interface LogMealAction {
  data class UpdateLocationQuery(val query: String) : LogMealAction
  data class SelectLocation(val location: MealLocation) : LogMealAction
  data object ClearLocation : LogMealAction
  data class SetLocationDropdownExpanded(val expanded: Boolean) : LogMealAction

  data class UpdateMealName(val name: String) : LogMealAction
  data class SelectPastMeal(val name: String) : LogMealAction
  data class SetMealNameDropdownExpanded(val expanded: Boolean) : LogMealAction

  data class UpdateCarbs(val input: String) : LogMealAction
  data class AdjustCarbsBy(val delta: Int) : LogMealAction

  data class UpdateNotes(val notes: String) : LogMealAction
  data class UpdateTimestamp(val timestamp: Instant) : LogMealAction
  data class SetDatePickerVisible(val visible: Boolean) : LogMealAction

  data object ToggleExtendedBolus : LogMealAction
  data class UpdateNowPercentage(val input: String) : LogMealAction
  data class UpdateExtendedPercentage(val input: String) : LogMealAction
  data class AdjustNowPercentage(val delta: Int) : LogMealAction
  data class AdjustExtendedPercentage(val delta: Int) : LogMealAction
  data class AdjustDuration(val deltaMinutes: Int) : LogMealAction

  data class SetPhotoUri(val uri: String?) : LogMealAction
  data object RemovePhoto : LogMealAction

  data class SaveMeal(val onSuccess: () -> Unit = {}) : LogMealAction

  data object DismissDropdowns : LogMealAction
  data object Reset : LogMealAction
}

