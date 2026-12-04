# carburetor

**carburetor** is an Android application designed specifically for individuals with **Type 1 Diabetes (T1D)** to log, reference, and learn from mealtime experiences.

By capturing rich contextual information alongside carb counts and post-meal blood sugar outcomes, **carburetor** acts as a personal knowledge base to take the guesswork out of future carb counting.

---

## The Problem and Vision

Managing Type 1 Diabetes requires constant estimation of carbohydrate intake and insulin dosages. However, real-world glycemic impact is heavily influenced by factors that standard calorie-trackers and generic diabetes loggers ignore:

- Food composition (complex carbs, hidden sugars, high fat/protein delays).
- Dining context (restaurant preparation vs. home cooking).
- Timing and postprandial glucose curves over the following hours.

**The Vision:**
Instead of starting from scratch every time you sit down at a restaurant or prepare a familiar meal, **carburetor** enables you to quickly query past entries:
> *"What did I order at this restaurant last time, how many carbs did I count, and what did my blood sugar look like over the next 3 to 4 hours?"*

By referencing past data, T1Ds can refine their carb estimation, adjust pre-bolus timing, and make more confident dosing decisions.

---

## Key Features

### 1. Contextual Meal Logging
- **Meal Breakdown and Composition:** Log individual dishes, ingredients, or components of a meal.
- **Location and Venue Tracking:** Record where the meal was eaten (e.g., specific restaurant, dining out, home-cooked).
- **Carb Counts:** Log the estimated grams of carbohydrates counted for bolus calculation.
- **Extended Bolus Tracking:** Record split immediate/extended insulin percentages and delivery duration.
- **Optional Meal Photos:** Capture and attach meal photos stored locally in app-private storage for quick visual portion reference.
- **Postprandial Blood Sugar Impact:** Track blood glucose levels in the hours following the meal (1h, 2h, 3h+ post-meal trends, spikes, or lows).
- **Free-Text Notes:** Capture unstructured notes such as pre-bolus timing, physical activity, extended boluses, fat/protein delayed rises, or general observations.

### 2. Historical Query and Reference
- **Fast Search:** Look up past visits to specific restaurants or recurring meals by meal name or location.
- **Active Meal Editing Window:** Update notes and meal photos for active meals within 12 hours of logging.
- **Outcome Comparison:** Review related past entries for the same meal to compare how previous carb estimates performed and whether adjustments are needed.
- **Entry Management:** Delete logged meal entries when needed, with automatic cleanup of associated local photos.
- **Actionable Insights:** Identify dishes that consistently require modified dosing strategies (e.g., dual-wave bolus for pizza or high-fat meals).

### 3. Future and Extensible Capabilities (Roadmap)
- **Continuous Glucose Monitor (CGM) Integration:** Automatically fetch and display postprandial glucose curves (e.g., via Dexcom, Libre, or Nightscout).
- **Tagging and Filtering:** Categorize meals by tags (e.g., `#high-fat`, `#takeout`, `#pizza`, `#travel`).
- **Data Export and Backup:** Export logs for backup or sharing.

---

## Tech Stack and Architecture

- **Platform:** Android
- **Language:** [Kotlin](https://kotlinlang.org/)
- **UI Toolkit:** [Jetpack Compose](https://developer.android.com/jetpack/compose) with Material Design 3
- **Navigation:** Jetpack Navigation 3
- **Architecture:** Clean Architecture & Unidirectional Data Flow (MVVM / MVI, Repository pattern)
- **Local Storage:** [Room Database](https://developer.android.com/training/data-storage/room) (offline-first architecture)
- **Image Loading:** [Coil](https://coil-kt.github.io/coil/) (Compose)
- **Dependency Management:** Gradle Version Catalog (`gradle/libs.versions.toml`)

---

## Getting Started

### Prerequisites
- Android Studio Ladybug (or newer)
- JDK 17+
- Android SDK 36 (targetSdk 36, minSdk 26)

### Verification Commands
```bash
# Run unit tests (use .\gradlew.bat on Windows)
./gradlew test

# Assemble debug build
./gradlew assembleDebug
```

---

## Guidelines for AI Development

Refer to [AGENTS.md](AGENTS.md) for architectural guidelines, coding conventions, testing standards, and AI workflows.

---

## License

License has not yet been specified. See repository settings once published.
