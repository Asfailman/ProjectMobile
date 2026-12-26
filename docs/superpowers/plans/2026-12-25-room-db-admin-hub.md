# QuickBite Room Database, RM Pricing, Customer Menu & Admin Hub Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace QuickBite's in-memory lists with a persistent Room database (Menu, Cart, Orders, Order Items, Customers), switch all pricing to `RM`, upgrade the Customer Menu to a McD/KFC-style ordering experience on the Warm Diner palette, and introduce a unified 4-tab `AdminHubActivity` with a real-time SQL-backed Performance Dashboard.

**Architecture:** Add Room (`room-runtime`, `room-ktx`) with KSP to the existing Kotlin XML Views + Material 3 app. A single `QuickBiteDatabase` singleton exposes DAOs wrapped by `QuickBiteRepository`, called from Activities and Fragments via `lifecycleScope` (`Dispatchers.IO`). `AdminHubActivity` hosts 4 Fragments (`AdminDashboardFragment`, `AdminMenuFragment`, `AdminOrdersFragment`, `AdminCustomersFragment`) via `BottomNavigationView`.

**Tech Stack:** Android Kotlin, XML Views, Material 3, DayNight theme (`DESIGN.md` Warm Diner), AGP `9.4.1`, Room + KSP, JUnit 4, Android Coroutines (`lifecycle-runtime-ktx`).

**Spec:** [2026-12-25-room-db-admin-hub-design.md](../specs/2026-12-25-room-db-admin-hub-design.md)

## Global Constraints
- Database name: `quickbite_local.db`, version `1`, `exportSchema = false`.
- Currency formatting: `RM %.2f` with `Locale.US` via `FormatUtils.formatPrice(Double)` everywhere (zero `$` in UI).
- Design tokens: Keep `DESIGN.md` Warm Diner palette (`qb_bg`, `qb_surface`, `qb_surface_alt`, `qb_outline`, `qb_ink`, `qb_ink_muted`, `qb_primary`, `qb_on_primary`, semantic status colors) in both Light and Dark themes.
- Antislop DURING: No decorative emoji in UI copy, no nested bordered boxes, no hardcoded/invented dashboard metrics, real empty/filtered-empty states, and `>= 48dp` touch targets on interactive controls.
- Keep existing Firebase Auth + Cloud Firestore login/signup intact; sync signed-up / signed-in users into Room `customers` table.

## Review Focus
1. **Menu item deleted while in cart:** Foreign key `ON DELETE CASCADE` removes the orphaned `cart_items` row cleanly so Checkout never crashes or charges for a deleted dish.
2. **Duplicate item added to cart:** `addToCart` increments quantity on the existing `cart_items` row for the same `productId` instead of creating duplicate rows.
3. **Cancelled orders excluded from revenue & top-selling stats:** Dashboard SQL queries explicitly filter `status != 'Cancelled'` so cancelled orders do not inflate revenue or sales rankings.
4. **Empty database / zero orders / filtered search with 0 matches:** Every list and Dashboard displays a clear empty state explaining why it is empty and what action clears filters or creates data.
5. **Admin deletes or edits a menu item to Sold Out:** Customer Menu immediately reflects availability after returning (`onResume`), disabling the `+` Add button on sold-out items.

---

### File Structure

