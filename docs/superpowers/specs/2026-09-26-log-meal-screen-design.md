# Design Specification: Log Meal Screen

- **Feature**: Meal Logging (`feature/meallog`)
- **Status**: Proposed / Approved by User
- **Date**: 2026-09-26
- **Architecture**: Clean Architecture, Unidirectional Data Flow (UDF), Jetpack Compose, Material 3, Navigation 3

---

## 1. Overview & Objectives

### 1.1 Purpose
The **Log Meal** screen is the primary data ingestion point for **Carborator**, an offline-first contextual meal logging and postprandial glucose reference app for Type 1 Diabetics (T1D). 

For individuals with T1D, meal logging is a frequent, time-sensitive task often performed immediately before eating to determine insulin doses, or shortly after eating to establish a reference point for postprandial glycemic curves. Minimizing cognitive load, eliminating typing friction for recurring meals, ensuring clinical safety, and supporting international users are core design priorities.

### 1.2 Core Requirements
1. **Meal Location (Required)**: Name of a restaurant, home, cafeteria, etc. Acts as the primary context anchor.
2. **Meal Name (Required)**: Name of the meal. Dynamically suggests previously logged meals at the chosen location.
3. **Carbohydrate Count (Required)**: Total carbohydrate count in grams. Must be an explicit, direct numeric entry (no auto-inferred carbs from past meals).
4. **Description / Notes (Optional)**: Free-text multi-line notes for ingredients, fat/protein content, or preparation details.
5. **Timestamp (Required)**: Defaults to current time (`Instant.now()`), editable via date/time picker.
6. **Internationalization (Required)**: Full UTF-8 Unicode support across all text fields, diacritic-insensitive fuzzy search, and bidirectional (RTL/LTR) layout adaptability.

---

## 2. User Experience & Screen Flow

```
[ Entry Point: Main Screen / FAB / Quick Action ]
                      │
                      ▼
┌─────────────────────────────────────────────────────────────┐
│                      Log Meal Screen                        │
│                                                             │
│  [Top Bar]  Back Arrow (RTL-aware)  •  Title  •  Timestamp  │
│                                                             │
│  1. Location Input                                          │
│     - Focused first                                         │
│     - Fuzzy search across existing location tags            │
│     - 1-tap quick chips for top frequent locations          │
│                                                             │
│  2. Meal Name Input (Contextual)                            │
│     - Dropdown appears with past meals from this location   │
│     - Displays meal names and recency/frequency only        │
│     - No carb auto-fill (user must confirm carbs manually)  │
│     - Allows typing custom meal name                        │
│                                                             │
│  3. Total Carbs Input (Hero Card)                           │
│     - Large editable numeric field (0-9 numeric keyboard)   │
│     - Free-form integer gram typing                         │
│     - Secondary quick-nudge chips (-5g, +5g, +10g)          │
│                                                             │
│  4. Description / Notes (Optional)                          │
│     - Multi-line free-form notes (fats, proteins, portions) │
│                                                             │
│  [Save Button] Sticky bottom CTA (Enabled when valid)       │
└──────────────────────────────┬──────────────────────────────┘
                               │ Tap "Save Meal Log"
                               ▼
        [ Meal Saved to Repository & Navigates Back ]
```

### 2.1 Location-First Workflow
1. When opening the screen, the user is prompted for **Location** first.
2. Typing in the location field executes a fast, diacritic-insensitive fuzzy match over known location tags (e.g. typing `chip` suggests `Chipotle Mexican Grill`).
3. Frequent locations (e.g., `Home`, `Work`) are presented as 1-tap filter chips directly beneath the input.
4. Selecting or entering a location locks the context and activates the Meal Name field.

