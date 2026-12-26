# QuickBite Customer Hub (5-Tab Shell + Drawer + Frosted Glass Accent) Design

**Date:** 2026-12-25
**Approach:** A — XML Views + Room v3 + Native Frosted Glass Accent (limited to floating BottomNav + QR Membership card)
**Status:** Approved by user

## Key Decisions
1. **Navigation Shell (`CustomerHubActivity`)** replaces the single-screen menu landing after login with:
   - `DrawerLayout` (burger icon on top bar) containing: **Track My Order**, **Services**, **Our Food**, **About Us**, **Help & Support**.
   - Floating frosted-glass **`BottomNavigationView`** with 5 tabs: **Home**, **Menu**, **Order Now**, **Rewards**, **My Account**.
2. **Room Database v3 (`quickbite_local.db`)** adds:
   - `saved_places` (`SavedPlaceEntity`) — CRUD for customer delivery addresses (Home, Office, Campus, etc.).
   - `point_transactions` (`PointTransactionEntity`) — real audit log of earned & redeemed loyalty points.
   - `reward_items` (`RewardItemEntity`) — Room-backed redeemable rewards catalog (redeeming deducts real points, logs a `PointTransactionEntity`, and issues a real active `VoucherEntity` in Room!).
   - Expanded Malaysian fast-food starter menu categories: `Limited Time`, `Jimat Padu`, `Combo Meals`, `Family Bucket`, `Box Meals`, `Burgers`, `Chicken`, `Sides`, `Drinks`.
3. **Real QR Membership Card** generated offline via `com.google.zxing:core` from the customer's member ID/email.
4. **Frosted Glass Scope (antislop R-10):** Applied strictly to the floating Bottom Navigation bar and the QR Membership card surface, leaving menu/order/account cards solid and high-contrast in both Light & Dark themes.
