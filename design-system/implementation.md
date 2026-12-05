# MOBOT Material 3 Implementation Plan

## Current baseline (verified from repository)
- App package: `com.mochi.robot`.
- Main UI: Java Views in `android/app/src/main/java/com/mochi/robot/MainActivity.java`.
- Build file: `android/app/build.gradle`; current dependencies block is empty.
- Theme: `android/app/src/main/res/values/styles.xml`; current parent is `android:style/Theme.Material.Light.NoActionBar`.
- This commit adds a design specification and preview. It does **not** claim that all Android screens have been migrated to Material 3.

## Current implementation update (mode themes)

The first native theme slice is now applied: Home, Maps, GPX and History each have a distinct dark-first palette; the native app has a dedicated fourth History destination; app cards, action buttons, tabs, text fields and GPX trace use the active palette; Maps and GPX no longer duplicate the history list inside their own screens. A distinct History earcon is also added. This is a first slice, not a complete Material 3 migration.

## Recommended implementation sequence

### Phase 1 — Tokens and theme foundation (partially applied)
- Four dark-first mode palettes and the fourth History destination are implemented in Java Views.
- Resource-level semantic tokens and shared native spacing resources are added.
- Next: add a user-selectable global Light/Dark setting while retaining each mode's identity.
- Add `colors.xml` values derived from `tokens.json`.
- Add `dimens.xml` for spacing, shapes, touch targets and app bar dimensions.
- Add semantic style names; do not repeat hex values in Java view-builder methods.
- Introduce a day/night theme strategy and verify status/navigation bars and edge-to-edge insets.
- Keep the existing robot communication and trip recorder behavior unchanged.

### Phase 2 — Reusable components
- Standardize Java builders for TopAppBar, MaterialCard, Filled/Tonal/Outlined buttons, FilterChips, StatusChip, AlertDialog and ModalBottomSheet.
- Replace hard-coded colors and arbitrary corner radii in small, testable groups.
- Ensure all click targets are at least 48 dp.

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
- Physical test of ESP32 connection, Maps handoff, GPX track and trip history.

## Architecture guardrails
- Do not migrate the full Java activity to Compose in one step.
- Do not replace external Google Maps behavior with an invented in-app route feed.
- Trip history remains local and 30-day-retained unless data policy changes.
- A mode change must not restart or duplicate the foreground trip recorder.
- Keep OLED rendering/firmware protocol independent from app UI theme.

## Definition of done
The design system is implemented only when the native Android screens use shared tokens/components, dynamic color follows the stated brand policy, responsive and accessibility checks pass, and GPS/GPX/history behavior is regression-tested on real devices.
