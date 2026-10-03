package com.carburetor.app.feature.meallog

import androidx.compose.runtime.Immutable
import com.carburetor.app.core.model.MealLocation
import java.time.Instant

@Immutable
data class LogMealUiState(
  val locationQuery: String = "",
  val selectedLocation: MealLocation? = null,
  val locationSuggestions: List<MealLocation> = emptyList(),
  val isLocationDropdownExpanded: Boolean = false,
  val mealName: String = "",
  val pastMealSuggestions: List<String> = emptyList(),
  val isMealNameDropdownExpanded: Boolean = false,
  val carbsInput: String = "",
  val notes: String = "",
  val timestamp: Instant = Instant.now(),
  val isDatePickerVisible: Boolean = false,
  val isSaving: Boolean = false,
  val errorMessage: String? = null,
  val isExtendedBolusEnabled: Boolean = false,
  val nowPercentageInput: String = "60",
  val extendedPercentageInput: String = "40",
  val durationMinutes: Int = 120,
  val photoUri: String? = null,
) {
  val parsedCarbsGrams: Int?
    get() {
      if (carbsInput.isBlank()) return null
      // Convert localized digits (e.g. Arabic-Indic ٠-٩) to standard 0-9
      val normalized = buildString {
        for (char in carbsInput.trim()) {
          val digitValue = Character.getNumericValue(char)
          if (digitValue in 0..9) {
            append(digitValue)
          } else if (char.isWhitespace()) {
            continue
          } else {
            return null // invalid character
          }
        }
      }
      return normalized.toIntOrNull()
    }

  val isValidCarbs: Boolean
    get() = parsedCarbsGrams?.let { it in 1..999 } ?: false

  val parsedNowPercentage: Int?
    get() = parsePercentage(nowPercentageInput)

  val parsedExtendedPercentage: Int?
    get() = parsePercentage(extendedPercentageInput)

  val isValidExtendedBolus: Boolean
    get() {
      if (!isExtendedBolusEnabled) return true
      val now = parsedNowPercentage ?: return false
      val ext = parsedExtendedPercentage ?: return false
      return now in 0..100 &&
        ext in 0..100 &&
        now + ext == 100 &&
        durationMinutes in 30..360 &&
        durationMinutes % 30 == 0
    }

  val canSubmit: Boolean
    get() = locationQuery.isNotBlank() &&
      mealName.isNotBlank() &&
      isValidCarbs &&
      isValidExtendedBolus &&
      !isSaving

  companion object {
    fun parsePercentage(input: String): Int? {
      if (input.isBlank()) return null
      val normalized = buildString {
        for (char in input.trim()) {
          val digitValue = Character.getNumericValue(char)
          if (digitValue in 0..9) {
            append(digitValue)
          } else if (char.isWhitespace()) {
            continue
          } else {
            return null
          }
        }
      }
      return normalized.toIntOrNull()
    }
  }
}

