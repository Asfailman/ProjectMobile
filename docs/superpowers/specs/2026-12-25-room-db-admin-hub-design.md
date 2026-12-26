# QuickBite Room Database, RM Pricing, Customer Menu & Admin Hub Design

**Date:** 2026-12-25
**Project:** BITP 3453 — Week 11 Individual Project (Local Data Storage: Room Database)
**Status:** Draft awaiting approval

---

## 1. Intent & Why

QuickBite currently stores authentication in Firebase Auth + Cloud Firestore, while its **menu, cart, and orders** live only in memory (`DataManager.kt`). Every app restart wipes menu changes, cart items, and placed orders. Prices are also formatted in `$` instead of `RM`, the customer menu is a flat single-column list, and admin features are split across two basic activities (`AdminMenuActivity`, `AdminOrdersActivity`) with no overview dashboard or customer management.

This design:
1. Implements **Room Database** with full **CRUD** across menu items, cart items, orders, order line items, and local customer records so all operational data persists across app restarts.
2. Switches currency formatting consistently to **Malaysian Ringgit (`RM`)** everywhere in the app.
3. Enhances the **Customer Menu** into a McD / KFC-style fast-food ordering flow (search, category chips, featured combo banner, appetizing dish cards with quick-add controls, live cart bar) while keeping the existing **Warm Diner** palette from `DESIGN.md`.
4. Introduces a **fixed, unified `AdminHubActivity`** with a 4-tab `BottomNavigationView`: **Dashboard**, **Menu**, **Orders**, and **Customers**.

---

## 2. Goals, Non-Goals & Anti-Goals

### Goals
- Satisfy every BITP 3453 Week 11 requirement: Room DB entity/DAO/database setup, full **Create / Read / Update / Delete** connected to live RecyclerView UI, and verified persistence after closing and reopening the app.
- Replace all in-memory `DataManager` lists with Room-backed queries via `QuickBiteRepository`.
- Format all currency values as `RM X.XX` through one shared helper (`FormatUtils.formatPrice`).
- Deliver a responsive, thumb-friendly Customer Menu and Cart flow with real search and category filtering (zero placebo controls).
- Deliver a unified `AdminHubActivity` whose **Dashboard** shows strictly real Room-computed metrics (no hardcoded stats).
- Keep both Light and Dark themes from `DESIGN.md` fully functional and WCAG AA compliant.
- Use custom **antislop DURING** discipline: purposeful layout, no decorative emoji, no nested bordered boxes, no invented metrics, real empty/loading/error states, and `>= 48dp` touch targets.

### Non-Goals
- Replacing Firebase Auth / Cloud Firestore login and signup (existing auth stays intact; successful sign-up/sign-in also syncs the customer record into Room).
- Real payment gateway integration (checkout creates a persisted `Order` locally with status `Pending`).
- Multi-branch restaurant inventory or delivery rider GPS tracking.
- Rewriting the app in Jetpack Compose or introducing Hilt/Navigation Component boilerplate.

### Anti-Goals
- Fake/placeholder numbers on the Admin Dashboard (e.g., hardcoded "+12% this week" deltas or dummy revenue).
- Dead or placebo buttons/search bars/tabs that do nothing or only show a toast.
- Leaving `$` signs anywhere in the UI.
- Clashing neon/glowing red-and-yellow gradients that break `DESIGN.md` readability and contrast.

---

## 3. Constraints

- **Platform & Stack:** Android Kotlin, XML Views, Material 3, DayNight resources, AGP `9.4.1`, `minSdk = 24`, `targetSdk = 37`, `compileSdk = 37`.
- **Database:** Room (`androidx.room:room-runtime`, `androidx.room:room-ktx`) with KSP annotation processing (`com.google.devtools.ksp`).
- **Existing Auth:** `AuthRepository`, `MainActivity`, and `SignUpActivity` continue to handle Firebase Auth + Firestore. When an admin logs in (existing admin flow) they land directly on `AdminHubActivity`.
- **Design System:** Preserve `DESIGN.md` Warm Diner tokens (`qb_bg`, `qb_surface`, `qb_surface_alt`, `qb_outline`, `qb_ink`, `qb_ink_muted`, `qb_primary`, `qb_on_primary`, and semantic status colors) in both Light and Dark modes.
- **Documentation Readiness:** Keep Entity, DAO, Database, and Repository classes clean, well-named, and easy to screenshot for the Week 11 PDF report.

---

## 4. Approaches Considered

| Approach | Summary | Tradeoff | Decision |
|----------|---------|----------|----------|
| **A. Room + Repository + Direct Activity/Fragment Refresh** | Single `QuickBiteDatabase` + `QuickBiteRepository`, KSP, coroutine calls in `lifecycleScope`, `AdminHubActivity` hosting 4 fragments via `BottomNavigationView`. | Fits existing XML codebase cleanly, minimal boilerplate, easy to screenshot and explain for BITP 3453. | **Selected** |
| **B. Room + MVVM (`ViewModel` + `StateFlow`) + Navigation Component** | Same Room schema plus `ViewModel`, `StateFlow`, and `NavHostFragment`. | More files and lifecycle layers than needed for a single-student Week 11 project. | Rejected |
| **C. Room + Full Rewrite to Jetpack Compose** | Rebuild every screen in Compose. | Discards working XML layouts, `DESIGN.md` tokens, and auth screens with high migration risk. | Rejected |

