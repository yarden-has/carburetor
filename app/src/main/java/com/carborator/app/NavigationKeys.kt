package com.carburetor.app

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Main : NavKey

@Serializable data object History : NavKey

@Serializable data class MealInfo(val mealId: String) : NavKey

