# QuickBite Firebase Auth & Login UX Design

**Date:** 2026-12-25
**Size:** Small-to-medium feature (Phase 1: Auth + Login UX; Menu/Cart/Orders stay on `DataManager`)

## Intent & Why

Upgrade QuickBite's login and registration flow from single-user `SharedPreferences` storage to a real **Firebase Authentication + Cloud Firestore** backend for learning purposes, while adding practical login UX improvements:

- Real **Forgot password** email reset via Firebase Auth
- **Forgot username** lookup backed by Cloud Firestore
- **Continue as guest** browsing
- **5-attempt cooldown** after consecutive failed sign-in attempts

All new screens and dialogs follow the existing Warm Diner design system in [DESIGN.md](../../../DESIGN.md) (Material 3 DayNight, WCAG AA contrast, `48dp` minimum tap targets, clear inline validation and empty/loading states).

## Goals

- Replace single-user `SharedPreferences` registration with multi-user Firebase Auth (Email/Password).
- Store `{ uid, username, email, role }` in Cloud Firestore under `users/{uid}`.
- Support signing in with **either username or email** (if a username is entered, look up its email in Firestore first; then sign in with Firebase Auth).
- Add **Forgot password** flow using `FirebaseAuth.sendPasswordResetEmail(email)`.
- Add **Forgot username** flow that asks for the registered email and displays the matching username from Firestore.
- Add **Continue as guest** button on the login screen that opens `CustomerMenuActivity` in guest mode (browse menu; placing an order prompts to sign in).
- Add a **5-attempt cooldown** (30 seconds, persisted in `SharedPreferences` so closing the screen doesn't reset it) with a live countdown label on the login button / error banner.
- Keep **Keep me signed in** behavior aligned with Firebase Auth session persistence (signing out calls `FirebaseAuth.getInstance().signOut()`).

## Non-Goals

- SMS Phone OTP (excluded from Phase 1 to avoid SHA fingerprint/Play Integrity/billing setup overhead).
- Migrating Menu, Cart, or Orders to Firestore (deferred to Phase 2 after Auth works smoothly).
- Production Firestore security hardening beyond basic starter rules for learning (documented in setup checklist).

## Anti-Goals

- Do not leave fake/simulated OTP dialogs anywhere in the app.
- Do not break the Warm Diner light/dark theme or `48dp` tap targets.
- Do not silently lock the learner out of the Admin screens during setup.

## Constraints

- **Package name:** `com.example.projectmobile`
- **Requires user setup:** `app/google-services.json` from Firebase Console, with **Authentication → Email/Password** and **Cloud Firestore** enabled.
- **No build break before checking:** Do not apply `com.google.gms.google-services` blindly if `google-services.json` is absent without clearly flagging it during setup.

## Approaches Considered

| Approach | Summary | Trade-off | Decision |
|----------|---------|-----------|----------|
| **A. Firebase Email/Password + Firestore profile** | Real multi-user auth, built-in password reset email, Firestore username lookup & role. Menu/Orders stay local for now. | No SMS OTP, but free Spark plan, simple setup, real backend learning. | **Selected** |
| **B. Firebase Email/Password + Phone OTP** | Adds real SMS 6-digit codes via Firebase Phone Auth. | Requires SHA-1/SHA-256, Play Integrity/reCAPTCHA, test phone numbers, SMS quota concerns. | Rejected for Phase 1 |
| **C. Full Firebase migration** | Moves Auth, Menu, and Orders to Firestore together. | Larger scope, harder to debug while learning Auth basics. | Deferred to Phase 2 |

## User Flows

### 1. Sign Up (`SignUpActivity`)
- Fields: **Username**, **Email**, **Password**, **Confirm password**.
- Inline validation on all fields (non-empty, valid email format, password ≥ 6 chars for Firebase Auth, passwords match).
- Checks Firestore `users` for duplicate username (case-insensitive via `usernameLower`).
- Calls `FirebaseAuth.createUserWithEmailAndPassword(email, password)`.
- Writes `users/{uid}` document: `{ username, usernameLower, email, role: "Customer" }`.
- Shows loading state on button while creating account; on success, navigates to `CustomerMenuActivity` (or back to Sign In with toast).

### 2. Sign In (`MainActivity`)
- Fields: **Username or email**, **Password**, **Keep me signed in** checkbox.
- Inline links below password: **Forgot username?** and **Forgot password?**.
- Primary button: **Sign in** (shows loading indicator while verifying).
- Secondary outlined button: **Continue as guest** (sets guest flag, opens `CustomerMenuActivity`).
- Sign-in logic:
  - If cooldown is active, block submit and show remaining seconds.
  - If input matches the dev fallback admin credentials (`admin` / `admin123`), allow Admin entry *(clearly marked `// TODO: remove after promoting an admin role in Firestore` — my call so you are never locked out while testing)*.
  - Otherwise, if input contains `@`, sign in directly with `signInWithEmailAndPassword`. If not, query Firestore `users` where `usernameLower == input.lowercase()` to resolve the email, then sign in.
  - On success: reset failed-attempt counter, fetch `username` and `role` from `users/{uid}`, route to `AdminMenuActivity` or `CustomerMenuActivity`.
  - On failure: increment failed-attempt counter. At **5 consecutive failures**, start a **30-second cooldown** persisted by timestamp (`cooldownUntilMs`) in `SharedPreferences`.

### 3. Forgot Password Dialog
- Triggered by **Forgot password?** link on `MainActivity`.
- Dialog with Material `TextInputLayout` for **Email** (pre-filled if the user already typed an email in the login field).
- Calls `FirebaseAuth.sendPasswordResetEmail(email)`.
- Shows clear confirmation text (and handles invalid email / network errors gracefully).

### 4. Forgot Username Dialog
- Triggered by **Forgot username?** link on `MainActivity`.
- Dialog with Material `TextInputLayout` for **Email**.
- Queries Firestore `users` where `email == input.lowercase()` and displays the matching username in the dialog (or an honest "No account found for that email" error).

### 5. Guest Mode (`CustomerMenuActivity` & `CartActivity`)
- Header greets `"Guest"`; **My Orders** opens an empty/sign-in prompt or redirects to sign-in.
- Browsing menu and adding to cart work normally.
- Tapping **Place order** in `CartActivity` as a guest shows a prompt dialog offering **Sign in** or **Cancel** so orders always belong to a real user.

## Builder's Calls (Check While Reading)

- **Cooldown duration:** 30 seconds after 5 failed attempts, persisted with `System.currentTimeMillis()`.
- **Username uniqueness:** Stored alongside `usernameLower` for case-insensitive lookup.
- **Dev admin fallback:** Kept temporarily (`admin` / `admin123`) until you assign `role: "Admin"` to a real Firebase user in Firestore.
- **Guest cart checkout:** Guests can browse and add items, then sign in before placing an order.

## Firebase Setup Checklist (For You)

1. Go to https://console.firebase.google.com and create a project (e.g. `QuickBite`).
2. Add an Android app with package name **`com.example.projectmobile`**.
3. Download **`google-services.json`** and place it in `app/google-services.json`.
4. Enable **Authentication → Sign-in method → Email/Password**.
5. Create **Firestore Database** (start in test mode for learning, with a reminder to tighten rules before publishing).
