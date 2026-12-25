# VolgaTrail — UI/UX Modernisation & Design System Plan

**Prompt:** Prompt 1 of 6 — Complete UI/UX Modernisation and Design System  
**Application ID:** `com.volgatrail.app` · **Version:** `1.0.0` (`versionCode = 1`)  
**Stack:** Kotlin, Jetpack Compose, Material 3, offline-first SQLite (schema v3), bundled `Lora` + `Inter` typography  
**Languages:** Russian (`ru-RU`, default) and English (`en-IN`, in-app toggle)

---

## 1. Repository Inspection Summary

### Architecture & Existing Assets Preserved
- **Entry & Shell:** `MainActivity.kt` (`enableEdgeToEdge()`, dynamic light/dark system-bar appearance) and `VolgaTrailApp.kt` (adaptive `NavigationBar` `< 600.dp` / `NavigationRail` `>= 600.dp`, `WindowInsets.safeDrawing` handling, `imePadding()`, active `Snackbar` bottom-clearance tracking, `BrandedSplashScreen`).
- **Branding:** Master PNG (`assets/branding/volgatrail_logo_master.png`, `1024 × 1024`), derived `img_volgatrail_logo.png`, adaptive launcher mipmaps, and native splash resources retained unchanged.
- **Themes & Typography:** Ten canonical Russia-inspired themes (`VolgaTrailThemeId`: White Nights, Kremlin Ruby, Baikal Ice, Siberian Taiga, Northern Aurora, Golden Ring, Volga Sunset, Caucasus Mountains, Hermitage Emerald, Arctic Expedition) with Light/Dark/System modes, bundled `Lora` display and `Inter` body fonts, and 240 verified contrast checks (`>= 4.5:1`).
- **Backend & Offline Boundary:** `LocalTripStore`, `VolgaTrailDatabaseHelper`, `BackupEncryption` (AES-256-GCM / `VTB1`), `DestinationGuides` (7 offline Russian city guides), `ThemePreferences`, zero `<uses-permission>` declarations, `android:allowBackup="false"`, and zero network/cloud/ads/analytics libraries.
- **CI & Security Workflows:** `.github/workflows/*`, `SECURITY.md`, `scripts/verify_offline_and_metadata.sh`, and existing 13 test suites (154 debug / 154 release tests).

### Concrete UI/UX Defects & Opportunities Identified
1. **Home Dashboard hierarchy (`HomeScreen.kt`):** On compact phones (`320dp–360dp`), the 2×2 `TripMetricsGrid` pushes `SpotlightTripCard` far down the screen. Placing the most relevant active/upcoming trip prominently first, adding a compact countdown/duration badge, route stop chips, one-tap open/add-expense actions, richer readiness summary (including structured workspace detail counts), recently completed trips visibility, and guided 3-step onboarding + destination starter chips for empty states transforms Home into the most useful screen.
2. **Centered empty-state text (`VolgaTrailComponents.kt`):** `EmptyStateCard` did not apply `TextAlign.Center` to its title and description, producing awkward ragged-left multi-line copy inside a centered layout.
3. **Quick-action width safety (`VolgaTrailComponents.kt`):** `QuickActionTile` lacked `Modifier.weight(1f)` on the label inside its `Row`, risking clipped text at `320dp` with `fontScale = 2.0f`.
4. **Navigation rail active state (`VolgaTrailApp.kt`):** On `>= 600.dp` layouts, navigating to `APPEARANCE` passed `previousPrimaryDestination` to `VolgaTrailNavigationRail`, so the rail's `Themes` destination never highlighted as selected.
5. **Timeline connector height (`TripModuleCards.kt`):** `ItineraryTimelineRow` used a hardcoded `54.dp` connector height instead of matching card height via `IntrinsicSize.Min`, leaving gaps on tall/multi-line cards and large font scales.
6. **Dialog heading consistency (`TripModuleDialogs.kt`):** Module dialog titles did not explicitly apply `MaterialTheme.typography.headlineSmall`, unlike `VolgaTrailDialogs.kt` and `BackupPassphraseDialog.kt`.
7. **Compact high-font-scale headers (`TripsScreen`, `PackingScreen`, `ExpensesScreen`, `TripModuleScreen`, `TripDetailScreen`):** Side-by-side title + action button rows can squeeze text into narrow columns at `320dp` and `200%` font scale. Using `FlowRow` / responsive stacking keeps headers legible and all buttons `>= 48.dp`.
8. **Error banner wrapping (`VolgaTrailComponents.kt`):** At `200%` font scale on compact phones, `ErrorBanner`'s horizontal `Row` squeezes error messages next to the Retry button.
9. **Screen transitions (`VolgaTrailApp.kt`):** Primary/secondary destination switches swapped instantly without subtle M3 fade/slide continuity.
10. **Tabular numerals & status clarity:** Numeric metrics, RUB amounts, and itinerary times benefit from `fontFeatureSettings = "tnum"` for crisp alignment readable across ages 10–60.

