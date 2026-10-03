package com.carburetor.app.core.database.mapper

import com.carburetor.app.core.database.entity.MealEntity
import com.carburetor.app.core.database.model.LocationAggregate
import com.carburetor.app.core.model.LoggedMeal
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class MealMappersTest {

  @Test
  fun mealEntity_asExternalModel_correctlyMapsAllFields() {
    val epochMillis = 1727376000000L
    val entity = MealEntity(
      id = "meal-1",
      locationName = "Chipotle",
      name = "Burrito Bowl",
      carbsGrams = 52,
      notes = "No sour cream, extra beans",
      timestampEpochMillis = epochMillis,
    )

    val domain = entity.asExternalModel()

    assertEquals("meal-1", domain.id)
    assertEquals("Chipotle", domain.locationName)
    assertEquals("Burrito Bowl", domain.name)
    assertEquals(52, domain.carbsGrams)
    assertEquals("No sour cream, extra beans", domain.notes)
    assertEquals(Instant.ofEpochMilli(epochMillis), domain.timestamp)
  }

  @Test
  fun loggedMeal_asEntity_correctlyMapsAllFields() {
    val instant = Instant.ofEpochMilli(1727376000000L)
    val domain = LoggedMeal(
      id = "meal-2",
      locationName = "Home",
      name = "Oatmeal",
      carbsGrams = 40,
      notes = "With berries",
      timestamp = instant,
    )

    val entity = domain.asEntity()

    assertEquals("meal-2", entity.id)
    assertEquals("Home", entity.locationName)
    assertEquals("Oatmeal", entity.name)
    assertEquals(40, entity.carbsGrams)
    assertEquals("With berries", entity.notes)
    assertEquals(1727376000000L, entity.timestampEpochMillis)
    assertEquals("home", entity.normalizedLocationName)
    assertEquals("oatmeal", entity.normalizedName)
    assertEquals("with berries", entity.normalizedNotes)
  }

  @Test
  fun locationAggregate_asExternalModel_mapsToMealLocation() {
    val epochMillis = 1727376000000L
    val aggregate = LocationAggregate(
      locationName = "Cafe Central",
      visitCount = 7,
      lastVisitedEpochMillis = epochMillis,
    )

    val location = aggregate.asExternalModel()

    assertEquals("Cafe Central", location.id)
    assertEquals("Cafe Central", location.name)
    assertEquals(7, location.visitCount)
    assertEquals(Instant.ofEpochMilli(epochMillis), location.lastVisited)
  }

  @Test
  fun mealEntity_withExtendedBolus_mapsToDomainCorrectly() {
    val entity = MealEntity(
      id = "meal-ext",
      locationName = "Pizzeria",
      name = "Deep Dish Pizza",
      carbsGrams = 80,
      notes = "High fat",
      timestampEpochMillis = 1727376000000L,
      nowPercentage = 60,
      extendedPercentage = 40,
      durationMinutes = 180,
    )

    val domain = entity.asExternalModel()
    org.junit.Assert.assertNotNull(domain.extendedBolus)
    assertEquals(60, domain.extendedBolus?.nowPercentage)
    assertEquals(40, domain.extendedBolus?.extendedPercentage)
    assertEquals(180, domain.extendedBolus?.durationMinutes)
  }

  @Test
  fun loggedMeal_withExtendedBolus_mapsToEntityCorrectly() {
    val domain = LoggedMeal(
      id = "meal-ext-2",
      locationName = "Steakhouse",
      name = "Ribeye and Potatoes",
      carbsGrams = 45,
      notes = "Protein heavy",
      timestamp = Instant.ofEpochMilli(1727376000000L),
      extendedBolus = com.carburetor.app.core.model.ExtendedBolus(
        nowPercentage = 70,
        extendedPercentage = 30,
        durationMinutes = 120,
      ),
    )

    val entity = domain.asEntity()
    assertEquals(70, entity.nowPercentage)
    assertEquals(30, entity.extendedPercentage)
    assertEquals(120, entity.durationMinutes)
  }

  @Test
  fun mealEntity_asExternalModel_mapsPhotoUri() {
    val entityWithPhoto = MealEntity(
      id = "m1",
      locationName = "Test",
      name = "Meal",
      carbsGrams = 20,
      timestampEpochMillis = 1000L,
      photoUri = "content://com.carburetor.app/meal_1.jpg",
    )
    val model = entityWithPhoto.asExternalModel()
    assertEquals("content://com.carburetor.app/meal_1.jpg", model.photoUri)

    val entityWithoutPhoto = MealEntity(
      id = "m2",
      locationName = "Test",
      name = "Meal",
      carbsGrams = 20,
      timestampEpochMillis = 1000L,
      photoUri = null,
    )
    assertEquals(null, entityWithoutPhoto.asExternalModel().photoUri)
  }

  @Test
  fun loggedMeal_asEntity_mapsPhotoUri() {
    val modelWithPhoto = LoggedMeal(
      id = "m1",
      locationName = "Test",
      name = "Meal",
      carbsGrams = 20,
      photoUri = "content://com.carburetor.app/meal_1.jpg",
    )
    val entity = modelWithPhoto.asEntity()
    assertEquals("content://com.carburetor.app/meal_1.jpg", entity.photoUri)

    val modelWithoutPhoto = LoggedMeal(
      id = "m2",
      locationName = "Test",
      name = "Meal",
      carbsGrams = 20,
      photoUri = null,
    )
    assertEquals(null, modelWithoutPhoto.asEntity().photoUri)
  }
}

