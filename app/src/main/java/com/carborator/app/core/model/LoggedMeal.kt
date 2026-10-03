package com.carburetor.app.core.model

import java.time.Instant

data class LoggedMeal(
  val id: String,
  val locationName: String,
  val name: String,
  val carbsGrams: Int,
  val notes: String = "",
  val timestamp: Instant = Instant.now(),
  val photoUri: String? = null,
)
