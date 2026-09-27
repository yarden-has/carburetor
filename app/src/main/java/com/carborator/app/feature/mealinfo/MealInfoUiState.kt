package com.carburetor.app.feature.mealinfo

import androidx.compose.runtime.Immutable
import com.carburetor.app.core.model.LoggedMeal

@Immutable
sealed interface MealInfoUiState {
  data object Loading : MealInfoUiState
  data object NotFound : MealInfoUiState

  data class Success(
    val meal: LoggedMeal,
    val isActive: Boolean,
    val formattedTimestamp: String,
    val formattedRelativeTime: String,
    val notesInput: String,
    val isNotesDirty: Boolean,
    val isSavingNotes: Boolean,
    val relatedPastEntries: List<LoggedMeal>,
  ) : MealInfoUiState
}
