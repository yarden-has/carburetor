# Refactor Project to "Carborator" Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Refactor the entire project name and package structure from "carbing" to "carborator" across Gradle build files, Android manifests, Kotlin source files, tests, and documentation, then verify and push the changes to git.

**Architecture:** Clean Architecture Android project refactor updating project settings, application ID, namespace, package directories from `com.carbing.app` to `com.carborator.app`, class and theme names, resource values, documentation, followed by validation through test execution and APK assembly.

**Tech Stack:** Android, Kotlin, Jetpack Compose, Gradle Kotlin DSL, Git.

**Spec:** Direct user request: "This project is currently named 'carbing'. Refactor it to 'carborator' everywhere necessary (code, docs, settings and so on) and push all of the changes to git"

## Global Constraints

- Refactor all references from "carbing" / "Carbing" to "carborator" / "Carborator".
- Package identifier must be `com.carborator.app`.
- Root project name must be `Carborator`.
- Application class must be `CarboratorApplication`.
- Theme must be `CarboratorTheme` and `Theme.Carborator`.
- App display name string must be `Carborator`.
- All tests must pass via `.\gradlew.bat test`.
- Debug build must compile via `.\gradlew.bat assembleDebug`.
- All changes must be committed and pushed to git remote `origin main`.

## Review Focus

1. Package declaration and directory matching: every Kotlin file in `src/main`, `src/test`, and `src/androidTest` must match `com.carborator.app` path structure.
2. Manifest references: `android:name` in `AndroidManifest.xml` must point to `.CarboratorApplication` and theme must match `@style/Theme.Carborator`.
3. Resource files: `strings.xml` and `themes.xml` must define the updated app name and style.
4. Compose Theme naming: `CarbingTheme` callers in `MainActivity.kt` and `MainScreen.kt` must match `CarboratorTheme` in `Theme.kt`.
5. Remaining references: `git grep -i "carbing"` should return 0 occurrences in project code and documentation (except if git history or origin URL contains repo name).

---

### Task 1: Gradle Build Configuration and Android Resources

