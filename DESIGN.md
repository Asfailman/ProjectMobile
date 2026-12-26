# QuickBite Design System

> Reading this as: local food ordering mobile app for customers and kitchen admins, in a Warm Diner editorial style, dial ENERGY 2 / RHYTHM 2 / MOTION 1.

## Dials

- **ENERGY 2 (Balanced):** Warm cream surfaces paired with one roasted terracotta accent give the app appetite and clear hierarchy without loud glows or neon colors.
- **RHYTHM 2 (Consistent with breaks):** Shared top headers and 20dp page margins keep navigation predictable across 7 screens; item cards use clean hairline borders and selective elevation so the floating cart bar and checkout sheet clearly stand above lists.
- **MOTION 1 (Calm):** Material ripple feedback, button press states, and standard activity transitions only. No endless loops or decorative bounce animations.

## Color Palette (WCAG AA Verified)

Limit: 2 core neutrals (warm cream/stone + espresso ink) + 1 brand accent (roasted terracotta). Semantic status colors appear strictly on real order statuses and destructive actions.

| Role | Light | Dark | Why |
|------|-------|------|-----|
| Canvas (`qb_bg`) | `#F7F3EC` | `#171412` | Warm paper / dark roast ground reduces glare compared to stark white or pure black. |
| Surface (`qb_surface`) | `#FFFDF9` | `#221D1A` | Subtle tonal lift separates menu and order cards from the canvas without heavy shadows. |
| Surface Alt (`qb_surface_alt`) | `#EFE9DF` | `#2C2622` | Grounds icon wells and secondary containers with quiet warmth. |
| Outline (`qb_outline`) | `#D5CBC0` | `#3F3731` | Crisp 1dp hairlines replace floating drop shadows on repeated list items. |
| Ink (`qb_ink`) | `#1F1A17` | `#F5EFE8` | High-contrast espresso/parchment text (15.58:1 light, 16.06:1 dark). |
| Muted Ink (`qb_ink_muted`) | `#5F554E` | `#B9ADA3` | Secondary descriptions and labels verified above 6.5:1 AA on canvas and surface. |
| Primary Accent (`qb_primary`) | `#B8421B` | `#E06D44` | Roasted terracotta signals primary ordering actions (5.39:1 / 5.67:1 with `qb_on_primary`). |
| On Primary (`qb_on_primary`) | `#FFFDF9` | `#1A120E` | Ensures crisp legibility on filled buttons and FABs in both themes. |
| Status Pending | `#A03614` on `#F9E4DC` | `#F5EFE8` on `#442318` | Marks real orders awaiting kitchen start (5.66:1 light, 12.27:1 dark). |
| Status Preparing | `#2C5E63` on `#E4EFF0` | `#7CB7BC` on `#1D3437` | Marks real orders currently in the kitchen (6.20:1 light, 5.85:1 dark). |
| Status Completed | `#2E6A41` on `#E5F1E8` | `#7EC493` on `#1C3223` | Marks real completed orders (5.56:1 light, 6.67:1 dark). |
| Error / Destructive | `#9B2C2C` | `#E57A7A` | Reserved for validation errors and sign-out confirmation actions. |

## Typography

- **Family:** Android system sans-serif (`sans-serif`, `sans-serif-medium`, `sans-serif-condensed` for the QuickBite wordmark) so the app renders natively, loads fast, and scales cleanly with system font settings.
- **Scale:**
  - Brand wordmark: 28sp bold, condensed, tight tracking (`-0.02`)
  - Screen title: 22sp bold
  - Card title: 17sp bold
  - Price / total figure: 16sp–22sp bold (single clear numeric focal point)
  - Body copy: 14sp regular
  - Metadata / status label: 12sp medium (no wide-tracked all-caps labels)

## Shape & Elevation

- **Corner radii (deliberate hierarchy, not pill-everything):**
  - Cards & dialogs: `12dp`
  - Text inputs & primary buttons: `10dp`
  - Icon wells & thumbnail frames: `10dp`
  - Status tags: `6dp` (readable rectangular chips, not glowing pills)
- **Elevation:**
  - List cards: `0dp` elevation with `1dp` `qb_outline` stroke (flat, grounded, editorial).
  - Persistent bottom checkout bar & FAB: subtle elevation (`4dp`–`6dp`) because they float over scrolling content.

## Spacing & Touch Targets

- Outer screen horizontal margin: `20dp`
- Section / card vertical gap: `12dp`
- Card internal padding: `16dp`
- Minimum tap target on every button, icon button, and interactive text link: `48dp x 48dp`
- Keyboard & inset handling: Auth forms scroll cleanly and adjust with the on-screen keyboard; scrolling lists reserve bottom padding so the floating cart or add button never obscures the last item.

## Functional Completeness

- Every screen displaying dynamic data (`Cart`, `Customer Orders`, `Admin Menu`, `Admin Orders`) has a clear empty state explaining why it is empty and what action to take next.
- Cart renders real item rows with quantity `-` / `+` controls and remove action, updating the total live.
- Forms use `TextInputLayout` with visible labels, inline validation errors, and password visibility toggles.
- Logout uses a crisp vector icon + `contentDescription` and confirms via dialog to prevent accidental sign-out.
- Both light and dark themes work via Android DayNight tokens; a working Light/Dark toggle is accessible on the Auth and Menu screens.
