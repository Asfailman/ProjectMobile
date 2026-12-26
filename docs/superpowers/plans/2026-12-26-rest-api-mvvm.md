# QuickBite REST API & MVVM Integration Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a clean HTTPS networking stack (Retrofit + OkHttp + Moshi + Coroutines + MVVM `StateFlow`) to QuickBite with Open-Meteo weather advisories, Frankfurter live RM currency conversion, and TheMealDB dish discovery + admin Room import.

**Architecture:** All remote calls flow through `View -> ViewModel (StateFlow<UiState<T>>) -> RemoteApiRepository -> RetrofitClient (singleton)`. Offline resilience uses `ApiCache` (`SharedPreferences`) for weather and currency snapshots, while imported dishes persist in Room v4 (`MenuItemEntity.imageUrl`). All stored database prices and calculations remain in RM.

**Tech Stack:** Kotlin, XML Views, Material Components, Room 2.7.1 (bumped to v4), Retrofit 2.11.0, OkHttp 4.12.0, Moshi 1.15.2, Coil 2.7.0, SwipeRefreshLayout 1.1.0, Lifecycle ViewModel KTX 2.9.0, JUnit 4.

**Spec:** [2026-12-26-rest-api-mvvm-design.md](file:///c:/UTeMLocal/Sem%205/Mobile/Project/ProjectMobile/docs/superpowers/specs/2026-12-26-rest-api-mvvm-design.md)

## Global Constraints

- `minSdk = 24`, Room `quickbite_local.db` bumped from version `3` to `4` (keeping `fallbackToDestructiveMigration(dropAllTables = true)`).
- Add `<uses-permission android:name="android.permission.INTERNET" />` to `AndroidManifest.xml`.
- All Retrofit `baseUrl` values must use HTTPS and end with `/`.
- No hardcoded API keys or credentials.
- All UI follows `DESIGN.md` Warm Diner tokens, DayNight light/dark parity, WCAG AA contrast, 44-48dp minimum touch targets, zero em dashes, zero buzzwords.
- RM stays the single source of truth for all stored Room prices, cart math, orders, and admin revenue reports.

## Review Focus

- Missing or null `meals` array from TheMealDB (`{"meals": null}`) -> emits `UiState.Empty` with a clear retry/search hint, never crashes.
- Offline or HTTP failure when cached weather/rates exist -> displays cached snapshot with `isFromCache = true` and honest timestamp/offline label instead of blank error.
- Offline or HTTP failure with no cached data -> displays `UiState.Error` with a working Retry button.
- Unknown/missing currency rate or `NaN`/negative amount -> safely falls back to `RM` formatting (`RM 0.00`).
- Blank or unreachable `imageUrl` on imported Room menu items -> Coil falls back cleanly to `CategoryVisuals.photoRes(imageKey)`.

---

### Task 1: Dependencies, Manifest & Pure Helper Models (TDD)

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/example/projectmobile/network/UiState.kt`
- Create: `app/src/main/java/com/example/projectmobile/network/ApiDtos.kt`
- Create: `app/src/main/java/com/example/projectmobile/network/WeatherHelper.kt`
- Create: `app/src/main/java/com/example/projectmobile/network/CurrencyHelper.kt`
- Create: `app/src/main/java/com/example/projectmobile/network/MealMapper.kt`
- Test: `app/src/test/java/com/example/projectmobile/ApiHelpersTest.kt`

- [ ] **Step 1: Add dependencies to `gradle/libs.versions.toml` and `app/build.gradle.kts`, and `INTERNET` permission + `MealDiscoveryActivity` to `AndroidManifest.xml`.**
- [ ] **Step 2: Create `UiState.kt`, `ApiDtos.kt`, `WeatherHelper.kt`, `CurrencyHelper.kt`, and `MealMapper.kt`.**
- [ ] **Step 3: Write `ApiHelpersTest.kt` covering WMO weather codes, rain advisory logic, currency conversion & RM fallback, `MealMapper` category/description mapping, and null-safe DTO defaults.**
- [ ] **Step 4: Run `./gradlew testDebugUnitTest` to verify all unit tests pass.**

### Task 2: Retrofit Networking Stack, Cache, Repository & Room v4

**Files:**
- Create: `app/src/main/java/com/example/projectmobile/network/WeatherApi.kt`
- Create: `app/src/main/java/com/example/projectmobile/network/CurrencyApi.kt`
- Create: `app/src/main/java/com/example/projectmobile/network/MealDbApi.kt`
- Create: `app/src/main/java/com/example/projectmobile/network/RetrofitClient.kt`
- Create: `app/src/main/java/com/example/projectmobile/data/ApiCache.kt`
- Create: `app/src/main/java/com/example/projectmobile/data/RemoteApiRepository.kt`
- Modify: `app/src/main/java/com/example/projectmobile/data/Entities.kt` (add `val imageUrl: String = ""` to `MenuItemEntity`)
- Modify: `app/src/main/java/com/example/projectmobile/data/QuickBiteDatabase.kt` (bump `version = 4`)
- Modify: `app/src/main/java/com/example/projectmobile/FormatUtils.kt` (support active display currency from `CurrencyHelper`, default `RM`)

- [ ] **Step 1: Create `WeatherApi.kt`, `CurrencyApi.kt`, `MealDbApi.kt`, and singleton `RetrofitClient.kt` (OkHttp timeouts + debug-only logging + Moshi `KotlinJsonAdapterFactory`).**
- [ ] **Step 2: Create `ApiCache.kt` and `RemoteApiRepository.kt` with clean exception handling and cache fallback.**
- [ ] **Step 3: Update `Entities.kt`, `QuickBiteDatabase.kt`, and `FormatUtils.kt`.**

### Task 3: MVVM ViewModels (`StateFlow`)

**Files:**
- Create: `app/src/main/java/com/example/projectmobile/viewmodel/WeatherViewModel.kt`
- Create: `app/src/main/java/com/example/projectmobile/viewmodel/CurrencyViewModel.kt`
- Create: `app/src/main/java/com/example/projectmobile/viewmodel/MealDiscoveryViewModel.kt`
- Create: `app/src/main/java/com/example/projectmobile/viewmodel/AppViewModelFactory.kt`

- [ ] **Step 1: Create `WeatherViewModel`, `CurrencyViewModel`, `MealDiscoveryViewModel`, and `AppViewModelFactory`.**

### Task 4: Drawables, Strings & Shared `MealDiscoveryActivity` (Customer + Admin)

**Files:**
- Create: `app/src/main/res/drawable/ic_qb_weather.xml`
- Create: `app/src/main/res/drawable/ic_qb_globe.xml`
- Create: `app/src/main/res/drawable/ic_qb_download.xml`
- Create: `app/src/main/res/layout/activity_meal_discovery.xml`
- Create: `app/src/main/res/layout/item_meal_discovery.xml`
- Create: `app/src/main/res/layout/bottom_sheet_meal_detail.xml`
- Create: `app/src/main/res/layout/dialog_import_meal.xml`
- Create: `app/src/main/java/com/example/projectmobile/MealDiscoveryAdapter.kt`
- Create: `app/src/main/java/com/example/projectmobile/MealDiscoveryActivity.kt`
- Modify: `app/src/main/res/values/strings.xml`

- [ ] **Step 1: Add clean vector icons and string resources following `DESIGN.md` and antislop copywriting rules.**
- [ ] **Step 2: Create layouts (`activity_meal_discovery.xml`, `item_meal_discovery.xml`, `bottom_sheet_meal_detail.xml`, `dialog_import_meal.xml`).**
- [ ] **Step 3: Implement `MealDiscoveryAdapter.kt` (Coil with local placeholder/error) and `MealDiscoveryActivity.kt` (search, `SwipeRefreshLayout`, Loading/Empty/Error+Retry states, customer detail sheet, admin Room import dialog).**

### Task 5: Customer Home, Admin Dashboard, Admin Menu & Coil Image Support

**Files:**
- Modify: `app/src/main/res/layout/fragment_customer_home.xml`
- Modify: `app/src/main/java/com/example/projectmobile/CustomerHomeFragment.kt`
- Modify: `app/src/main/res/layout/fragment_admin_dashboard.xml`
- Modify: `app/src/main/java/com/example/projectmobile/AdminDashboardFragment.kt`
- Modify: `app/src/main/res/layout/fragment_admin_menu.xml`
- Modify: `app/src/main/java/com/example/projectmobile/AdminMenuFragment.kt`
- Modify: `app/src/main/java/com/example/projectmobile/CustomerMenuAdapter.kt`
- Modify: `app/src/main/java/com/example/projectmobile/AdminMenuAdapter.kt`

- [ ] **Step 1: Update `fragment_customer_home.xml` and `CustomerHomeFragment.kt` with `SwipeRefreshLayout`, Weather & Delivery Advisory card, Currency Switcher chips, and Discover Global Dishes card.**
- [ ] **Step 2: Update `fragment_admin_dashboard.xml` and `AdminDashboardFragment.kt` with `SwipeRefreshLayout` and Kitchen Weather Advisory card.**
- [ ] **Step 3: Update `fragment_admin_menu.xml` and `AdminMenuFragment.kt` with an "Import from API" action button.**
- [ ] **Step 4: Update `CustomerMenuAdapter.kt` and `AdminMenuAdapter.kt` to load `imageUrl` via Coil when present, falling back to `CategoryVisuals.photoRes(imageKey)`.**

### Task 6: Verification & Clean Build

- [ ] **Step 1: Run `./gradlew testDebugUnitTest assembleDebug` and verify zero errors.**
- [ ] **Step 2: Verify `antislop` checklist (no em dashes, no buzzwords, WCAG AA tokens, loading/empty/error states, retry actions, offline fallback).**
- [ ] **Step 3: Review `git status` and commit feature changes cleanly on `feat/rest-api-mvvm` (leaving pre-existing `.idea/` files untouched).**