**Files:**
- Modify: `settings.gradle.kts`
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/res/values/themes.xml`
- Modify: `app/src/main/AndroidManifest.xml`

**Interfaces:**
- Produces: Project root name `"Carborator"`, namespace `"com.carborator.app"`, app name string `"Carborator"`, theme style `"Theme.Carborator"`, manifest referencing `.CarboratorApplication`.

- [ ] **Step 1: Update `settings.gradle.kts` rootProject.name**
  Change `rootProject.name = "Carbing"` to `rootProject.name = "Carborator"`.

- [ ] **Step 2: Update `app/build.gradle.kts` namespace and applicationId**
  Change `namespace = "com.carbing.app"` to `"com.carborator.app"`.
  Change `applicationId = "com.carbing.app"` to `"com.carborator.app"`.

- [ ] **Step 3: Update `app/src/main/res/values/strings.xml` and `themes.xml`**
  Change `app_name` to `"Carborator"`.
  Change `style name="Theme.Carbing"` to `style name="Theme.Carborator"`.

- [ ] **Step 4: Update `app/src/main/AndroidManifest.xml`**
  Change `android:name=".CarbingApplication"` to `android:name=".CarboratorApplication"`.
  Change `android:theme="@style/Theme.Carbing"` to `android:theme="@style/Theme.Carborator"`.

---

### Task 2: Refactor Kotlin Packages, Classes, and Themes

**Files:**
- Move: `app/src/main/java/com/carbing/app/` -> `app/src/main/java/com/carborator/app/`
- Rename: `app/src/main/java/com/carborator/app/CarbingApplication.kt` -> `CarboratorApplication.kt`
- Move: `app/src/test/java/com/carbing/app/` -> `app/src/test/java/com/carborator/app/`
- Move: `app/src/androidTest/java/com/carbing/app/` -> `app/src/androidTest/java/com/carborator/app/`
- Modify: all Kotlin source files to update package `com.carborator.app`, imports, `CarboratorTheme`, and `CarboratorApplication`.

**Interfaces:**
- Consumes: namespace `"com.carborator.app"` and style `"Theme.Carborator"`.
- Produces: Kotlin sources with `package com.carborator.app...`, `CarboratorApplication`, `CarboratorTheme`.

- [ ] **Step 1: Relocate directory structure from `com/carbing/app` to `com/carborator/app`**
  Move all directories in `main`, `test`, and `androidTest`.
  Rename `CarbingApplication.kt` to `CarboratorApplication.kt`.

- [ ] **Step 2: Update `CarboratorApplication.kt`**
  Update package to `com.carborator.app`.
  Rename class `CarbingApplication` to `CarboratorApplication`.
  Update KDoc comment from `Carbing Android app` to `Carborator Android app`.

- [ ] **Step 3: Update theme and UI files**
  In `theme/Theme.kt`: update package `com.carborator.app.theme`, rename function `CarbingTheme` to `CarboratorTheme`.
  In `theme/Color.kt`, `theme/Type.kt`: update package to `com.carborator.app.theme`.
  In `MainActivity.kt`: update package to `com.carborator.app`, import `CarboratorTheme`, call `CarboratorTheme`.
  In `ui/main/MainScreen.kt`: update package `com.carborator.app.ui.main`, imports, and `CarboratorTheme` in Previews.
  In `ui/main/MainScreenViewModel.kt`: update package `com.carborator.app.ui.main` and imports.

- [ ] **Step 4: Update core, data, navigation, and test files**
  In `Navigation.kt`, `NavigationKeys.kt`: update package `com.carborator.app` and imports.
  In `core/common/Result.kt`, `core/common/DispatcherProvider.kt`: update package `com.carborator.app.core.common`.
  In `data/DataRepository.kt`: update package `com.carborator.app.data`.
  In `test/.../ResultTest.kt`, `test/.../MainScreenViewModelTest.kt`: update package `com.carborator.app...` and imports.
  In `androidTest/.../MainScreenTest.kt`: update package `com.carborator.app.ui.main` and KDoc.

---

### Task 3: Update Project Documentation

**Files:**
- Modify: `README.md`
- Modify: `AGENTS.md`

- [ ] **Step 1: Update `README.md`**
  Replace `# carbing` with `# carborator`.
  Replace all occurrences of `carbing` with `carborator` across descriptions and introductory text.

- [ ] **Step 2: Update `AGENTS.md`**
  Update title to `# AI Developer Guidelines: Carborator Android Project`.
  Update repository references from `Carbing` to `Carborator`.
  Update package tree diagrams from `com.carbing.app/` and `CarbingApplication.kt` to `com.carborator.app/` and `CarboratorApplication.kt`.

---

### Task 4: Verification (Compile, Test, Residual Check)

**Files:**
- Verification only

- [ ] **Step 1: Check for any remaining occurrences of "carbing" in codebase**
  Run: `git grep -i "carbing"`
  Expected: No occurrences in tracked project files (except possibly git remote URL).

- [ ] **Step 2: Run unit tests**
  Run: `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; .\gradlew.bat test`
  Expected: BUILD SUCCESSFUL with all tests passing.

- [ ] **Step 3: Run assembleDebug**
  Run: `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; .\gradlew.bat assembleDebug`
  Expected: BUILD SUCCESSFUL, generating debug APK.

---

### Task 5: Git Commit and Push

**Files:**
- Staged changes

- [ ] **Step 1: Review git status and diff**
  Run: `git status`

- [ ] **Step 2: Stage and commit all changes**
  Run: `git add -A`
  Run: `git commit -m "refactor: rename project from carbing to carborator"`

- [ ] **Step 3: Push changes to git remote**
  Run: `git push origin main`
  Expected: Successfully pushed to `origin/main`.
