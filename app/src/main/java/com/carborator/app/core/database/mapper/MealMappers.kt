package com.carburetor.app.core.database.mapper

import com.carburetor.app.core.database.entity.MealEntity
import com.carburetor.app.core.database.model.LocationAggregate
import com.carburetor.app.core.model.LoggedMeal
import com.carburetor.app.core.model.MealLocation
import java.text.Normalizer
import java.time.Instant

fun MealEntity.asExternalModel(): LoggedMeal {
  val bolus = if (nowPercentage != null && extendedPercentage != null && durationMinutes != null) {
    com.carburetor.app.core.model.ExtendedBolus(
      nowPercentage = nowPercentage,
      extendedPercentage = extendedPercentage,
      durationMinutes = durationMinutes,
    )
  } else {
    null
  }

  return LoggedMeal(
    id = id,
    locationName = locationName,
    name = name,
    carbsGrams = carbsGrams,
    notes = notes,
    timestamp = Instant.ofEpochMilli(timestampEpochMillis),
    extendedBolus = bolus,
    photoUri = photoUri,
  )
}

fun LoggedMeal.asEntity(): MealEntity {
  return MealEntity(
    id = id,
    locationName = locationName,
    name = name,
    carbsGrams = carbsGrams,
    notes = notes,
    timestampEpochMillis = timestamp.toEpochMilli(),
    normalizedLocationName = locationName.normalizeForStorage(),
    normalizedName = name.normalizeForStorage(),
    normalizedNotes = notes.normalizeForStorage(),
    nowPercentage = extendedBolus?.nowPercentage,
    extendedPercentage = extendedBolus?.extendedPercentage,
    durationMinutes = extendedBolus?.durationMinutes,
    photoUri = photoUri,
  )
}


fun LocationAggregate.asExternalModel(): MealLocation {
  return MealLocation(
    id = locationName,
    name = locationName,
    visitCount = visitCount,
    lastVisited = Instant.ofEpochMilli(lastVisitedEpochMillis),
  )
}

fun String.normalizeForStorage(): String {
  return Normalizer.normalize(this, Normalizer.Form.NFD)
    .replace("\\p{M}".toRegex(), "")
    .lowercase()
    .trim()
}