---

## 2. Design Philosophy (Ages 10–60)

- **Tone:** Calm, modern, outdoors-inspired, trustworthy, and uncluttered — appealing to younger travellers without childish graphics or neon noise, and effortlessly legible for middle-aged and older travellers.
- **Visual Language:** Retains the VolgaTrail forest-green/alpine-blue/warm-cream identity across all 10 Russia-inspired theme families via semantic `MaterialTheme.colorScheme` tokens only (zero hardcoded screen hex colors).
- **Hierarchy & Rhythm:**
  - `Lora` display headings paired with `Inter` body text and tabular numerals (`tnum`) for dates, counts, times, and RUB totals.
  - Consistent `16.dp`–`20.dp` card padding, `18.dp` (`large`) / `14.dp` (`medium`) / `10.dp` (`small`) rounded corners, hairline dividers, and restrained tonal elevation.
  - Gentle `Brush.linearGradient` tonal wash on hero cards (`HeroJournalCard`) derived purely from active `colorScheme` tokens so every light/dark theme looks cohesive and refined.
  - Subtle `AnimatedContent` transitions (`<= 240 ms`) under screen swaps.
- **Accessibility & Responsiveness:**
  - All interactive controls maintain `>= 48.dp` minimum touch targets.
  - Verified layouts across `320dp`, `360dp`, `411dp`, `600dp`, `900dp+`, landscape orientation, and `fontScale = 2.0f` (`200%`).
  - Existing `WindowInsets.safeDrawing`, `imePadding()`, `Snackbar` clearance, headings, `LiveRegionMode`, `Role.Checkbox`, and `Role.RadioButton` semantics preserved and expanded.

---

## 3. Planned Implementation Scope

1. **Shared Helpers (`TripWorkspaceHelpers.kt` & `AppStrings.kt`):**
   - Pure UTC date helpers: `calculateTripDurationDays`, `calculateDaysUntilStart`, `calculateTripDayNumber`, and `computeTripReadinessSummary` (strictly derived from persisted SQLite data).
   - Localized tabular-friendly labels for countdowns, durations, and day indicators.
2. **Design System Components (`VolgaTrailComponents.kt`):**
   - `HeroJournalCard` (theme-aware subtle gradient surface), `MetaPill`, `AccentStatusDot`, `TabularNumberText` helper style, `ScreenIntroHeader`, responsive `FlowRow` `ErrorBanner`, centered `EmptyStateCard`, and overflow-safe `QuickActionTile`.
3. **App Shell & Chrome (`VolgaTrailChrome.kt` & `VolgaTrailApp.kt`):**
   - Refined `VolgaTrailTopBar` (clean framed brand emblem, pill `RU`/`EN` toggle, smooth typography), polished `VolgaTrailBottomBar` & `VolgaTrailNavigationRail` (active indicator colors, proper `APPEARANCE` selection on wide screens, clickable rail logo → Home), `ExtendedFloatingActionButton` on wide Home screens, and crisp `AnimatedContent` transitions between screens.
4. **Home Dashboard (`HomeScreen.kt`):**
   - Empty state: Warm welcome hero card + 3-step offline orientation strip + tappable starter Russian destination chips (`onCreateTrip(destination)`).
   - Active state: Compact greeting & privacy chip, prominent **Hero Spotlight Trip** above the fold (status + countdown/duration pill, route stop chips, structured readiness & expense summary, direct `Open` & `Add expense` actions), **Compact 2×2 / 4-column Status Summary Strip** (all 4 filter tiles), **Quick Actions**, **Readiness & Budget Overview** (packing progress %, structured trip records count, RUB totals), **Upcoming / Recently Completed / Recent Plans**, and **Featured Offline Guides**.
