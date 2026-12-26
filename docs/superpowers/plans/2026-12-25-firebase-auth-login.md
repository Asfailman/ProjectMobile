# QuickBite Firebase Auth & Login UX Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add Firebase Email/Password auth, Firestore username/role profiles, real Forgot Password email reset, Forgot Username lookup, Continue as Guest, and a persistent 5-attempt / 30-second login cooldown to QuickBite while preserving the Warm Diner Material 3 design system.

**Architecture:** Gradle wires the Google Services plugin conditionally only when `app/google-services.json` exists so the repo stays buildable during setup, while `AuthRepository` wraps Firebase Auth + Firestore operations behind clean callback methods. `LoginCooldownManager` handles the 5-failure / 30-second cooldown in `SharedPreferences` with pure logic testable via JUnit. `MainActivity`, `SignUpActivity`, `CustomerMenuActivity`, and `CartActivity` consume those two helpers.

**Tech Stack:** Kotlin, Android XML Views, Material 3 DayNight, Firebase BoM (`firebase-auth`, `firebase-firestore`), Google Services Gradle plugin, JUnit 4.

**Spec:** [2026-12-25-firebase-auth-login-design.md](../specs/2026-12-25-firebase-auth-login-design.md)

## Global Constraints

- Package name: `com.example.projectmobile`.
- Design tokens: Warm Diner palette in `res/values/colors.xml` and `res/values-night/colors.xml`; minimum `48dp` tap targets on every control; WCAG AA contrast in both themes.
- Conditional plugin rule: do not crash Gradle sync/build when `app/google-services.json` has not been dropped in yet; apply `com.google.gms.google-services` only when `app/google-services.json` exists (and show a clear user-facing message when Firebase is not configured).
- Keep Menu, Cart, and Orders on `DataManager` for Phase 1.
- Keep `admin` / `admin123` as a temporary dev fallback marked `// TODO: remove after promoting an admin role in Firestore`.
- Zero fake/simulated OTP dialogs.

## Review Focus

- **Missing `app/google-services.json`:** app must still compile and show a clear configuration error instead of crashing if the user runs it before adding the file.
- **Username casing & whitespace:** `"  Alice  "` and `"alice"` must resolve to the same `usernameLower` during sign-up uniqueness checks and sign-in lookup.
- **Cooldown persistence across restarts:** closing and reopening `MainActivity` within 30 seconds of the 5th failed attempt must keep the login button disabled and resume the countdown.
- **Guest order guard:** a guest can browse the menu and add items to the cart, but tapping **Place order** must prompt to sign in instead of creating an order under `"Guest"`.
- **Forgot password/username with bad input:** empty or malformed email must show an inline `TextInputLayout` error before making a network call.

---

### Task 1: Add Firebase dependencies (conditional Google Services plugin) & Auth config helper

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `build.gradle.kts`
- Modify: `app/build.gradle.kts`
- Create: `app/src/main/java/com/example/projectmobile/AuthRepository.kt`

**Interfaces:**
- Produces:
  - `object AuthRepository` with:
    - `data class UserProfile(val uid: String, val username: String, val email: String, val role: String)`
    - `fun isFirebaseConfigured(context: Context): Boolean`
    - `fun currentUserEmail(): String?`
    - `fun isSignedIn(): Boolean`
    - `fun signOut()`
    - `fun signUp(username: String, email: String, password: String, onSuccess: (UserProfile) -> Unit, onError: (String) -> Unit)`
    - `fun signIn(identifier: String, password: String, onSuccess: (UserProfile) -> Unit, onError: (String) -> Unit)`
    - `fun sendPasswordReset(email: String, onSuccess: () -> Unit, onError: (String) -> Unit)`
    - `fun lookupUsernameByEmail(email: String, onSuccess: (String) -> Unit, onError: (String) -> Unit)`
    - `fun fetchCurrentProfile(onSuccess: (UserProfile) -> Unit, onError: (String) -> Unit)`

