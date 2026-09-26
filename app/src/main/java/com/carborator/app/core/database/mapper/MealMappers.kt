package com.carburetor.app.core.database.mapper

import com.carburetor.app.core.database.entity.MealEntity
import com.carburetor.app.core.database.model.LocationAggregate
import com.carburetor.app.core.model.LoggedMeal
import com.carburetor.app.core.model.MealLocation
import java.time.Instant

fun MealEntity.asExternalModel(): LoggedMeal {
  return LoggedMeal(
    id = id,
    locationName = locationName,
    name = name,
    carbsGrams = carbsGrams,
    notes = notes,
    timestamp = Instant.ofEpochMilli(timestampEpochMillis),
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
