# MOBOT Material 3 Implementation Plan

## Current baseline (verified from repository)
- App package: `com.mochi.robot`.
- Main UI: Java Views in `android/app/src/main/java/com/mochi/robot/MainActivity.java`.
- Material Components dependency: `com.google.android.material:material:1.13.0`.
- Active manifest theme: `Theme.Material3.DynamicColors.DayNight.NoActionBar`.
- Minimum supported Android version: API 24; Android 11 (API 30) is within the supported range.
- The legacy `AppTheme` in `values/styles.xml` remains in the repository but is not selected by the current manifest.

## Current implementation update (Material 3 foundation)
- The activity applies Material dynamic colors when the platform supports them.
- Shared app actions now use `MaterialButton` with Material shape, tint, outline and ripple behavior.
- Main surfaces, outlines, text, inputs and tonal containers map through semantic Material 3 color roles.
- Android 12+ can use wallpaper-derived semantic colors when the in-app Light/Dark setting matches the system appearance.
- Android 11 and earlier deliberately use the four curated MOBOT mode palettes; no Android 12-only API is called on those versions.
- The four mode identities remain Mochi Garden, Midnight Transit, Fern Trail and Warm Archive.
- This is a staged migration. Custom cards, inputs, dialogs, navigation surfaces and canvas-drawn illustrations still need broader component migration.

## Android 11 compatibility verification
- GitHub Actions runs an emulator smoke test on API 30 after assembling the debug APK.
- The test verifies the Android 11 fallback path, launches the activity, checks Material buttons, switches between both in-app color schemes, and opens the Expression, Maps, GPX and History destinations.
- This automated emulator check validates app startup and UI mode construction. It does not replace physical testing of GPS permissions, Google Maps handoff, the ESP32 hotspot, OLED updates or real GPX files.

## Recommended implementation sequence

### Phase 1 — Tokens and theme foundation (integrated)
- Material 3 theme and dependency are applied.
- Curated Light/Dark palettes remain available across all four MOBOT modes.
- Shared Material 3 semantic color roles are used where Android dynamic color is available.
- On Android 11, the app uses deterministic brand palettes and keeps the in-app theme toggle independent of wallpaper color support.
- Further cleanup: move remaining one-off Java colors and dimensions into named resources.

### Phase 2 — Reusable components (in progress)
- Shared buttons use `MaterialButton`, pill shapes, tonal fills, outlines and ripple feedback.
- Standardize remaining cards, text fields, chips, status indicators, app bars, dialogs and sheets.
- Replace hard-coded colors and arbitrary corner radii in small, testable groups.
- Keep all interactive targets at least 48 dp.

### Phase 3 — Screen migration
1. Home / Ekspresi.
2. History (read-only layout first).
3. GPX states and controls.
4. Maps surface and floating sheet.
5. Settings and theme preferences.

### Phase 4 — Motion, sound and haptics
- Add a motion helper with named duration/easing tokens.
- Add master sound and reduced-motion preferences.
- Keep earcons separate from GPS polling and route updates.
- Test sound ducking/priority with navigation speech.

### Phase 5 — Adaptive and accessibility QA
- Compact, medium and expanded window layouts.
- Large font scale, TalkBack, screen reader order and focus.
- High-contrast and dark mode checks.
- GPS permission, offline, empty, error and recording states.
- Physical test of ESP32 connection, Maps handoff, GPX track and trip history on the target phone.

## Architecture guardrails
- Do not migrate the full Java activity to Compose in one step.
- Do not replace external Google Maps behavior with an invented in-app route feed.
- Trip history remains local and 30-day-retained unless data policy changes.
- A mode change must not restart or duplicate the foreground trip recorder.
- Keep OLED rendering/firmware protocol independent from app UI theme.

## Definition of done
The design system is implemented only when the native Android screens use shared tokens/components, Android 11 and newer platform fallbacks behave correctly, responsive and accessibility checks pass, and GPS/GPX/history behavior is regression-tested on real devices.