### 2.2 Contextual Meal History (Clinical Safety)
1. After location selection, the **Meal Name** input provides an expanded dropdown with previous meals recorded at this location.
2. **Clinical Safety Guarantee**: The dropdown displays **only meal titles and visit frequency/recency**. Carb amounts are **never auto-inferred or pre-filled** into the carb field. Restaurant and home portion sizes vary between visits; requiring active carb entry prevents dangerous accidental insulin bolusing based on stale estimates.
3. The user can either tap a previous meal to fill the name or type an arbitrary custom name.

### 2.3 Direct Numeric Carbohydrate Entry
1. The Carb field is positioned immediately above the optional description field.
2. It features a prominent numeric input field (`keyboardType = KeyboardType.Number`) with the localized unit label (e.g. `grams` / `g` / `גרם`).
3. Tapping into the field opens the numeric dialpad for immediate typing of any exact integer value (e.g., `48`).
4. Optional quick-nudge chips (`-5g`, `+5g`, `+10g`) allow adjusting the entered number with a single tap.

### 2.4 Timestamp Adjustment
1. A compact banner in or directly below the top bar displays `Today, 14:15 (Now)`.
2. Tapping it opens a Material 3 Date/Time picker dialog, allowing retrospective logging for meals eaten earlier.

---

## 3. Screen Layout & Component Anatomy

```
┌───────────────────────────────────────────────────────────────┐
│ [←] Log Meal                             [🕒 Today, 14:15 ✎]  │
├───────────────────────────────────────────────────────────────┤
│ 1. LOCATION * (Fuzzy Search / Tagging)                        │
│ ┌───────────────────────────────────────────────────────────┐ │
│ │ 📍 Chipotle Mexican Grill                       [Change]  │ │
│ └───────────────────────────────────────────────────────────┘ │
│                                                               │
│ 2. MEAL NAME * (Contextual History Dropdown)                  │
│ ┌───────────────────────────────────────────────────────────┐ │
│ │ Burrito Bowl (Brown Rice & Chicken)                     ▼ │ │
│ └───────────────────────────────────────────────────────────┘ │
│  ┌─────────────────────────────────────────────────────────┐  │
│  │ • Burrito Bowl (Brown Rice & Chicken)                   │  │
│  │ • Salad Bowl (No Rice, Extra Guacamole)                 │  │
│  │ • Crispy Corn Tacos (Steak)                             │  │
│  │ + Type custom new meal...                               │  │
│  └─────────────────────────────────────────────────────────┘  │
│                                                               │
│ 3. TOTAL CARBS * (Direct Numeric Input)                       │
│ ┌───────────────────────────────────────────────────────────┐ │
│ │  [-5g]   [+5g]   [+10g]  (optional quick nudges)          │ │
│ │ ┌───────────────────────────────────────────────────────┐ │ │
│ │ │ 48|                                             grams │ │ │
│ │ └───────────────────────────────────────────────────────┘ │ │
│ │  ⌨ Opens standard numeric dialpad (0-9)                  │ │
│ └───────────────────────────────────────────────────────────┘ │
│                                                               │
│ 4. DESCRIPTION / NOTES (Optional)                             │
│ ┌───────────────────────────────────────────────────────────┐ │
│ │ Multi-line ingredient, fat, and protein notes...          │ │
│ └───────────────────────────────────────────────────────────┘ │
│                                                               │
│ ┌───────────────────────────────────────────────────────────┐ │
│ │                    Save Meal Log                          │ │
│ └───────────────────────────────────────────────────────────┘ │
└───────────────────────────────────────────────────────────────┘
```

### 3.1 Material 3 Component Mapping
- **Top Bar**: `TopAppBar` with navigation back icon button, title text, and timestamp edit chip in `actions`.
- **Location Input**: `OutlinedTextField` with leading search/pin icon. Dropdown menu using `DropdownMenu` or an inline suggestion `Card`.
- **Meal Name Input**: `OutlinedTextField` with trailing dropdown expand icon and `ExposedDropdownMenuBox`.
- **Carbs Card**: `OutlinedCard` containing an `OutlinedTextField` or custom styled numeric field with large font (`MaterialTheme.typography.displayMedium`), suffix unit text, and a row of `SuggestionChip` / `AssistChip` for nudge steppers.
- **Description Input**: `OutlinedTextField` with `minLines = 3`, `maxLines = 6`.
- **Save Button**: `Button` (Filled) with `Modifier.fillMaxWidth()`.