---

## 5. Database Design (Room)

Database name: `quickbite_local.db`, version `1`, `exportSchema = false` (or builder call to keep config simple for Week 11).

### Tables (`@Entity`)

1. **`menu_items`** (`MenuItemEntity`)
   - `id: Long` (PK, `autoGenerate = true`)
   - `title: String`
   - `description: String`
   - `category: String` — one of `Burgers`, `Chicken`, `Combos`, `Sides`, `Drinks`
   - `price: Double` — stored in `RM`
   - `isFeatured: Boolean` — appears in the Customer Menu featured combo banner
   - `isAvailable: Boolean` — sold-out items stay visible to Admin and show an unavailable state (or disabled Add button) to Customers
   - `imageKey: String` — maps to a clean local vector/category drawable (e.g., `burger`, `chicken`, `combo`, `sides`, `drink`)
   - `createdAt: Long`

2. **`cart_items`** (`CartItemEntity`)
   - `id: Long` (PK, `autoGenerate = true`)
   - `productId: Long` (FK -> `menu_items.id` `ON DELETE CASCADE`)
   - `title: String` (snapshot)
   - `unitPrice: Double` (snapshot in `RM`)
   - `category: String` (snapshot for thumbnail icon)
   - `quantity: Int`

3. **`orders`** (`OrderEntity`)
   - `orderId: String` (PK, e.g., `QB-A1B2C3`)
   - `customerName: String`
   - `customerEmail: String`
   - `itemsSummary: String` (human-readable snapshot, e.g., `2x Double Cheese Burger, 1x Iced Milo`)
   - `totalPrice: Double` (in `RM`)
   - `status: String` — `Pending`, `Preparing`, `Ready`, `Completed`, `Cancelled`
   - `createdAt: Long`

4. **`order_items`** (`OrderItemEntity`)
   - `id: Long` (PK, `autoGenerate = true`)
   - `orderId: String` (FK -> `orders.orderId` `ON DELETE CASCADE`)
   - `productId: Long`
   - `title: String`
   - `quantity: Int`
   - `lineTotal: Double`
   - Used for **real SQL aggregation** of top-selling menu items on the Admin Dashboard (`SUM(quantity)`, `SUM(lineTotal)` grouped by `title`, excluding `Cancelled` orders).

5. **`customers`** (`CustomerEntity`)
   - `id: Long` (PK, `autoGenerate = true`)
   - `username: String`
   - `email: String` (unique index)
   - `phone: String`
   - `role: String` — `Customer` or `Admin`
   - `status: String` — `Active` or `Inactive`
   - `registeredAt: Long`
   - Synced automatically when a user signs up or signs in; also full CRUD from Admin Hub Customers tab.

### Initial Seed Data (First Launch Only)
When the database is first created (only when `menu_items` count is 0), insert a realistic Malaysian fast-food starter menu in `RM`:
- **Combos:** Crispy Chicken Box (`RM 16.90`, featured), Double Beef Value Meal (`RM 18.50`, featured)
- **Burgers:** Double Cheese Burger (`RM 12.90`), Spicy Crispy Chicken Burger (`RM 11.90`), Classic Smash Burger (`RM 9.90`)
- **Chicken:** 2pc Original Fried Chicken (`RM 11.50`), 6pc Spicy Chicken Wings (`RM 14.50`)
- **Sides:** Crinkle Cut Fries (`RM 5.90`), Cheesy Wedges (`RM 7.50`)
- **Drinks:** Iced Lemon Tea (`RM 4.50`), Iced Milo (`RM 5.50`)

After seeding once, all edits, additions, and deletions persist permanently in SQLite via Room.

---

## 6. Key Flows & UI Architecture

### Shared Helpers
- `FormatUtils.kt` — `formatPrice(amount: Double): String` returning `"RM %.2f"` (using `Locale.US` so decimals always use `.`).
- `CategoryVisuals.kt` — maps `category`/`imageKey` to crisp local drawable icons and neutral warm container tints (no external image downloads needed, works 100% offline).

### Customer Side
1. **`CustomerMenuActivity`** (upgraded McD / KFC-style layout on Warm Diner theme)
   - Top bar: QuickBite wordmark, Theme Toggle, Logout button (with confirmation dialog).
   - Greeting row + `My Orders` button.
   - Live search bar (`EditText` / `TextInputLayout`) filtering Room items by title/description.
   - Horizontal scrollable category chips: `All`, `Burgers`, `Chicken`, `Combos`, `Sides`, `Drinks`.
   - **Featured Combo Card** (bound to real `isFeatured && isAvailable` Room items; hidden automatically if none exist).
   - Menu `RecyclerView` with clean flat `1dp` hairline cards: category thumbnail well (`56dp`), title, short description, availability label if sold out, `RM` price, and quick `+` add button (`48dp` target). Shows quantity badge on the card or toast feedback when added.
   - Empty state explaining whether the menu is empty or the search/filter matched nothing (with a "Clear filters" action when filtered).
   - Persistent elevated `ExtendedFloatingActionButton`: `Cart (2)  RM 27.40`.