**New files:**
- `app/src/main/java/com/example/projectmobile/FormatUtils.kt` — `RM %.2f` formatting, timestamp formatting, status color helper
- `app/src/main/java/com/example/projectmobile/CategoryVisuals.kt` — category constants (`All`, `Burgers`, `Chicken`, `Combos`, `Sides`, `Drinks`) and icon mapping
- `app/src/main/java/com/example/projectmobile/data/Entities.kt` — `MenuItemEntity`, `CartItemEntity`, `OrderEntity`, `OrderItemEntity`, `CustomerEntity`, `TopSellingItem`, `StatusCount`
- `app/src/main/java/com/example/projectmobile/data/Daos.kt` — `MenuDao`, `CartDao`, `OrderDao`, `CustomerDao`
- `app/src/main/java/com/example/projectmobile/data/QuickBiteDatabase.kt` — Room singleton + first-launch Malaysian `RM` seed callback
- `app/src/main/java/com/example/projectmobile/data/QuickBiteRepository.kt` — clean suspend API used by all screens
- `app/src/main/java/com/example/projectmobile/AdminHubActivity.kt` — unified Admin shell with header + 4-tab `BottomNavigationView`
- `app/src/main/java/com/example/projectmobile/AdminDashboardFragment.kt` — real SQL performance dashboard
- `app/src/main/java/com/example/projectmobile/AdminMenuFragment.kt` — menu CRUD + search + category filter + availability/featured toggles
- `app/src/main/java/com/example/projectmobile/AdminOrdersFragment.kt` — orders read/filter/status update/delete
- `app/src/main/java/com/example/projectmobile/AdminCustomersFragment.kt` — customers CRUD + search
- `app/src/main/java/com/example/projectmobile/AdminCustomerAdapter.kt` — adapter for customers list
- `app/src/main/java/com/example/projectmobile/TopSellingAdapter.kt` — adapter for dashboard top-selling items
- Vector drawables: `ic_cat_burger.xml`, `ic_cat_chicken.xml`, `ic_cat_combo.xml`, `ic_cat_sides.xml`, `ic_cat_drink.xml`, `ic_nav_dashboard.xml`, `ic_nav_menu.xml`, `ic_nav_orders.xml`, `ic_nav_customers.xml`, `ic_qb_search.xml`, `ic_qb_edit.xml`
- Layouts: `activity_admin_hub.xml`, `fragment_admin_dashboard.xml`, `fragment_admin_menu.xml`, `fragment_admin_orders.xml`, `fragment_admin_customers.xml`, `item_customer.xml`, `item_top_selling.xml`, `item_admin_menu.xml`, `dialog_customer.xml`
- Menu resource: `res/menu/menu_admin_bottom_nav.xml`
- Unit tests: `app/src/test/java/com/example/projectmobile/FormatUtilsTest.kt`, `CategoryVisualsTest.kt`

**Modified files:**
- `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts` — add Room + KSP + `lifecycle-runtime-ktx`
- `app/src/main/AndroidManifest.xml` — register `AdminHubActivity`
- `app/src/main/res/values/colors.xml`, `app/src/main/res/values-night/colors.xml` — add `Ready` and `Cancelled` status color tokens (AA verified)
- `app/src/main/res/values/strings.xml` — add RM, category, dashboard, admin hub, customer management strings
- `app/src/main/res/layout/activity_customer_menu.xml`, `item_layout.xml`, `dialog_product.xml`, `item_order.xml`
- `app/src/main/java/com/example/projectmobile/CustomerMenuActivity.kt`, `CustomerMenuAdapter.kt`, `CartActivity.kt`, `CartAdapter.kt`, `CustomerOrdersActivity.kt`, `OrderAdapter.kt`, `MainActivity.kt`, `SignUpActivity.kt`

---

### Task 1: Gradle Dependencies (Room + KSP) & Shared Helpers

**Files:**
- Modify: `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`
- Create: `app/src/main/java/com/example/projectmobile/FormatUtils.kt`
- Create: `app/src/main/java/com/example/projectmobile/CategoryVisuals.kt`
- Test: `app/src/test/java/com/example/projectmobile/FormatUtilsTest.kt`

**Interfaces:**
- Produces: `FormatUtils.formatPrice(amount: Double): String`, `FormatUtils.formatDate(epochMillis: Long): String`
- Produces: `CategoryVisuals.CATEGORIES: List<String>`, `CategoryVisuals.FILTER_CATEGORIES: List<String>`, `CategoryVisuals.iconRes(categoryOrKey: String): Int`, `CategoryVisuals.keyForCategory(category: String): String`