---

## 4. Internationalization (i18n) & Localization (l10n)

### 4.1 Unicode Text Handling
- All text inputs (`location`, `mealName`, `description`) accept unrestricted UTF-8 Unicode characters.
- Supports Cyrillic, Greek, Hebrew, Arabic, East Asian (CJK), and accented Latin characters (`é`, `ñ`, `ü`, `ç`).
- No ASCII-only filters, regex restrictions, or byte-length clamps. Length validation is based on character code points.

### 4.2 Bidirectional (RTL / LTR) Layout Mirroring
- Composables utilize logical direction modifiers: `Modifier.padding(start = ..., end = ...)` instead of `left` / `right`.
- Top App Bar navigation icon automatically reflects direction: back arrow points left in LTR and right in RTL.
- Text alignment in fields defaults to `TextAlign.Start` respecting script directionality via `TextDirection.Content`.

### 4.3 Locale-Aware Fuzzy Search & Matching
- Search queries on location and meal names are normalized using Unicode NFD decomposition:
  ```kotlin
  fun String.normalizeForSearch(): String {
      return java.text.Normalizer.normalize(this, java.text.Normalizer.Form.NFD)
          .replace("\\p{M}".toRegex(), "")
          .lowercase()
  }
  ```
- Allows `cafe` to match `Café`, and ensures diacritic-insensitive matching across languages.

### 4.4 Localized Number Parsing
- Numeric carbohydrate input accommodates localized digits (e.g. Arabic-Indic numerals `٠-٩`) by converting each digit via `Character.getNumericValue(char)` or standard locale parsing before integer conversion.
- The unit label `grams` is stored in `res/values/strings.xml` and translatable.

---

## 5. Architecture & Layering

### 5.1 Package Organization
```
com.carborator.app/
├── core/
│   ├── model/
│   │   ├── MealLocation.kt       # Pure domain model: id, name, visitCount
│   │   └── LoggedMeal.kt         # Pure domain model: id, locationId, locationName, name, carbsGrams, notes, timestamp
│   └── data/
│       └── MealRepository.kt     # Repository interface for meal & location persistence
└── feature/
    └── meallog/
        ├── LogMealNavigation.kt  # Navigation 3 destination key & graph entry
        ├── LogMealUiState.kt     # Immutable UI state and UI action definitions
        ├── LogMealViewModel.kt   # StateFlow holder & business logic
        └── LogMealScreen.kt      # Compose UI container & presentation
```

### 5.2 Domain Data Models
```kotlin
package com.carborator.app.core.model

import java.time.Instant

data class MealLocation(
    val id: String,
    val name: String,
    val visitCount: Int = 1,
    val lastVisited: Instant = Instant.now()
)

data class LoggedMeal(
    val id: String,
    val locationName: String,
    val name: String,
    val carbsGrams: Int,
    val notes: String = "",
    val timestamp: Instant = Instant.now()
)
```