5. **All Remaining Screens & Dialogs:**
   - `TripsScreen.kt`: Compact status-count header, `FlowRow` wrapping header actions, refined `TripCard` with leading status accent dot, duration/countdown label, stop chips, and structured detail count pill.
   - `TripDetailScreen.kt`: `HeroJournalCard` header with duration pill and responsive `FlowRow` Edit/Delete actions, **Trip Readiness** progress card (`X / 6` workspace sections filled), enhanced budget snapshot, and polished `TripModuleTile` grid with active indicators.
   - `TripModuleScreen.kt` & `TripModuleCards.kt`: Responsive module header, day number badges for Itinerary, dynamic full-height timeline connectors (`IntrinsicSize.Min`), polished cards for segments, accommodations, documents, contacts, and tabular budget metrics.
   - `PackingScreen.kt`, `ExpensesScreen.kt`, `GuidesScreen.kt`: Responsive headers for `200%` font scale, percentage/count pills, clearer visual distinction for packed items, tabular currency alignment, and crisp guide highlight rows + region chips.
   - `AppearanceScreen.kt`: Mini live palette preview bar inside each `ThemeSwatchCard` across all 10 themes, refined `LanguageOptionCard` layout safe at `200%` font scale, and polished Backup/Integrity & About cards.
   - `TripModuleDialogs.kt` & `VolgaTrailDialogs.kt`: Unified `headlineSmall` dialog titles and consistent `10.dp` field rhythm.

---

## 4. Verification Checklist

- [x] New unit tests for date/countdown/duration & readiness helpers (`TripWorkspaceHelpersTest`).
- [x] Expanded Compose UI tests (`UiModernisationTest`) covering redesigned Home dashboard (spotlight priority, readiness, quick expense preselection, starter chips), NavigationRail `APPEARANCE` selection on tablet, and `320dp` / `fontScale = 2.0f` accessibility checks across Trip Detail and Appearance.
- [x] Debug compilation (`:app:compileDebugKotlin`, `:app:assembleDebug`).
- [x] Release compilation (`:app:compileReleaseKotlin`).
- [x] Debug & Release unit/Robolectric tests (`:app:testDebugUnitTest`, `:app:testReleaseUnitTest`).
- [x] Android Lint (`:app:lintDebug`).
- [x] Existing theme contrast test (240 pairs >= 4.5:1) and offline/metadata script verification (`bash scripts/verify_offline_and_metadata.sh debug app/build/outputs/apk/debug/app-debug.apk`).
- [x] Update Section 5 below with final verified results and known environment limitations.

---

## 5. Completion Status

**Status:** Completed and verified (JVM / Robolectric + static build/lint checks).

### Summary of Implemented Changes
- **Helpers & Localization (`TripWorkspaceHelpers.kt`, `AppStrings.kt`):** Added pure UTC date/readiness helpers (`calculateTripDurationDays`, `calculateDaysUntilStart`, `calculateTripDayNumber`, `populatedWorkspaceModulesCount`, `TOTAL_WORKSPACE_MODULES = 6`) and bilingual English/Russian labels (`daysCountLabel`, `tripCountdownLabel`, `highlightsCountLabel`).
- **Design System Components (`VolgaTrailComponents.kt`):** Added `TextStyle.tabular()`, `statusAccentColor`, `HeroJournalCard`, and `MetaPill`. Refined `SectionHeader`, `StatusBadge`, `MetricTile`, `QuickActionTile` (`weight(1f)` overflow safety), `EmptyStateCard` (`TextAlign.Center`), `LoadingStateView`, and `ErrorBanner` (`FlowRow` wrapping).
- **Navigation & Chrome (`VolgaTrailChrome.kt`, `VolgaTrailApp.kt`):** Framed `topbar_brand_logo`, added pill `RU`/`EN` toggle inside a `48.dp` `TextButton`, configured explicit M3 `NavigationBarItemDefaults`/`NavigationRailItemDefaults` colors, placed `rail_brand_logo` test tag on the outer clickable `48.dp` `Box`, highlighted `APPEARANCE` on wide `NavigationRail`, added `ExtendedFloatingActionButton` (`home_new_trip_fab`) on wide Home screens, wired `onAddExpense(tripId)` preselection, and added `AnimatedContent` transitions (`fadeIn(180ms)` / `fadeOut(120ms)`).
- **Home Dashboard (`HomeDashboardSections.kt`, `HomeScreen.kt`):** Prioritized the Spotlight trip card above the fold on compact/medium layouts, added 3-step onboarding and tappable `onboarding_starter_${guide.id}` destination chips when empty, added readiness progress, linked RUB totals, quick expense action, completed trips link, featured guides cards, and 4-column metrics + two-column layout at `>= 820dp`.
- **Trips, Detail, Modules, Packing, Expenses, Guides, Appearance & Dialogs:**
  - `TripsScreen.kt`: `FlowRow` header, status count `MetaPill`s, duration/countdown/day-number pills, stop preview chips (max 3 + `+N`), tabular numerals.
  - `TripDetailScreen.kt`: `HeroJournalCard` header, duration/countdown/day-number pills, `FlowRow` Edit/Delete actions, `trip_detail_readiness_card` (`populatedModules / 6` + `LinearProgressIndicator`), populated indicator dots on `TripModuleTile`, tabular numerals.
  - `TripModuleScreen.kt` & `TripModuleCards.kt`: `FlowRow` header, `Day N` / `День N` pills, tabular numbers, dynamic full-height timeline connectors (`IntrinsicSize.Min`), `MetaPill` badges, `FlowRow` card actions.
  - `PackingScreen.kt`, `ExpensesScreen.kt`, `GuidesScreen.kt`: `FlowRow` headers, percentage/count/budget `MetaPill`s, tabular RUB amounts, gentle tint on packed rows, circular wallet icon badge on expenses, guide highlight dots.
  - `AppearanceScreen.kt`: Single-column stacking for `LanguageOptionCard` on narrow/high-font-scale viewports and live mini palette preview bars inside each `ThemeSwatchCard`.
  - `TripModuleDialogs.kt`: Unified `headlineSmall` dialog headings.