- [ ] **Step 1: Add Room, KSP, and `lifecycle-runtime-ktx` versions/dependencies in `gradle/libs.versions.toml`, `build.gradle.kts`, and `app/build.gradle.kts`.**
- [ ] **Step 2: Write unit test `FormatUtilsTest.kt`** verifying `formatPrice(0.0) == "RM 0.00"`, `formatPrice(12.9) == "RM 12.90"`, `formatPrice(142.5) == "RM 142.50"`, and negative clamping/handling.
- [ ] **Step 3: Implement `FormatUtils.kt` and `CategoryVisuals.kt`.**
- [ ] **Step 4: Add new category/nav/action vector drawables and `Ready`/`Cancelled` status colors in Light & Dark `colors.xml`.**
- [ ] **Step 5: Run `./gradlew testDebugUnitTest`** and verify PASS.

---

### Task 2: Room Entities, DAOs, Database & Repository

**Files:**
- Create: `app/src/main/java/com/example/projectmobile/data/Entities.kt`
- Create: `app/src/main/java/com/example/projectmobile/data/Daos.kt`
- Create: `app/src/main/java/com/example/projectmobile/data/QuickBiteDatabase.kt`
- Create: `app/src/main/java/com/example/projectmobile/data/QuickBiteRepository.kt`

**Interfaces:**
- Produces: `QuickBiteDatabase.getInstance(context: Context): QuickBiteDatabase`
- Produces: `QuickBiteRepository(context: Context)` with suspend methods:
  - Menu: `getMenuItems(category: String?, query: String?): List<MenuItemEntity>`, `getFeaturedItems(): List<MenuItemEntity>`, `insertMenuItem(item: MenuItemEntity): Long`, `updateMenuItem(item: MenuItemEntity)`, `deleteMenuItem(item: MenuItemEntity)`, `getMenuCount(): Int`, `getAvailableMenuCount(): Int`
  - Cart: `getCartItems(): List<CartItemEntity>`, `addToCart(item: MenuItemEntity)`, `updateCartQuantity(cartItemId: Long, quantity: Int)`, `removeCartItem(cartItemId: Long)`, `clearCart()`, `getCartSummary(): Pair<Int, Double>`
  - Orders: `placeOrder(customerName: String, customerEmail: String): OrderEntity?`, `getAllOrders(statusFilter: String?): List<OrderEntity>`, `getOrdersForCustomer(customerName: String, customerEmail: String): List<OrderEntity>`, `updateOrderStatus(orderId: String, newStatus: String)`, `deleteOrder(orderId: String)`, `getDashboardStats(): DashboardStats`
  - Customers: `getCustomers(query: String?): List<CustomerEntity>`, `syncCustomer(username: String, email: String, role: String)`, `insertCustomer(customer: CustomerEntity): Long`, `updateCustomer(customer: CustomerEntity)`, `deleteCustomer(customer: CustomerEntity)`

- [ ] **Step 1: Create `Entities.kt`** with all 5 Room `@Entity` tables (including foreign keys with `ON DELETE CASCADE` on `cart_items` and `order_items`, and unique index on `customers.email`) plus `TopSellingItem`, `StatusCount`, and `DashboardStats`.
- [ ] **Step 2: Create `Daos.kt`** with full CRUD and real SQL aggregates (`SUM`, `COUNT`, `GROUP BY`, `status != 'Cancelled'`).
- [ ] **Step 3: Create `QuickBiteDatabase.kt`** with thread-safe singleton and first-launch Malaysian starter menu seed (`ensureSeeded()` guarded so seed runs only once when `menu_items` is empty).
- [ ] **Step 4: Create `QuickBiteRepository.kt`** wrapping all DAOs on `Dispatchers.IO`.
- [ ] **Step 5: Verify compilation** with `./gradlew compileDebugKotlin`.

---

### Task 3: Customer Menu (McD / KFC-style UX), Cart & Orders on Room + `RM`

