# QuickBite REST API & MVVM Integration Design

**Date:** 2026-12-26
**Branch:** `feat/rest-api-mvvm`
**Status:** Draft (pending user approval)

## Intent and Why

QuickBite currently stores all menu items, orders, vouchers, and rewards locally in Room v3 with Firebase Auth/Firestore for authentication. To fulfill the **BITP 3453 Week 12 REST API & Android Networking** requirements and make QuickBite feel like a real, everyday food-ordering app for both **customers** and **admins**, we are integrating a clean HTTPS networking layer using **Retrofit + OkHttp + Moshi + Kotlin Coroutines + MVVM (`StateFlow`)**.

## Goals

- Add a reusable, singleton Retrofit networking stack (`network/RetrofitClient.kt`) with OkHttp timeouts/logging and Moshi (`KotlinJsonAdapterFactory`).
- Follow strict MVVM separation: `View (Activity/Fragment) -> ViewModel (StateFlow<UiState<T>>) -> Repository -> Retrofit API / Room DAO`.
- Integrate three free, key-less public HTTPS APIs that serve **both** customers and admins:
  1. **Open-Meteo Weather API** (`Scenario A: single JSON object`) for live Melaka/UTeM weather and delivery/kitchen advisories.
  2. **Frankfurter Currency API** (`Scenario A: JSON object with rate map`) for live `MYR` to `USD`, `SGD`, `EUR`, and `JPY` display conversion.
  3. **TheMealDB API** (`Scenario C: JSON object containing an array`) for live global dish discovery (Customers) and one-tap dish importing into the local Room menu (Admins).
- Handle all four UI states explicitly on every API-driven surface: **Loading**, **Empty**, **Success**, and **Error** (with retry button).
- Provide resilient offline usability: cache last-known weather and currency rates locally in `SharedPreferences` with a visible last-updated timestamp and an honest offline label when the network is unavailable.
- Support pull-to-refresh (`SwipeRefreshLayout`) on API-backed screens.
- Preserve **RM** as the single source of truth for all stored Room prices, cart math, orders, and admin revenue reports.

## Non-Goals

- Replacing Room or Firebase Auth/Firestore with a custom remote backend server.
- Submitting real online payment transactions.
- Hardcoding any secret API keys or credentials inside the Android project.
- Redesigning existing Warm Diner (`DESIGN.md`) screens that are not part of the API integration.

## Anti-Goals (Failure Conditions)

- Silent blank screens or app freezes when offline or when an API returns HTTP 4xx/5xx.
- Calling Retrofit directly from an `Activity` or `Fragment` instead of going through `ViewModel` and `Repository`.
- Displaying stale cached rates or weather as "live" without indicating they are cached/offline.
- Showing fake placeholder ratings, fabricated delivery times, or dead buttons with no action.

## Constraints

- **Stack:** Kotlin, XML Views, Material Components, `minSdk = 24`, Room (`quickbite_local.db`, bumped from v3 to v4 to add optional `imageUrl: String = ""` on `MenuItemEntity`).
- **Permissions:** Add `<uses-permission android:name="android.permission.INTERNET" />` to `AndroidManifest.xml`.
- **Design System:** Follow `DESIGN.md` Warm Diner tokens, DayNight light/dark parity, WCAG AA contrast, 44-48dp minimum touch targets, no em dashes, no marketing buzzwords.
- **Safety:** All API URLs must use HTTPS with trailing slashes on Retrofit `baseUrl`. Network calls run asynchronously via Coroutines.

## Approaches Considered

### Approach 1 (Selected): Real-World Trio (Weather + RM Currency + Global Dish Importer)
- **Pros:** Serves both customers and admins, demonstrates both Scenario A (object) and Scenario C (object containing array) JSON parsing, requires zero secret API keys, and gives the strongest real-world app experience with live dish photos and currency switching.
- **Cons:** Adds three lightweight Retrofit endpoints plus Coil for remote image loading, slightly larger than a single-API integration.
- **Why selected:** User requested an API that serves both sides and makes QuickBite feel like a real, cool, user-friendly app.

### Approach 2: Single Focus (TheMealDB Discovery & Admin Importer only)
- **Pros:** Fastest and smallest diff; still covers MVVM, Retrofit, Moshi, Coroutines, and all UI states.
- **Cons:** Leaves Home, Cart, and Admin Dashboard without day-to-day live context (weather/currency).

### Approach 3: Utility Only (Open-Meteo Weather + Frankfurter Currency only)
- **Pros:** Minimal dependencies (no remote image loading library needed) and very fast offline fallback.
- **Cons:** Less visual appeal and no interactive admin import workflow.

## Architecture & Data Flow

```text
View (Fragment / Activity)
   │  observes StateFlow<UiState<T>> via repeatOnLifecycle(STARTED)
   ▼
ViewModel (WeatherViewModel / CurrencyViewModel / MealDiscoveryViewModel)
   │  calls suspend functions in viewModelScope
   ▼
RemoteApiRepository (plus QuickBiteRepository for Room import)
   │
   ├── RetrofitClient (singleton OkHttp + Moshi KotlinJsonAdapterFactory)
   │      ├── WeatherApi     -> https://api.open-meteo.com/
   │      ├── CurrencyApi    -> https://api.frankfurter.app/
   │      └── MealDbApi      -> https://www.themealdb.com/api/json/v1/1/
   └── ApiCache (SharedPreferences: last weather, last MYR rates, selected currency)
```

