# Persistent Meal Storage Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Persist logged meals and locations locally across app launches and device reboots using AndroidX Room, with dynamic location visit aggregation, chronological history, and diacritic-insensitive multi-field search.

**Architecture:** Clean Architecture with UDF. A single SQLite `meals` table managed by AndroidX Room acts as the single source of truth. Core domain models remain pure Kotlin. Location suggestions and visit statistics are calculated dynamically via Room SQL aggregations. `DefaultMealRepository` bridges `MealDao` and domain models, applying Unicode-normalized matching for search. Dependencies are managed via a lightweight `AppContainer` on `CarboratorApplication`.

**Tech Stack:** Kotlin 2.3, AndroidX Room (SQLite), Google KSP, Kotlin Coroutines/Flow, Jetpack Compose, Navigation 3, JUnit 4, Kotlinx Coroutines Test.

**Spec:** [`docs/superpowers/specs/2026-09-26-persistent-meal-storage-design.md`](file:///C:/Projects/carburetor/docs/superpowers/specs/2026-09-26-persistent-meal-storage-design.md)

---

## Global Constraints

- Domain models in `core/model` MUST remain pure Kotlin with NO Android or Room annotations (`AGENTS.md`).
- Offline-first: No network dependencies or online calls.
- Dispatchers: Inject `DispatcherProvider` and never hardcode `Dispatchers.IO` (`AGENTS.md`).
- Centralized dependencies in `gradle/libs.versions.toml` (`AGENTS.md`).
- Unicode & i18n: All search mechanisms must support arbitrary non-English UTF-8 Unicode and be diacritic- and case-insensitive (`AGENTS.md`).
- Verification: Every task must compile and pass `./gradlew.bat test`.

---

## Review Focus

1. **Diacritic & Unicode Search**: Searching "crepe" must match "Crêpe", and non-Latin scripts (Hebrew, Arabic) must match correctly.
2. **Dynamic Location Aggregation**: Multiple meals logged at the same location must update `visitCount` and `lastVisited` without duplicate location entries.
3. **Chronological Ordering**: `getAllMeals` must return the most recent meals first (`timestamp_epoch_millis DESC`).
4. **Date Range Filtering**: Inclusive boundaries on `getMealsBetween` must not drop meals logged exactly at start or end timestamps.
5. **Database Threading**: All Room disk access and Flow emissions must execute on `dispatcherProvider.io`, keeping the main thread responsive.

---

## Task Decomposition

### Task 1: Build Configuration & Dependencies (Room & KSP)

**Files:**
- Modify: `gradle/libs.versions.toml:1-44`
- Modify: `app/build.gradle.kts:1-86`

**Interfaces:**
- Consumes: Gradle Version Catalog
- Produces: Room runtime, Room KTX, Room compiler with KSP plugin enabled

- [ ] **Step 1: Add Room and KSP versions and libraries to `gradle/libs.versions.toml`**
  - Add `room = "2.8.5"` and `ksp = "2.3.12"` to `[versions]`.
  - Add `androidx-room-runtime`, `androidx-room-ktx`, and `androidx-room-compiler` to `[libraries]`.
  - Add `ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }` to `[plugins]`.

- [ ] **Step 2: Apply KSP and Room in `app/build.gradle.kts`**
  - Add `alias(libs.plugins.ksp)` to the `plugins` block.
  - Add `implementation(libs.androidx.room.runtime)`, `implementation(libs.androidx.room.ktx)`, and `ksp(libs.androidx.room.compiler)` to the `dependencies` block.

- [ ] **Step 3: Run gradle test to verify dependency resolution and build graph**
  - Run: `.\gradlew.bat test`
  - Expected: PASS / BUILD SUCCESSFUL

- [ ] **Step 4: Commit**
  - `git add gradle/libs.versions.toml app/build.gradle.kts`
  - `git commit -m "build: add AndroidX Room and KSP dependencies"`

---

### Task 2: Database Entities, Aggregates, and Mappers

**Files:**
- Create: `app/src/main/java/com/carborator/app/core/database/entity/MealEntity.kt`
- Create: `app/src/main/java/com/carborator/app/core/database/model/LocationAggregate.kt`
- Create: `app/src/main/java/com/carborator/app/core/database/mapper/MealMappers.kt`
- Test: `app/src/test/java/com/carborator/app/core/database/mapper/MealMappersTest.kt`

**Interfaces:**
- Consumes: [`LoggedMeal`](file:///C:/Projects/carburetor/app/src/main/java/com/carborator/app/core/model/LoggedMeal.kt), [`MealLocation`](file:///C:/Projects/carburetor/app/src/main/java/com/carborator/app/core/model/MealLocation.kt)
- Produces: `MealEntity`, `LocationAggregate`, `asExternalModel()`, `asEntity()`

- [ ] **Step 1: Write failing test in `MealMappersTest.kt`**
  - Test mapping `MealEntity` to `LoggedMeal` and back preserving timestamps, IDs, notes, and carbs.
  - Test mapping `LocationAggregate` to `MealLocation`.

- [ ] **Step 2: Run test to verify it fails**
  - Run: `.\gradlew.bat test --tests com.carborator.app.core.database.mapper.MealMappersTest`
  - Expected: Compilation error (types not yet created).

- [ ] **Step 3: Implement `MealEntity`, `LocationAggregate`, and `MealMappers`**
  - Create `MealEntity` annotated with `@Entity(tableName = "meals", indices = [...])`.
  - Create `LocationAggregate` with columns `location_name`, `visit_count`, `last_visited_epoch_millis`.
  - Implement extension functions `MealEntity.asExternalModel()`, `LoggedMeal.asEntity()`, `LocationAggregate.asExternalModel()`.

- [ ] **Step 4: Run test to verify it passes**
  - Run: `.\gradlew.bat test --tests com.carborator.app.core.database.mapper.MealMappersTest`
  - Expected: PASS

- [ ] **Step 5: Commit**
  - `git add app/src/main/java/com/carborator/app/core/database/entity/ app/src/main/java/com/carborator/app/core/database/model/ app/src/main/java/com/carborator/app/core/database/mapper/ app/src/test/java/com/carborator/app/core/database/mapper/`
  - `git commit -m "feat(database): add MealEntity, LocationAggregate, and domain mappers"`

---

### Task 3: Room DAO & Database Definition

**Files:**
- Create: `app/src/main/java/com/carborator/app/core/database/dao/MealDao.kt`
- Create: `app/src/main/java/com/carborator/app/core/database/CarburetorDatabase.kt`

**Interfaces:**
- Consumes: `MealEntity`, `LocationAggregate`
- Produces: `MealDao`, `CarburetorDatabase`

- [ ] **Step 1: Implement `MealDao` interface**
  - `insertMeal(meal: MealEntity)`
  - `getMealById(id: String): MealEntity?`
  - `getRecentMeals(limit: Int, offset: Int): Flow<List<MealEntity>>`
  - `getMealsBetween(startEpochMillis: Long, endEpochMillis: Long): Flow<List<MealEntity>>`
  - `searchMeals(query: String): Flow<List<MealEntity>>`
  - `getAllLocationAggregates(): Flow<List<LocationAggregate>>`
  - `getPastMealsForLocation(locationName: String): Flow<List<String>>`
  - `deleteMealById(id: String)`

- [ ] **Step 2: Implement `CarburetorDatabase` class**
  - `@Database(entities = [MealEntity::class], version = 1, exportSchema = false)`
  - Abstract class extending `RoomDatabase` exposing `abstract fun mealDao(): MealDao`.

- [ ] **Step 3: Run build to verify Room KSP code generation succeeds**
  - Run: `.\gradlew.bat compileDebugKotlin`
  - Expected: BUILD SUCCESSFUL (Room DAO implementations generated by KSP).

- [ ] **Step 4: Commit**
  - `git add app/src/main/java/com/carborator/app/core/database/`
  - `git commit -m "feat(database): add MealDao and CarburetorDatabase"`

---

### Task 4: Repository Layer Implementation & Unit Tests

**Files:**
- Modify: `app/src/main/java/com/carborator/app/core/data/MealRepository.kt`
- Modify: `app/src/main/java/com/carborator/app/core/data/DefaultMealRepository.kt`
- Modify: `app/src/test/java/com/carborator/app/core/data/DefaultMealRepositoryTest.kt`

**Interfaces:**
- Consumes: `MealDao`, `DispatcherProvider`, `MealMappers`
- Produces: Updated `MealRepository`, `DefaultMealRepository`

- [ ] **Step 1: Update `DefaultMealRepositoryTest.kt` with tests for all query operations and a `FakeMealDao`**
  - Add tests for:
    - `getAllMeals_returnsMealsOrderedChronologicallyDesc`
    - `getMealsBetween_filtersByTimestampRange`
    - `searchMeals_matchesQueryAcrossNameLocationAndNotes`
    - `getLocationSuggestions_aggregatesVisitCountsAndRecency`
    - `getLocationSuggestions_matchesDiacriticsAndCaseInsensitively`
    - `getLocationSuggestions_matchesNonEnglishUnicode`
    - `getPastMealsForLocation_returnsDistinctMealsForGivenLocation`
    - `getPastMealsForLocation_fuzzyMatchesMealNameQueryWithDiacriticInvariance`
    - `deleteMeal_removesMeal`

- [ ] **Step 2: Run test to verify it fails**
  - Run: `.\gradlew.bat test --tests com.carborator.app.core.data.DefaultMealRepositoryTest`
  - Expected: Compilation error / FAIL (new interface methods not yet implemented on repository).

- [ ] **Step 3: Implement updated `MealRepository` interface and `DefaultMealRepository`**
  - Update `MealRepository.kt` to include `getAllMeals`, `getMealsBetween`, `searchMeals`, `getMealById`, `deleteMeal`, and remove unused `saveLocation`.
  - Implement `DefaultMealRepository(private val mealDao: MealDao, private val dispatcherProvider: DispatcherProvider)`.
  - Dispatch database queries via `dispatcherProvider.io`.
  - Apply `Normalizer.normalize(..., Normalizer.Form.NFD)` on emitted Flow collections for diacritic- and case-insensitive search.

- [ ] **Step 4: Run test to verify all repository tests pass**
  - Run: `.\gradlew.bat test --tests com.carborator.app.core.data.DefaultMealRepositoryTest`
  - Expected: PASS

- [ ] **Step 5: Commit**
  - `git add app/src/main/java/com/carborator/app/core/data/ app/src/test/java/com/carborator/app/core/data/`
  - `git commit -m "feat(data): implement persistent DefaultMealRepository with full query capabilities"`

---

### Task 5: Dependency Injection & Application Wiring

**Files:**
- Modify: `app/src/main/java/com/carborator/app/CarboratorApplication.kt`
- Modify: `app/src/main/java/com/carborator/app/feature/meallog/LogMealViewModel.kt`
- Modify: `app/src/main/java/com/carborator/app/feature/meallog/LogMealScreen.kt`
- Modify: `app/src/test/java/com/carborator/app/feature/meallog/LogMealViewModelTest.kt`

**Interfaces:**
- Consumes: `CarburetorDatabase`, `DefaultMealRepository`, `DefaultDispatcherProvider`
- Produces: `AppContainer` on `CarboratorApplication`, `LogMealViewModel.provideFactory`

- [ ] **Step 1: Update `LogMealViewModelTest.kt` to seed test data via `repository.logMeal`**
  - Remove calls to `saveLocation` and seed via `logMeal`.
  - Run: `.\gradlew.bat test --tests com.carborator.app.feature.meallog.LogMealViewModelTest`
  - Verify ViewModel tests pass against a test `MealRepository`.

- [ ] **Step 2: Add `AppContainer` to `CarboratorApplication.kt`**
  - Define `interface AppContainer { val mealRepository: MealRepository }`.
  - Implement `DefaultAppContainer(application)` building Room singleton and `DefaultMealRepository`.
  - Expose `lateinit var container: AppContainer` on `CarboreterApplication`.

- [ ] **Step 3: Add `provideFactory` to `LogMealViewModel` companion and wire `LogMealRoute`**
  - In `LogMealViewModel.kt`, add companion object factory:
    ```kotlin
    companion object {
      fun provideFactory(repository: MealRepository, dispatcherProvider: DispatcherProvider = DefaultDispatcherProvider()): ViewModelProvider.Factory = ...
    }
    ```
  - In `LogMealScreen.kt`, update `LogMealRoute` default ViewModel parameter to use `LogMealViewModel.provideFactory((LocalContext.current.applicationContext as CarburetorApplication).container.mealRepository)`.

- [ ] **Step 4: Run all unit tests**
  - Run: `.\gradlew.bat test`
  - Expected: ALL TESTS PASS

- [ ] **Step 5: Commit**
  - `git add app/src/main/java/com/carborator/app/CarboratorApplication.kt app/src/main/java/com/carborator/app/feature/meallog/ app/src/test/java/com/carborator/app/feature/meallog/`
  - `git commit -m "feat: wire persistent meal repository into AppContainer and LogMealRoute"`

---

### Task 6: Final Verification & Integration Check

**Files:** None (verification only)

- [ ] **Step 1: Run complete test suite**
  - Run: `.\gradlew.bat test`
  - Expected: BUILD SUCCESSFUL with 100% tests passing.

- [ ] **Step 2: Run lint check**
  - Run: `.\gradlew.bat lint`
  - Expected: No errors.

- [ ] **Step 3: Build debug APK**
  - Run: `.\gradlew.bat assembleDebug`
  - Expected: BUILD SUCCESSFUL