- **Tests (`TripWorkspaceHelpersTest.kt`, `UiModernisationTest.kt`):** Added unit tests for date/readiness/plural helpers and 4 new Robolectric Compose UI tests covering onboarding starter prefill, spotlight readiness + quick expense preselection, tablet `NavigationRail` `APPEARANCE` highlight, and `320dp` at `fontScale = 2.0f` accessibility.

### Verified Build, Test & Audit Results
- **Compilation & APK Assembly:** `:app:compileDebugKotlin`, `:app:compileReleaseKotlin`, and `:app:assembleDebug` passed (`BUILD SUCCESSFUL`).
- **Unit & Robolectric Tests:**
  - `:app:testDebugUnitTest`: `14` suites, `160` tests, `0` failures, `0` errors, `0` skipped, `0` `CloseGuard` warnings.
  - `:app:testReleaseUnitTest`: `14` suites, `160` tests, `0` failures, `0` errors, `0` skipped, `0` `CloseGuard` warnings.
- **Android Lint (`:app:lintDebug`):** `0 errors, 20 warnings` (verified from `app/build/reports/lint-results-debug.txt`; pre-existing warnings such as densityless drawable `IconLocation` and deprecated icons/options left unchanged).
- **Offline Privacy & APK Metadata (`bash scripts/verify_offline_and_metadata.sh debug app/build/outputs/apk/debug/app-debug.apk`):** `PASSED` (`package=com.volgatrail.app`, `applicationId=com.volgatrail.app`, `versionCode=1`, `versionName=1.0.0`, `allowBackup=false`, only `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`).

### Environment Limitations / Notes
- Verification ran on headless JVM / Robolectric plus static Gradle build, lint, and manifest/APK checks. Physical-device/emulator visual inspection, signed release APK verification, store submission checks (Google Play / RuStore), and formal WCAG certification were not performed in this environment.

---

## 6. Prompt 6 Integration & Travel UX Enhancements Addendum

- **Shared Publisher Contact (`PublisherContact.kt`):** Consolidated duplicated publisher contact constants, intent launchers with clipboard fallback, and contact-card UI previously split across `PrivacyPolicyScreen.kt` and `AccessibilityStatementScreen.kt` into one shared component (`SharedPublisherContactCard`) with `.accessibleFocusRing()` support and all existing `testTag`s preserved.
- **Practical Travel UX Additions:**
  - `TripDetailScreen.kt`: Added a quick **Contacts / Контакты** button (`trip_detail_quick_contacts_button`) in the hero action row for fast offline access to emergency contacts, and upgraded the readiness card copy to name the **exact empty modules** (`Still empty: ...` / `Ещё не заполнено: ...`) instead of listing all six sections generically.
  - `PackingScreen.kt`: Added polite live-region completion feedback (`packing_complete_message`: `"All items packed — ready to travel!"` / `"Все вещи собраны — можно в путь!"`) when `remainingCount == 0`, and explicit `48.dp` bounds on edit/remove `IconButton`s.
  - `TripsScreen.kt`: Explicit `48.dp` bounds on `trip_search_clear_button`.
- **Privacy Disclosure Sync:** Updated `PrivacyPolicyScreen.kt` and `docs/PRIVACY-DATA-FLOW.md` to document the 5 device-local accessibility preferences (excluded from backups) and Accessibility Statement external actions.
- **Updated Verification:** `17` suites, `179/179` debug tests, `179/179` release tests, `0` lint errors (`20` warnings), and offline/metadata audit `PASSED`.