- [ ] **Step 1: Add `googleServices`, `firebase-bom`, `firebase-auth`, and `firebase-firestore` to `gradle/libs.versions.toml`**
  - Add `googleServices = "4.4.2"` and `firebaseBom = "33.12.0"` under `[versions]`.
  - Add `firebase-bom`, `firebase-auth`, and `firebase-firestore` under `[libraries]`.
  - Add `google-services` plugin under `[plugins]`.
- [ ] **Step 2: Declare plugin `alias(libs.plugins.google.services) apply false` in root `build.gradle.kts`**
- [ ] **Step 3: Conditionally apply `google.services` in `app/build.gradle.kts` when `file("google-services.json").exists()`, and add Firebase dependencies**
  - Log a clear Gradle warning if `app/google-services.json` is missing so the learner knows where to put it.
- [ ] **Step 4: Implement `AuthRepository.kt`**
  - Normalize usernames via `trim().lowercase()` into `usernameLower` for Firestore uniqueness and login queries.
  - Check `FirebaseApp.getApps(context).isNotEmpty()` inside `isFirebaseConfigured(context)` (and safely catch `IllegalStateException`).
  - Handle network/auth exceptions into plain human-readable error strings (no raw stack traces).
  - Firestore collection: `"users"`, document ID: `uid`, fields: `username`, `usernameLower`, `email` (lowercased), `role` (`"Customer"`).
- [ ] **Step 5: Verify build compiles cleanly**
  - Run: `.\gradlew.bat compileDebugKotlin --offline` (or online once to fetch Firebase BoM if uncached).
  - Expected: `BUILD SUCCESSFUL`.

---

### Task 2: Add `LoginCooldownManager` with JUnit unit tests

**Files:**
- Create: `app/src/main/java/com/example/projectmobile/LoginCooldownManager.kt`
- Test: `app/src/test/java/com/example/projectmobile/LoginCooldownManagerTest.kt`

**Interfaces:**
- Produces:
  - `class LoginCooldownManager(private val store: KeyValueStore, private val nowMs: () -> Long = System::currentTimeMillis)`
  - `interface KeyValueStore { fun getInt(key: String, default: Int): Int; fun getLong(key: String, default: Long): Long; fun putInt(key: String, value: Int); fun putLong(key: String, value: Long) }`
  - `const val MAX_ATTEMPTS = 5`
  - `const val COOLDOWN_MS = 30_000L`
  - `fun remainingCooldownSeconds(): Int`
  - `fun isLocked(): Boolean`
  - `fun recordFailure(): Int` (returns remaining cooldown seconds, `> 0` if just locked)
  - `fun recordSuccess()`
  - `companion object { fun fromContext(context: Context): LoginCooldownManager }`

- [ ] **Step 1: Write unit tests in `LoginCooldownManagerTest.kt`**
  - Covers: not locked initially; 4 failures do not lock; 5th failure triggers 30s lock; remaining seconds decrease as clock advances; cooldown expires after 30s and resets attempt count; `recordSuccess()` clears failed attempts and cooldown; state persists across a second `LoginCooldownManager` instance sharing the same store.
- [ ] **Step 2: Run tests to verify they fail before implementation**
  - Run: `.\gradlew.bat testDebugUnitTest --tests "com.example.projectmobile.LoginCooldownManagerTest"`
  - Expected: FAIL (unresolved reference).
- [ ] **Step 3: Implement `LoginCooldownManager.kt`**
  - Use an in-memory map fake in tests and `SharedPreferences("LoginCooldownPrefs", MODE_PRIVATE)` in `fromContext()`.
- [ ] **Step 4: Run unit tests to verify all pass**
  - Run: `.\gradlew.bat testDebugUnitTest --tests "com.example.projectmobile.LoginCooldownManagerTest"`
  - Expected: PASS.

---

### Task 3: Update strings & layouts for Forgot Username/Password, Email Sign-Up, and Guest button

