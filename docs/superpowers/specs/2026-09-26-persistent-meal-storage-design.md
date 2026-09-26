# Design Specification: Persistent Meal Storage & Query System

- **Feature**: Persistent Meal Storage (`core/database`, `core/data`)
- **Status**: Approved by User
- **Date**: 2026-09-26
- **Architecture**: Clean Architecture, Offline-First, AndroidX Room (SQLite), Unidirectional Data Flow (UDF), Kotlin Coroutines & Flow

---

## 1. Overview & Objectives

### 1.1 Purpose
Logged meals in **Carburetor** must persist reliably between app launches and device reboots. This specification establishes a robust, offline-first local database layer using **AndroidX Room** that acts as the single source of truth for all logged meal data, location visit analytics, and meal reference queries.

### 1.2 Core Requirements
1. **Durable Local Storage**: Replace temporary in-memory collections with an on-device SQLite database managed by AndroidX Room.
2. **Single Source of Truth**: Meal records (`meals` table) serve as the primary source of truth. Location suggestions, visit counts, and last-visited timestamps are derived dynamically via SQL aggregation, eliminating data desynchronization.
3. **Rich Query Capabilities**:
   - **Chronological History**: Query meals ordered by timestamp (newest first) with limit and pagination offset support.
   - **Date-Range Filtering**: Query meals logged within arbitrary time intervals.
   - **Multi-Field Search**: Search across meal names, locations, and notes.
   - **Autocomplete**: Location suggestions sorted by visit count and recency; past meals filtered by location.
