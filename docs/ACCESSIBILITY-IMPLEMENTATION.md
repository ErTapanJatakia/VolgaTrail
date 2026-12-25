# VolgaTrail — Accessibility Implementation Record

**Last Updated:** 24 December 2026  
**Application ID:** `com.volgatrail.app` · **Version:** `1.0.0` (`versionCode = 1`)  
**Target Standard:** WCAG 2.2 Level AA (design and engineering target; **not** an independent third-party certification)  
**Languages:** Russian (`ru-RU`) and English (`en-IN`)

---

## 1. Device-Local Accessibility Preferences

Persisted in app-private `SharedPreferences("volgatrail_appearance", MODE_PRIVATE)` via `ThemePreferences.kt` and **excluded from `LocalTripStore` JSON / `.vtb1` backups**:

| Preference Key | Type | Default | Behaviour |
| --- | --- | --- | --- |
| `a11y_text_scale_percent` | `Int` (`-1` = unset) | `-1` (follow system) | Explicit range `50%..200%` in `5%` increments (`MIN_TEXT_SCALE_PERCENT = 50`, `MAX_TEXT_SCALE_PERCENT = 200`, `STEP_TEXT_SCALE_PERCENT = 5`). **Replaces** (never multiplies) Android's `LocalDensity.fontScale` to avoid double-scaling. Reset restores `-1` (system font scale). |
| `a11y_high_contrast` | `Boolean` | `false` | Applies `applyHighContrastColorScheme()` (pure `#FFFFFF`/`#000000` backgrounds, surfaces, foregrounds, and outlines; `>= 7.0:1` AAA contrast ratio on core pairs across all 10 themes in light and dark modes). |
| `a11y_reduced_motion` | `Boolean` | `false` | Combined with Android's system reduced-motion setting (`isReducedMotionEnabled(context)`). Exposes `LocalReducedMotion`; disables `AnimatedContent` screen transitions and launch animations when enabled. |
| `a11y_enhanced_focus_outlines` | `Boolean` | `false` | Exposes `LocalEnhancedFocusOutlines` consumed by `Modifier.accessibleFocusRing()` (`3.dp` primary border when focused vs `1.5.dp` standard). |
| `a11y_explicit_status_labels` | `Boolean` | `true` | Exposes `LocalExplicitStatusLabels`; prefixes `StatusBadge` accessibility labels with `"Status: "` / `"Статус: "` for screen-reader clarity. |

## 2. Accessibility Screens & Navigation

- **`AccessibilitySettingsScreen.kt`** (`AppDestination.ACCESSIBILITY_SETTINGS`):
  - Accessible from both `AppearanceScreen` (`open_accessibility_settings_from_appearance_button`) and `AccessibilityStatementScreen` (`open_accessibility_settings_button`).
  - Includes text scaling card (`50%..200%`, step `5%`, live region readout, decrease/increase/reset buttons `>= 48.dp`, live preview card with sample `StatusBadge`), four single-toggleable `Row` controls (`Role.Switch`, `Switch(onCheckedChange = null)` to avoid nested TalkBack focus stops, `stateDescription` `"On"`/`"Off"` / `"Включено"`/`"Выключено"`), Android system shortcut (`Settings.ACTION_ACCESSIBILITY_SETTINGS`), and link back to the Accessibility Statement.
- **`AccessibilityStatementScreen.kt`** (`AppDestination.ACCESSIBILITY_STATEMENT`):
  - Six localized sections: Commitment, WCAG 2.2 AA Design Target, Accessibility Features, Assistive Technology Support (honestly separating automated CI/Robolectric checks from pending manual device testing), Known Limitations, and Feedback / Reporting.
  - Uses shared `SharedPublisherContactCard` (`PublisherContact.kt`) with `mailto:`, `tel:`, and `https:` intents plus clipboard fallback.
  - Final visual element below the publisher contact card reserves the optional `@DrawableRes wcagBadgeResId: Int? = null` slot for the Blue WCAG 2.2 AA logo.

## 3. App-Wide Accessibility Fixes Applied

- **Touch Targets (`>= 48.dp`):** Enforced explicit `48.dp` layout and hit-target bounds on `top_bar_back_button` and `appearance_button` (`VolgaTrailChrome.kt`), `trip_search_clear_button` (`TripsScreen.kt`), `packing_edit_*` and `packing_remove_*` (`PackingScreen.kt`), all splash controls (`BrandedSplashScreen.kt`), and all Accessibility Settings/Statement controls.
- **Progress & Status Semantics:** Added localized `contentDescription` / `stateDescription` to `LinearProgressIndicator` elements across `TripDetailScreen.kt`, `AppearanceScreen.kt`, `PackingScreen.kt`, and `BrandedSplashScreen.kt`. Added `LiveRegionMode.Polite` to `accessibility_text_scale_value` and `packing_complete_message`.
- **Headings, Roles & Focus:** Applied `semantics { heading() }` on hero/section titles, `Role.Switch` on accessibility toggles, `Role.Button` on contact rows, `Modifier.accessibleFocusRing()` on interactive settings/contact rows, and `contentDescription = "Status: ..."` / `"Статус: ..."` on `StatusBadge`.
- **Responsive Layout & High Font Scale:** `FlowRow` headers and actions, `BoxWithConstraints` tablet/landscape switching, `NavigationRail` wide layout, `TopAppBar` expanded height scaling above `fontScale > 1.3f`, and single-column theme swatches on compact phones at high font scale.
- **Reduced Motion:** `VolgaTrailApp.kt` switches `AnimatedContent` to `EnterTransition.None togetherWith ExitTransition.None` when either Android's system reduced-motion setting or the in-app toggle is active.

## 4. WCAG Badge Asset Status (Integrated from PR #16)

- Original unmodified assets retrieved from PR #16 (`ErTapanJatakia-patch-1`, commit `1d90979433c281b0a93e296a503d8a9633589bc6`) and retained in `assets/branding/`:
  - `assets/branding/WCAG-2._2-AA-Blue.png` (`368 × 130`, SHA-256 `e9ca9c2b3a39228322e0ce8b26570a69ad9179487994199e9045cc542ea77d27`)
  - `assets/branding/WCAG-2._2-AA-Gold.png` (`368 × 130`, SHA-256 `b2e2ade377cfd0e0ddf244cbe2a66abce61d5bffc0ee113dd38937045f94a531`)
- The exact unmodified Blue asset is copied to `app/src/main/res/drawable/img_wcag_2_2_aa_blue.png` (identical SHA-256) and passed from `VolgaTrailApp.kt` into both `BrandedSplashScreen` and `AccessibilityStatementScreen` via `wcagBadgeResId = R.drawable.img_wcag_2_2_aa_blue`.
- Accessible non-certification descriptions are retained (`contentDescription` on the parent clickable splash footer to avoid double TalkBack reading, and on the statement's final badge image). Outdated `"awaiting upload"` copy has been removed.