**Files:**
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/res/layout/activity_main.xml`
- Modify: `app/src/main/res/layout/activity_sign_up.xml`
- Create: `app/src/main/res/layout/dialog_email_recovery.xml`

- [ ] **Step 1: Add UI strings in `strings.xml`**
  - Labels for `Username or email`, `Email`, `Forgot username?`, `Forgot password?`, `Continue as guest`, cooldown message format, reset email confirmation copy, and guest checkout prompt copy.
- [ ] **Step 2: Update `activity_main.xml`**
  - Change username hint to `Username or email`.
  - Add a quiet horizontal row below password with **Forgot username?** and **Forgot password?** text actions (`minHeight="48dp"` each).
  - Add an inline cooldown/status `TextView` (`id/cooldownText`, `visibility="gone"`).
  - Add an outlined **Continue as guest** `MaterialButton` (`id/guestButton`) below the primary **Sign in** button.
- [ ] **Step 3: Update `activity_sign_up.xml`**
  - Add a required **Email** `TextInputLayout` (`id/emailLayout` / `id/emailInput`, `inputType="textEmailAddress"`) between Username and Password.
- [ ] **Step 4: Create `dialog_email_recovery.xml`**
  - Single outlined `TextInputLayout` (`id/recoveryEmailLayout` / `id/recoveryEmailInput`) with `inputType="textEmailAddress"` and a small status/result `TextView` (`id/recoveryResultText`, `visibility="gone"`).

---

### Task 4: Wire `MainActivity`, `SignUpActivity`, `CustomerMenuActivity`, and `CartActivity`

**Files:**
- Modify: `app/src/main/java/com/example/projectmobile/MainActivity.kt`
- Modify: `app/src/main/java/com/example/projectmobile/SignUpActivity.kt`
- Modify: `app/src/main/java/com/example/projectmobile/CustomerMenuActivity.kt`
- Modify: `app/src/main/java/com/example/projectmobile/CartActivity.kt`

- [ ] **Step 1: Update `SignUpActivity.kt`**
  - Validate username (non-empty), email (valid `Patterns.EMAIL_ADDRESS`), password (≥ 6 chars), confirm password (matches).
  - Disable submit button and show `"Creating account..."` while calling `AuthRepository.signUp`.
  - On success, save `Username`, `Role = "Customer"`, `isGuest = false`, `isLoggedIn = true` in `LoginPrefs` and launch `CustomerMenuActivity`.
  - If `!AuthRepository.isFirebaseConfigured(this)`, show a clear error telling the user to add `app/google-services.json`.
- [ ] **Step 2: Update `MainActivity.kt`**
  - Wire `LoginCooldownManager` with a `Handler` + `Runnable` ticking every 1s to update `cooldownText` and disable `loginButton` while locked.
  - Keep `admin` / `admin123` temporary fallback (`// TODO: remove after promoting an admin role in Firestore`).
  - Wire `AuthRepository.signIn(identifier, password, ...)` for customer/admin Firebase login; on success reset cooldown and navigate by `profile.role`.
  - On failure call `cooldownManager.recordFailure()` and update the error/cooldown UI.
  - Wire `forgotPasswordText` to `dialog_email_recovery` calling `AuthRepository.sendPasswordReset`.
  - Wire `forgotUsernameText` to `dialog_email_recovery` calling `AuthRepository.lookupUsernameByEmail`.
  - Wire `guestButton` to set `isGuest = true`, `isLoggedIn = false`, `Username = "Guest"` and open `CustomerMenuActivity`.
- [ ] **Step 3: Update `CustomerMenuActivity.kt` & `CartActivity.kt` for guest mode & Firebase sign-out**
  - In `CustomerMenuActivity`: show `"Hello, Guest"` when `isGuest`; when tapping **Sign out** (or **My Orders** as a guest), handle cleanly (`AuthRepository.signOut()`, clear `isGuest` and `isLoggedIn`).
  - In `CartActivity`: if `isGuest` when tapping **Place order**, show a `MaterialAlertDialogBuilder` prompting **Sign in** (opens `MainActivity`) or **Cancel**.
- [ ] **Step 4: Run tests and full debug build**
  - Run: `.\gradlew.bat testDebugUnitTest assembleDebug`
  - Expected: `BUILD SUCCESSFUL` with all unit tests passing.
