package com.carburetor.app.feature.mealinfo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carburetor.app.core.common.DispatcherProvider
import com.carburetor.app.core.data.MealRepository
import com.carburetor.app.core.model.LoggedMeal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class MealInfoViewModel(
  private val mealId: String,
  private val mealRepository: MealRepository,
  private val dispatcherProvider: DispatcherProvider,
  private val clock: () -> Instant = { Instant.now() },
  private val zoneId: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

  private val _uiState = MutableStateFlow<MealInfoUiState>(MealInfoUiState.Loading)
  val uiState: StateFlow<MealInfoUiState> = _uiState.asStateFlow()

  private var loadedMeal: LoggedMeal? = null

  init {
    loadMeal()
  }

  private fun loadMeal() {
    viewModelScope.launch(dispatcherProvider.main) {
      val meal = withContext(dispatcherProvider.io) {
        mealRepository.getMealById(mealId)
      }
      if (meal == null) {
        _uiState.value = MealInfoUiState.NotFound
        return@launch
      }

      loadedMeal = meal
      val now = clock()
      val duration = Duration.between(meal.timestamp, now).abs()
      val isActive = duration.toHours() < 12
      val relativeTime = when {
        duration.toMinutes() < 1 -> "just now"
        duration.toHours() < 1 -> "${duration.toMinutes()}m ago"
        duration.toDays() < 1 -> "${duration.toHours()}h ago"
        duration.toDays() == 1L -> "yesterday"
        else -> "${duration.toDays()}d ago"
      }

      val mealLocalDate = meal.timestamp.atZone(zoneId).toLocalDate()
      val today = LocalDate.now(zoneId)
      val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(zoneId)
      val formattedTimestamp = when (mealLocalDate) {
        today -> "Today, ${timeFormatter.format(meal.timestamp)}"
        today.minusDays(1) -> "Yesterday, ${timeFormatter.format(meal.timestamp)}"
        else -> {
          val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy • HH:mm").withZone(zoneId)
          dateFormatter.format(meal.timestamp)
        }
      }

      _uiState.value = MealInfoUiState.Success(
        meal = meal,
        isActive = isActive,
        formattedTimestamp = formattedTimestamp,
        formattedRelativeTime = relativeTime,
        notesInput = meal.notes,
        isNotesDirty = false,
        isSavingNotes = false,
        relatedPastEntries = emptyList(),
      )

      // Observe related past entries for same (location, name)
      launch(dispatcherProvider.io) {
        mealRepository.getMatchingPastEntries(
          locationName = meal.locationName,
          mealName = meal.name,
          excludeId = meal.id,
        ).collectLatest { relatedMeals ->
          _uiState.update { current ->
            if (current is MealInfoUiState.Success) {
              current.copy(relatedPastEntries = relatedMeals)
            } else {
              current
            }
          }
        }
      }
    }
  }

  fun handleAction(action: MealInfoAction) {
    val currentState = _uiState.value as? MealInfoUiState.Success ?: return

    when (action) {
      is MealInfoAction.UpdateNotes -> {
        if (!currentState.isActive) return
        val isDirty = action.newNotes != currentState.meal.notes
        _uiState.update {
          currentState.copy(
            notesInput = action.newNotes,
            isNotesDirty = isDirty,
          )
        }
      }

      MealInfoAction.DiscardNotes -> {
        _uiState.update {
          currentState.copy(
            notesInput = currentState.meal.notes,
            isNotesDirty = false,
          )
        }
      }

      MealInfoAction.SaveNotes -> {
        if (!currentState.isActive || !currentState.isNotesDirty) return
        viewModelScope.launch(dispatcherProvider.main) {
          _uiState.update { currentState.copy(isSavingNotes = true) }
          withContext(dispatcherProvider.io) {
            mealRepository.updateMealNotes(currentState.meal.id, currentState.notesInput)
          }
          val updatedMeal = currentState.meal.copy(notes = currentState.notesInput)
          loadedMeal = updatedMeal
          _uiState.update {
            currentState.copy(
              meal = updatedMeal,
              isNotesDirty = false,
              isSavingNotes = false,
            )
          }
        }
      }

      is MealInfoAction.UpdatePhoto -> {
        if (!currentState.isActive) return
        viewModelScope.launch(dispatcherProvider.main) {
          withContext(dispatcherProvider.io) {
            mealRepository.updateMealPhoto(currentState.meal.id, action.newPhotoUri)
          }
          val updatedMeal = currentState.meal.copy(photoUri = action.newPhotoUri)
          loadedMeal = updatedMeal
          _uiState.update {
            currentState.copy(meal = updatedMeal)
          }
        }
      }

      is MealInfoAction.RemovePhoto -> {
        if (!currentState.isActive) return
        viewModelScope.launch(dispatcherProvider.main) {
          withContext(dispatcherProvider.io) {
            mealRepository.updateMealPhoto(currentState.meal.id, null)
          }
          val updatedMeal = currentState.meal.copy(photoUri = null)
          loadedMeal = updatedMeal
          _uiState.update {
            currentState.copy(meal = updatedMeal)
          }
        }
      }

      is MealInfoAction.DeleteMeal -> {
        viewModelScope.launch(dispatcherProvider.main) {
          withContext(dispatcherProvider.io) {
            mealRepository.deleteMeal(currentState.meal.id)
          }
          action.onSuccess()
        }
      }
    }
  }

  companion object {
    fun provideFactory(
      mealId: String,
      repository: MealRepository,
      dispatcherProvider: DispatcherProvider = com.carburetor.app.core.common.DefaultDispatcherProvider(),
    ): androidx.lifecycle.ViewModelProvider.Factory = object : androidx.lifecycle.ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MealInfoViewModel(mealId, repository, dispatcherProvider) as T
      }
    }
  }
}