2. **`CartActivity`**
   - Reads/writes `cart_items` directly via Room.
   - Live `-` / `+` quantity controls and remove button (`48dp` targets), updating Room and total in `RM` immediately.
   - `Place Order` writes a new `OrderEntity` + `OrderItemEntity` rows in Room and clears `cart_items`.

3. **`CustomerOrdersActivity`**
   - Reads that customer's persisted orders from Room (`orders` table), ordered newest first.
   - Clear status tags (`Pending`, `Preparing`, `Ready`, `Completed`, `Cancelled`).

### Unified Admin Side (`AdminHubActivity`)
Replaces separate navigation between `AdminMenuActivity` and `AdminOrdersActivity` with **one fixed hub** containing a compact header (title, active tab subtitle, Theme Toggle, Logout) and a 4-tab `BottomNavigationView` (all destinations real, zero dead links):

1. **Dashboard (`AdminDashboardFragment`)**
   - Built around the admin's key question: *How is QuickBite performing right now, and what needs attention?*
   - **Revenue & Orders Summary:** Total Revenue (`RM`, excluding Cancelled orders), Total Orders, Active Queue (`Pending + Preparing + Ready`).
   - **Order Status Breakdown:** Real horizontal proportional bar + exact counts for `Pending`, `Preparing`, `Ready`, `Completed`, `Cancelled`.
   - **Top-Selling Items:** Real SQL `GROUP BY` list from `order_items` showing item name, quantity sold, and revenue in `RM`. Honest empty state if no completed/active orders exist yet.
   - **Catalog & Customer Totals:** Available vs Total Menu Items, Registered Customers count.
   - Quick action buttons: `Add Menu Item` (switches to Menu tab / opens dialog) and `Review Pending Orders` (switches to Orders tab filtered to Pending).

2. **Menu (`AdminMenuFragment`)**
   - Search bar + category filter chips.
   - Flat hairline cards showing thumbnail well, title, category, availability tag (`Available` / `Sold Out`), `Featured` tag if enabled, `RM` price, `Edit`, and `Delete` (confirmation dialog).
   - FAB to Add Menu Item (`dialog_product.xml` upgraded with Category dropdown, Price in `RM`, `Featured` switch, `Available` switch).

3. **Orders (`AdminOrdersFragment`)**
   - Status filter chips (`All`, `Pending`, `Preparing`, `Ready`, `Completed`, `Cancelled`).
   - Order cards showing Order ID, Customer Name/Email, items summary, timestamp, `RM` total, status tag, `Update Status` action, and `Delete` action (confirmation dialog).

4. **Customers (`AdminCustomersFragment`)**
   - Search bar filtering by username or email.
   - Customer cards showing initial avatar, username, email, phone, role/status tag (`Active` / `Inactive`), `Edit`, and `Delete` (confirmation dialog).
   - FAB to Add Customer locally (so Admin can register walk-in or test customers directly into Room).

---

## 7. Verification & Week 11 Testing Plan

1. **Build Verification:** `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` succeed cleanly.
2. **CRUD & Persistence Tests (Task 4):**
   - **Create:** Add a new menu item in Admin Menu (`RM` price), add items to Customer Cart, place an Order, add a Customer.
   - **Read:** Verify Customer Menu, Cart, Customer Orders, Admin Dashboard metrics, Admin Menu, Admin Orders, and Admin Customers all display live Room data.
   - **Update:** Edit a menu item's name/price/category/availability; update Cart quantity; update Order status (`Pending` → `Preparing` → `Completed`); edit a Customer record.
   - **Delete:** Delete a menu item, remove a cart item, delete an order, delete a customer.
   - **Restart Persistence:** Close the app completely and reopen it — confirm menu changes, cart items, orders, dashboard totals, and customer records all remain intact.
3. **UI/Theme/Accessibility Checks (antislop):**
   - Verify both Light and Dark themes across Customer Menu, Cart, Orders, and all 4 Admin Hub tabs.
   - Verify no `$` remains anywhere in user-facing UI.
   - Verify empty states, filtered-empty states, and `>= 48dp` tap targets.

---

## 8. Left to the Builder

- Exact KSP plugin version matching Kotlin/AGP `9.4.1` and Room version (latest stable compatible with AGP `9.4.1`).
- Simple vector drawables for category icons (`burger`, `chicken`, `combo`, `sides`, `drink`) and bottom nav icons (`dashboard`, `menu`, `orders`, `customers`).
- Whether to keep legacy `AdminMenuActivity` / `AdminOrdersActivity` redirecting to `AdminHubActivity` or remove unused routes from `AndroidManifest.xml` (update `MainActivity` login routing to open `AdminHubActivity` for Admin role).