**Files:**
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/res/layout/activity_customer_menu.xml`, `item_layout.xml`, `item_order.xml`
- Modify: `app/src/main/java/com/example/projectmobile/CustomerMenuActivity.kt`, `CustomerMenuAdapter.kt`, `CartActivity.kt`, `CartAdapter.kt`, `CustomerOrdersActivity.kt`, `OrderAdapter.kt`

- [ ] **Step 1: Upgrade `activity_customer_menu.xml` & `item_layout.xml`** with Warm Diner styling, live search field, horizontal category filter chips (`All`, `Burgers`, `Chicken`, `Combos`, `Sides`, `Drinks`), featured combo banner card (from Room), dish cards with `56dp` category thumbnail well, `RM` price, sold-out state, quick `+` add button (`48dp` target), filtered-empty state with "Clear filters" button, and persistent cart FAB.
- [ ] **Step 2: Wire `CustomerMenuActivity.kt` & `CustomerMenuAdapter.kt`** to `QuickBiteRepository` with live search + category chip filtering + Room-backed cart count & `RM` total.
- [ ] **Step 3: Wire `CartActivity.kt` & `CartAdapter.kt`** to Room `cart_items` with live `-` / `+`, remove, `RM` formatting, and `placeOrder()`.
- [ ] **Step 4: Wire `CustomerOrdersActivity.kt` & `OrderAdapter.kt`** to Room `orders` with `RM` formatting, timestamp, and `Pending` / `Preparing` / `Ready` / `Completed` / `Cancelled` status tags.
- [ ] **Step 5: Sync signed-in/signed-up customers into Room** in `MainActivity.kt` and `SignUpActivity.kt`, and route Admin logins to `AdminHubActivity`.

---

### Task 4: Unified `AdminHubActivity` (Dashboard, Menu, Orders, Customers)

**Files:**
- Create: `res/menu/menu_admin_bottom_nav.xml`
- Create: `res/layout/activity_admin_hub.xml`, `fragment_admin_dashboard.xml`, `fragment_admin_menu.xml`, `fragment_admin_orders.xml`, `fragment_admin_customers.xml`, `item_admin_menu.xml`, `item_customer.xml`, `item_top_selling.xml`, `dialog_customer.xml`
- Modify: `res/layout/dialog_product.xml`, `AndroidManifest.xml`
- Create: `AdminHubActivity.kt`, `AdminDashboardFragment.kt`, `AdminMenuFragment.kt`, `AdminOrdersFragment.kt`, `AdminCustomersFragment.kt`, `AdminMenuAdapter.kt`, `AdminCustomerAdapter.kt`, `TopSellingAdapter.kt`

- [ ] **Step 1: Build `AdminHubActivity.kt` + `activity_admin_hub.xml` + `menu_admin_bottom_nav.xml`** with shared header (title, subtitle, theme toggle, sign-out confirmation) and 4-tab `BottomNavigationView`.
- [ ] **Step 2: Build `AdminDashboardFragment.kt`** displaying strictly real SQL metrics from `getDashboardStats()`: Total Revenue (`RM`), Total Orders, Active Queue, Order Status Breakdown horizontal bar + counts, Top-Selling Items list, Menu & Customer counts, honest empty state when 0 orders exist, and quick action buttons (`Add Menu Item`, `Review Pending Orders`).
- [ ] **Step 3: Build `AdminMenuFragment.kt` + `AdminMenuAdapter.kt` + upgraded `dialog_product.xml`** with live search, category chips, Add/Edit/Delete (with confirmation), Category dropdown, `RM` price validation, `Featured` switch, and `Available` switch.
- [ ] **Step 4: Build `AdminOrdersFragment.kt`** with status filter chips, Order status picker (`Pending`, `Preparing`, `Ready`, `Completed`, `Cancelled`), and Delete order confirmation.
- [ ] **Step 5: Build `AdminCustomersFragment.kt` + `AdminCustomerAdapter.kt` + `dialog_customer.xml`** with live search, Add/Edit/Delete customer records locally in Room, and `Active`/`Inactive` status toggle.
- [ ] **Step 6: Register `AdminHubActivity` in `AndroidManifest.xml`.**

---

### Task 5: Full Verification & Cleanup

- [ ] **Step 1: Search codebase for any leftover `$%.2f` or `$0.00` hardcoded currency strings** and verify none remain in UI/Kotlin files.
- [ ] **Step 2: Run `./gradlew testDebugUnitTest assembleDebug`** and verify exit code `0` with zero compilation errors.
- [ ] **Step 3: Verify antislop checklist** (no decorative emoji, no dead/placebo controls, AA contrast tokens used, empty states on every list & dashboard, `>= 48dp` touch targets).
