package com.carburetor.app.core.model

import java.time.Instant

data class ExtendedBolus(
  val nowPercentage: Int,
  val extendedPercentage: Int,
  val durationMinutes: Int,
)

data class LoggedMeal(
  val id: String,
  val locationName: String,
  val name: String,
  val carbsGrams: Int,
  val notes: String = "",
  val timestamp: Instant = Instant.now(),
  val extendedBolus: ExtendedBolus? = null,
  val photoUri: String? = null,
)

