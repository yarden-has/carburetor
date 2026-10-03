package com.carburetor.app.core.database.mapper

import com.carburetor.app.core.database.entity.MealEntity
import com.carburetor.app.core.database.model.LocationAggregate
import com.carburetor.app.core.model.LoggedMeal
import com.carburetor.app.core.model.MealLocation
import java.text.Normalizer
import java.time.Instant

fun MealEntity.asExternalModel(): LoggedMeal {
  return LoggedMeal(
    id = id,
    locationName = locationName,
    name = name,
    carbsGrams = carbsGrams,
    notes = notes,
    timestamp = Instant.ofEpochMilli(timestampEpochMillis),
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