### Shared UI State Contract

```kotlin
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T, val isFromCache: Boolean = false) : UiState<T>
    data class Empty(val message: String) : UiState<Nothing>
    data class Error(val message: String) : UiState<Nothing>
}
```

### API Endpoints & DTOs

1. **WeatherApi** (`GET v1/forecast`)
   - Query params: `latitude=2.3138`, `longitude=102.3210` (UTeM Melaka), `current=temperature_2m,weather_code,wind_speed_10m`, `timezone=Asia/Kuala_Lumpur`.
   - DTO: `WeatherResponse` -> `CurrentWeatherDto` (mapped with `@Json(name = ...)`).
   - Maps WMO weather codes to concise, real labels (e.g., Clear, Partly Cloudy, Light Rain, Thunderstorm) and practical advisory copy (e.g., rain adds a delivery buffer note for customers and a peak-delivery note for admins).

2. **CurrencyApi** (`GET latest`)
   - Query params: `from=MYR`, `to=USD,SGD,EUR,JPY`.
   - DTO: `ExchangeRateResponse(base, date, rates: Map<String, Double>)`.
   - `CurrencyFormatter` / `FormatUtils.formatPrice(amount)` keeps `RM` as default and converts display strings using the active currency rate while Room continues storing exact `RM` values.

3. **MealDbApi** (`GET search.php?s={query}`)
   - DTO: `MealSearchResponse(meals: List<MealDto>?)`.
   - Each `MealDto` includes `idMeal`, `strMeal`, `strCategory`, `strArea`, `strInstructions`, `strMealThumb` (nullable-safe).
   - When the API returns `meals: null`, ViewModel emits `UiState.Empty`.

## UI Integration Plan

- **Customer Home (`CustomerHomeFragment`)**
  - Wrap content in `SwipeRefreshLayout` to refresh Room data, live weather, and live currency rates.
  - Compact **Live Weather & Delivery Advisory** card (loading spinner / live temp + ETA note / cached offline note / error + Retry button).
  - Compact **Currency Switcher** chip group (`RM`, `USD`, `SGD`, `EUR`, `JPY`) with rate info line (e.g., `1 RM = 0.22 USD · updated YYYY-MM-DD`). Switching updates Home prices immediately and persists across Menu and Cart.
  - **Discover Global Dishes** action card opening `MealDiscoveryActivity` (Customer browse mode).
- **Customer Menu & Cart (`CustomerMenuFragment`, `CartActivity`)**
  - Display prices using `FormatUtils.formatPrice(...)` so the user's selected currency applies consistently without altering stored RM calculations.
  - Load `imageUrl` via Coil when present on imported Room items, falling back to `CategoryVisuals.photoRes(imageKey)`.
- **Admin Dashboard (`AdminDashboardFragment`)**
  - Wrap content in `SwipeRefreshLayout` to refresh Room stats and live weather.
  - Compact **Kitchen Weather Advisory** card showing current Melaka weather and operational guidance (e.g., rain may increase delivery orders), with loading/error/retry and cached fallback.
- **Admin Menu (`AdminMenuFragment`)**
  - Add an **"Import from API"** outlined button alongside the existing add flow, opening `MealDiscoveryActivity` in **Admin Import Mode**.
- **Shared Screen (`MealDiscoveryActivity`)**
  - Search bar (`Search dishes, e.g. chicken, burger, pasta...`), `SwipeRefreshLayout`, `RecyclerView` of dish cards with real photos (Coil), category/area tags, and explicit Loading / Empty / Error + Retry views.
  - **Customer mode:** Tapping a dish opens a clean detail bottom sheet showing the full photo, origin/category, and preparation instructions (honestly labeled as culinary inspiration, not a purchasable stock item).
  - **Admin mode:** Tapping **Import** opens a dialog pre-filled with the dish title, short description, mapped QuickBite category, and photo URL, requiring the admin to enter a valid RM price before inserting into Room `menu_items`.

## Dependencies to Add

- `retrofit` + `converter-moshi` (`2.11.0`)
- `okhttp` + `logging-interceptor` (`4.12.0`, logging enabled for debug builds only)
- `moshi-kotlin` (`1.15.2`)
- `coil` (`2.7.0`)
- `androidx-swiperefreshlayout` (`1.1.0`)
- `androidx-lifecycle-viewmodel-ktx` (`2.9.0`, matching existing `lifecycle` version)

## Verification Plan

- Unit tests for DTO/model helpers (WMO weather code mapping, currency conversion math, category mapping, `UiState` edge cases).
- Clean Gradle debug build (`assembleDebug`) with zero compilation errors.
- Check both Light and Dark themes, offline/cache fallback behavior, loading/empty/error + retry states, and end-to-end admin import -> Room menu -> customer menu display.

## Left to the Builder

- Exact XML drawable styling for the weather icon vector/badge and remote image placeholders using existing `qb_*` color tokens.
- Minor debounce timing (e.g. 350ms) and default initial search keyword (`"chicken"`) on `MealDiscoveryActivity` so the screen opens with real data immediately.
- Exact `ViewModelProvider.Factory` placement inside `ui/viewmodel/` or `viewmodel/`.