4. **Clean Architecture Separation**:
   - Core domain models ([`LoggedMeal`](file:///C:/Projects/carburetor/app/src/main/java/com/carborator/app/core/model/LoggedMeal.kt), [`MealLocation`](file:///C:/Projects/carburetor/app/src/main/java/com/carborator/app/core/model/MealLocation.kt)) remain 100% pure Kotlin with no Android or Room annotations.
   - Database entities and DAOs reside in `core/database`.
   - Data mappers translate between database entities and domain models.
5. **Internationalization & Full Unicode Support**:
   - Store full UTF-8 Unicode strings without character restrictions.
   - Provide locale-aware and diacritic-insensitive search matching (e.g. "crepe" matches "Crêpe Suzette", and full non-Latin Unicode support for Hebrew, Arabic, etc.).
6. **Clean Dependency Injection**:
   - Provide database and repository singletons via an application-level `AppContainer` in [`CarboratorApplication`](file:///C:/Projects/carburetor/app/src/main/java/com/carborator/app/CarboratorApplication.kt), keeping dependencies simple, testable, and free of heavyweight DI frameworks.

---

## 2. Architecture & Data Flow

```
┌─────────────────────────────────────────────────────────────┐
│                          UI Layer                           │
│  LogMealScreen / HistoryScreen ◄─── Flow ◄─── ViewModel     │
└──────────────────────────────┬──────────────────────────────┘
                               │ Calls
┌──────────────────────────────▼──────────────────────────────┐
│                        Domain Layer                         │
│       LoggedMeal, MealLocation (Pure Kotlin Models)         │
└──────────────────────────────┬──────────────────────────────┘
                               │ Calls
┌──────────────────────────────▼──────────────────────────────┐
│                         Data Layer                          │
│               MealRepository / DefaultMealRepository        │
│       (Translates Entities ◄──► Models via MealMappers)     │
└──────────────────────────────┬──────────────────────────────┘
                               │ Calls
┌──────────────────────────────▼──────────────────────────────┐
│                       Database Layer                        │
│             MealDao ◄───► CarburetorDatabase                │
│                        (SQLite)                             │
└─────────────────────────────────────────────────────────────┘
```

---

## 3. Schema & Data Models

### 3.1 Database Entity: `MealEntity`
Location: `com.carburetor.app.core.database.entity.MealEntity`

```kotlin
package com.carburetor.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "meals",
  indices = [
    Index(value = ["timestamp_epoch_millis"]),
    Index(value = ["location_name"]),
    Index(value = ["name"]),
  ]
)
data class MealEntity(
  @PrimaryKey
  @ColumnInfo(name = "id")
  val id: String,

  @ColumnInfo(name = "location_name")
  val locationName: String,

  @ColumnInfo(name = "name")
  val name: String,

  @ColumnInfo(name = "carbs_grams")
  val carbsGrams: Int,

  @ColumnInfo(name = "notes")
  val notes: String = "",

  @ColumnInfo(name = "timestamp_epoch_millis")
  val timestampEpochMillis: Long,
)
```

### 3.2 Location Aggregate Projection: `LocationAggregate`
Location: `com.carburetor.app.core.database.model.LocationAggregate`

```kotlin
package com.carburetor.app.core.database.model

import androidx.room.ColumnInfo

data class LocationAggregate(
  @ColumnInfo(name = "location_name")
  val locationName: String,

  @ColumnInfo(name = "visit_count")
  val visitCount: Int,

  @ColumnInfo(name = "last_visited_epoch_millis")
  val lastVisitedEpochMillis: Long,
)
```

### 3.3 Domain Mappers: `MealMappers`
Location: `com.carburetor.app.core.database.mapper.MealMappers`

- `MealEntity.asExternalModel(): LoggedMeal`:
  - `id = id`
  - `locationName = locationName`
  - `name = name`
  - `carbsGrams = carbsGrams`
  - `notes = notes`
  - `timestamp = Instant.ofEpochMilli(timestampEpochMillis)`
- `LoggedMeal.asEntity(): MealEntity`:
  - `id = id`
  - `locationName = locationName`
  - `name = name`
  - `carbsGrams = carbsGrams`
  - `notes = notes`
  - `timestampEpochMillis = timestamp.toEpochMilli()`
- `LocationAggregate.asExternalModel(): MealLocation`:
  - `id = locationName` (stable identifier based on unique location name)
  - `name = locationName`
  - `visitCount = visitCount`
  - `lastVisited = Instant.ofEpochMilli(lastVisitedEpochMillis)`

---

## 4. Data Access Layer (DAO & Database)

### 4.1 Data Access Object: `MealDao`
Location: `com.carburetor.app.core.database.dao.MealDao`

```kotlin
package com.carburetor.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.carburetor.app.core.database.entity.MealEntity
import com.carburetor.app.core.database.model.LocationAggregate
import kotlinx.coroutines.flow.Flow

@Dao
interface MealDao {

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMeal(meal: MealEntity)

  @Query("SELECT * FROM meals WHERE id = :id")
  suspend fun getMealById(id: String): MealEntity?

  @Query("SELECT * FROM meals ORDER BY timestamp_epoch_millis DESC LIMIT :limit OFFSET :offset")
  fun getRecentMeals(limit: Int = 100, offset: Int = 0): Flow<List<MealEntity>>

  @Query("""
    SELECT * FROM meals 
    WHERE timestamp_epoch_millis >= :startEpochMillis AND timestamp_epoch_millis <= :endEpochMillis
    ORDER BY timestamp_epoch_millis DESC
  """)
  fun getMealsBetween(startEpochMillis: Long, endEpochMillis: Long): Flow<List<MealEntity>>

  @Query("""
    SELECT * FROM meals 
    WHERE name LIKE '%' || :query || '%' 
       OR location_name LIKE '%' || :query || '%' 
       OR notes LIKE '%' || :query || '%'
    ORDER BY timestamp_epoch_millis DESC
  """)
  fun searchMeals(query: String): Flow<List<MealEntity>>

  @Query("""
    SELECT location_name, COUNT(*) AS visit_count, MAX(timestamp_epoch_millis) AS last_visited_epoch_millis
    FROM meals
    GROUP BY location_name
    ORDER BY visit_count DESC, last_visited_epoch_millis DESC
  """)
  fun getAllLocationAggregates(): Flow<List<LocationAggregate>>

  @Query("""
    SELECT DISTINCT name FROM meals
    WHERE location_name = :locationName
    ORDER BY timestamp_epoch_millis DESC
  """)
  fun getPastMealsForLocation(locationName: String): Flow<List<String>>

  @Query("DELETE FROM meals WHERE id = :id")
  suspend fun deleteMealById(id: String)
}
```

### 4.2 Room Database: `CarburetorDatabase`
Location: `com.carburetor.app.core.database.CarburetorDatabase`

```kotlin
package com.carburetor.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.carburetor.app.core.database.dao.MealDao
import com.carburetor.app.core.database.entity.MealEntity

@Database(
  entities = [MealEntity::class],
  version = 1,
  exportSchema = true
)
abstract class CarburetorDatabase : RoomDatabase() {
  abstract fun mealDao(): MealDao
}
```

---

## 5. Repository Layer

### 5.1 Interface: `MealRepository`
Location: `com.carburetor.app.core.data.MealRepository`

```kotlin
package com.carburetor.app.core.data

import com.carburetor.app.core.model.LoggedMeal
import com.carburetor.app.core.model.MealLocation
import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface MealRepository {
  fun getAllMeals(limit: Int = 100, offset: Int = 0): Flow<List<LoggedMeal>>
  fun getMealsBetween(start: Instant, end: Instant): Flow<List<LoggedMeal>>
  fun searchMeals(query: String): Flow<List<LoggedMeal>>
  suspend fun getMealById(id: String): LoggedMeal?
  fun getLocationSuggestions(query: String): Flow<List<MealLocation>>
  fun getPastMealsForLocation(locationName: String, query: String = ""): Flow<List<String>>
  suspend fun logMeal(meal: LoggedMeal)
  suspend fun deleteMeal(id: String)
}
```

### 5.2 Implementation: `DefaultMealRepository`
Location: `com.carburetor.app.core.data.DefaultMealRepository`

- Injected with `MealDao` and `DispatcherProvider`.
- All disk queries dispatched on `dispatcherProvider.io`.
- Unicode & diacritic invariance handled via `Normalizer.normalize(..., Normalizer.Form.NFD)` on emitted Flow streams.

---

## 6. Dependency Injection & Application Scope

### 6.1 `AppContainer` & `CarboratorApplication`
Location: `com.carburetor.app.CarboratorApplication`

```kotlin
package com.carburetor.app

import android.app.Application
import androidx.room.Room
import com.carburetor.app.core.common.DefaultDispatcherProvider
import com.carburetor.app.core.data.DefaultMealRepository
import com.carburetor.app.core.data.MealRepository
import com.carburetor.app.core.database.CarburetorDatabase

interface AppContainer {
  val mealRepository: MealRepository
}

class DefaultAppContainer(private val application: Application) : AppContainer {
  private val database: CarburetorDatabase by lazy {
    Room.databaseBuilder(
      application,
      CarburetorDatabase::class.java,
      "carburetor.db"
    ).build()
  }

  override val mealRepository: MealRepository by lazy {
    DefaultMealRepository(
      mealDao = database.mealDao(),
      dispatcherProvider = DefaultDispatcherProvider()
    )
  }
}

class CarburetorApplication : Application() {
  lateinit var container: AppContainer

  override fun onCreate() {
    super.onCreate()
    container = DefaultAppContainer(this)
  }
}
```

### 6.2 ViewModel Factory Integration
In `LogMealScreen.kt`:
```kotlin
@Composable
fun LogMealRoute(
  onBack: () -> Unit,
  onMealSaved: () -> Unit,
  viewModel: LogMealViewModel = viewModel(
    factory = LogMealViewModel.provideFactory(
      (LocalContext.current.applicationContext as CarburetorApplication).container.mealRepository
    )
  ),
)
```

---

## 7. Testing & Verification Plan

### 7.1 Unit Tests (`app/src/test`)
- **`DefaultMealRepositoryTest`**:
  - Test with a `FakeMealDao` implementing `MealDao`.
  - Verify `getAllMeals` returns items newest first.
  - Verify `getMealsBetween` filters accurately on timestamps.
  - Verify `searchMeals` matches across name, location, and notes with diacritic invariance (e.g. "crepe" -> "Crêpe").
  - Verify `getLocationSuggestions` updates visit counts and respects Unicode / RTL queries (Hebrew, Arabic).
  - Verify `deleteMeal` removes meals from history.
- **`LogMealViewModelTest`**:
  - Verify ViewModel operations remain completely green with the updated repository.

### 7.2 Verification Commands
```powershell
.\gradlew.bat test
.\gradlew.bat lint
```