### 5.3 UI State & Action Model
```kotlin
package com.carborator.app.feature.meallog

import androidx.compose.runtime.Immutable
import com.carborator.app.core.model.MealLocation
import java.time.Instant

@Immutable
data class LogMealUiState(
    // Location
    val locationQuery: String = "",
    val selectedLocation: MealLocation? = null,
    val locationSuggestions: List<MealLocation> = emptyList(),
    val isLocationDropdownExpanded: Boolean = false,
    
    // Meal Name
    val mealName: String = "",
    val pastMealSuggestions: List<String> = emptyList(),
    val isMealNameDropdownExpanded: Boolean = false,
    
    // Carbs
    val carbsInput: String = "",
    
    // Notes & Timestamp
    val notes: String = "",
    val timestamp: Instant = Instant.now(),
    val isDatePickerVisible: Boolean = false,
    
    // Validation & Submission
    val isSaving: Boolean = false,
    val errorMessage: String? = null
) {
    val isValidCarbs: Boolean
        get() = carbsInput.toIntOrNull()?.let { it > 0 } ?: false

    val canSubmit: Boolean
        get() = locationQuery.isNotBlank() && mealName.isNotBlank() && isValidCarbs && !isSaving
}

sealed interface LogMealAction {
    data class UpdateLocationQuery(val query: String) : LogMealAction
    data class SelectLocation(val location: MealLocation) : LogMealAction
    data object ClearLocation : LogMealAction
    
    data class UpdateMealName(val name: String) : LogMealAction
    data class SelectPastMeal(val name: String) : LogMealAction
    
    data class UpdateCarbs(val input: String) : LogMealAction
    data class AdjustCarbsBy(val delta: Int) : LogMealAction
    
    data class UpdateNotes(val notes: String) : LogMealAction
    data class UpdateTimestamp(val timestamp: Instant) : LogMealAction
    data class SetDatePickerVisible(val visible: Boolean) : LogMealAction
    
    data object SaveMeal : LogMealAction
}
```

---

## 6. Validation & Error Handling

| Field | Validation Rule | Error Feedback |
|---|---|---|
| **Location** | Non-empty, max 100 characters. Trimmed whitespace. | Red outline and helper text: `"Location is required"` |
| **Meal Name** | Non-empty, max 120 characters. Trimmed whitespace. | Red outline and helper text: `"Meal name is required"` |
| **Carbs (g)** | Must be a valid positive integer `1 .. 999`. | Red outline: `"Enter valid carbs in grams"` |
| **Description** | Optional, max 1000 characters. | Character count if exceeding limit. |
| **Timestamp** | Valid `Instant`, cannot be in the far future (> 24 hours). | SnackBar / inline alert. |

---

## 7. Testing Strategy

### 7.1 Unit Tests (`app/src/test/java/com/carborator/app/feature/meallog/`)
1. **`LogMealViewModelTest`**:
   - Initial state defaults timestamp to current time, fields empty, `canSubmit = false`.
   - Updating location query filters location suggestions using diacritic-insensitive fuzzy matching (`cafe` -> `Café`).
   - Selecting location triggers historical past meal queries for that location.
   - Selecting a past meal updates `mealName` but leaves `carbsInput` empty.
   - Direct numeric typing in carbs updates state correctly.
   - `AdjustCarbsBy` stepper correctly modifies existing numeric values (e.g. `45 + 5 = 50`, `3 - 5 = 0` bounded at 0).
   - Validating `canSubmit` transitions to `true` only when Location, Name, and positive integer Carbs are provided.
   - Saving meal invokes repository and emits completion event.

### 7.2 Instrumented & UI Tests (`app/src/androidTest/java/com/carborator/app/feature/meallog/`)
1. **`LogMealScreenTest`**:
   - Verify all components render properly in LTR and RTL.
   - Verify typing in location shows suggestions.
   - Verify typing in carbs with numeric keyboard works.
   - Verify Save button is disabled initially and enables once all required fields are filled.
   - Verify clicking Save button dispatches `SaveMeal` action.

---

## 8. Definition of Done
- [ ] Spec approved and committed.
- [ ] Implementation plan created using `writing-plans`.
- [ ] Domain models (`MealLocation`, `LoggedMeal`) implemented.
- [ ] `LogMealViewModel` and unit tests implemented and passing.
- [ ] `LogMealScreen` Compose UI implemented with previews (Light, Dark, RTL).
- [ ] Navigation integrated via Navigation 3.
- [ ] `./gradlew.bat test` and `./gradlew.bat lint` pass cleanly.
