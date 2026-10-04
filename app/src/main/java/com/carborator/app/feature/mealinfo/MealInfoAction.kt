package com.carburetor.app.feature.mealinfo

sealed interface MealInfoAction {
  data class UpdateNotes(val newNotes: String) : MealInfoAction
  data object SaveNotes : MealInfoAction
  data object DiscardNotes : MealInfoAction
  data class UpdatePhoto(val newPhotoUri: String?) : MealInfoAction
  data object RemovePhoto : MealInfoAction
  data class DeleteMeal(val onSuccess: () -> Unit) : MealInfoAction
}
